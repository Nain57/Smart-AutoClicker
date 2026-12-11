/*
 * Copyright (C) 2024 Kevin Buzeau
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package com.buzbuz.smartautoclicker.core.common.revenue.data.billing

import android.util.Log
import androidx.annotation.VisibleForTesting

import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.Purchase
import com.buzbuz.smartautoclicker.core.common.revenue.data.billing.issue.BillingIssue
import com.buzbuz.smartautoclicker.core.common.revenue.data.billing.issue.BillingIssueReporter
import com.buzbuz.smartautoclicker.core.common.revenue.data.billing.cache.CachedPurchase
import com.buzbuz.smartautoclicker.core.common.revenue.data.billing.cache.PurchaseCache
import com.buzbuz.smartautoclicker.core.common.revenue.data.billing.cache.RevokedPurchase
import com.buzbuz.smartautoclicker.core.common.revenue.data.billing.sdk.PurchasesQueryResult
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.ProPurchase

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

import java.util.Locale
import javax.inject.Inject
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit

internal class NewPurchaseManager @Inject constructor(
    private val purchaseCache: PurchaseCache,
    private val signatureVerifier: PurchaseSignatureVerifier,
    private val issueReporter: BillingIssueReporter,
) {

    private val mutex = Mutex()

    @VisibleForTesting
    internal var currentTimeMs: () -> Long = System::currentTimeMillis

    /** Purchase state of the product. */
    private val _state = MutableStateFlow(InAppPurchaseState.NOT_PURCHASED)
    val state: StateFlow<InAppPurchaseState> = _state

    /** True once Google Play answered the purchases query in this process. Until then, [state] can be wrong. */
    private val _isStateSettled = MutableStateFlow(false)
    val isStateSettled: StateFlow<Boolean> = _isStateSettled

    private val extras = MutableStateFlow(PurchaseExtras())

    /** [state] with the information needed to explain it to the user. */
    val details: Flow<PurchaseDetails> = combine(_state, _isStateSettled, extras) { state, isSettled, extras ->
        PurchaseDetails(
            state = state,
            isSettled = isSettled,
            purchase = extras.playPurchase ?: extras.cachedPurchase,
            lastVerifiedMs = extras.lastVerifiedMs,
            missingSinceMs = extras.missingSinceMs,
            revoked = extras.revoked,
            isAcknowledgeFailing = extras.isAcknowledgeFailing,
            isOwnedPurchaseNotFound = extras.isOwnedPurchaseNotFound,
            isQueryFailing = extras.isQueryFailing,
        )
    }

    /** Grant the last confirmed purchase until Google Play can be reached. */
    suspend fun restoreCachedPurchase() {
        mutex.withLock {
            if (_state.value == InAppPurchaseState.NOT_PURCHASED && getValidCachedPurchase() != null) {
                Log.i(TAG, "Restoring cached purchase")
                _state.emit(InAppPurchaseState.PURCHASED_AND_ACKNOWLEDGED)
            }
            updateCacheExtras()
        }
    }

    /**
     * Play services are often not ready when the process starts, and can stay unreachable for a long time when the
     * process is started in background after a boot or an app update. The next refresh only happens when the user
     * opens an activity, so retry without limit until the purchase state is settled, so a purchase can be restored and
     * acknowledged before Play refunds it.
     */
    suspend fun refreshPurchasesUntilSettled(
        purchasesQuery: suspend () -> PurchasesQueryResult,
        ackQuery: suspend (Purchase) -> BillingResult,
    ) {
        retryWithBackoff { _isStateSettled.value || handlePurchasesQueryResult(purchasesQuery(), ackQuery) }
    }

    /**
     * Google Play checks the ownership on its servers for the billing flow, but answers the purchases query from a
     * local cache that can miss the purchase. Once the billing flow reported the product as already owned, retry until
     * the purchase is found, without handling it as missing in the meantime.
     */
    suspend fun refreshPurchasesUntilFound(
        purchasesQuery: suspend () -> PurchasesQueryResult,
        ackQuery: suspend (Purchase) -> BillingResult,
    ) {
        var isPurchaseMissing = false
        val isSettled = retryWithBackoff(maxAttempts = PURCHASES_QUERY_MAX_ATTEMPTS) {
            val result = purchasesQuery()
            isPurchaseMissing = result is PurchasesQueryResult.Success && result.purchase == null
            if (isPurchaseMissing) {
                Log.i(TAG, "Product is already owned but its purchase is not available yet")
                false
            } else {
                handlePurchasesQueryResult(result, ackQuery)
            }
        }

        // Query and acknowledge failures are reported on their own.
        if (!isSettled && isPurchaseMissing) {
            Log.w(TAG, "Product is already owned but its purchase was never found")
            issueReporter.report(BillingIssue.OWNED_PURCHASE_NOT_FOUND)
            extras.update { it.copy(isOwnedPurchaseNotFound = true) }
        }
    }

    /** Returns false if Google Play couldn't settle the purchase state and the query should be retried later. */
    suspend fun handlePurchasesQueryResult(
        result: PurchasesQueryResult,
        ackQuery: suspend (Purchase) -> BillingResult,
    ): Boolean =
        mutex.withLock {
            val isSettled = when (result) {
                is PurchasesQueryResult.Failure -> {
                    Log.w(TAG, "Purchases query failed with code ${result.responseCode}, keeping state ${_state.value}")
                    issueReporter.report(BillingIssue.PURCHASES_QUERY_FAILED, result.responseCode, result.debugMessage)
                    extras.update { it.copy(isQueryFailing = true) }
                    false
                }

                is PurchasesQueryResult.Success -> {
                    extras.update { it.copy(isQueryFailing = false) }
                    if (result.purchase != null) handlePurchase(result.purchase, ackQuery)
                    else {
                        handleMissingPurchase()
                        true
                    }
                }
            }

            if (isSettled) _isStateSettled.value = true
            updateCacheExtras()
            isSettled
        }

    suspend fun handleUiFlowPurchase(purchase: Purchase?, ackQuery: suspend (Purchase) -> BillingResult) {
        mutex.withLock {
            if (purchase == null) {
                Log.i(TAG, "Product purchase not yet available")
                return
            }

            handlePurchase(purchase, ackQuery)
            updateCacheExtras()
        }
    }

    /**
     * Calls [isSettled] until it returns true, or until it was called [maxAttempts] times if set. The delay between
     * each attempt doubles, up to [PURCHASES_QUERY_MAX_RETRY_DELAY]. Returns false if all attempts were made without
     * settling.
     */
    private suspend fun retryWithBackoff(maxAttempts: Int? = null, isSettled: suspend () -> Boolean): Boolean {
        var retryDelay = PURCHASES_QUERY_INITIAL_RETRY_DELAY
        var attempt = 1
        while (!isSettled()) {
            if (attempt == maxAttempts) return false

            delay(retryDelay)
            retryDelay = minOf(retryDelay * 2, PURCHASES_QUERY_MAX_RETRY_DELAY)
            attempt++
        }
        return true
    }

    /** Returns false if the purchase couldn't be acknowledged. */
    private suspend fun handlePurchase(purchase: Purchase, ackQuery: suspend (Purchase) -> BillingResult): Boolean {
        extras.update { it.copy(playPurchase = purchase.toProPurchase(), isOwnedPurchaseNotFound = false) }

        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) {
            Log.i(TAG, "Product purchase state: ${purchase.purchaseState}")
            _state.emit(purchase.toPurchaseState())
            return true
        }

        if (!signatureVerifier.isValid(purchase.originalJson, purchase.signature)) {
            Log.e(TAG, "Invalid signature. Check to make sure your public key is correct.")
            issueReporter.report(BillingIssue.INVALID_SIGNATURE)
            if (getValidCachedPurchase() == null) _state.emit(InAppPurchaseState.ERROR)
            return true
        }

        if (!purchase.isAcknowledged) {
            Log.i(TAG, "Product purchase state: PURCHASED")
            // A user with a confirmed purchase must not see the paywall while Play waits for the acknowledgement.
            _state.emit(
                if (getValidCachedPurchase() != null) InAppPurchaseState.PURCHASED_AND_ACKNOWLEDGED
                else InAppPurchaseState.PURCHASED
            )

            val ackResult = ackQuery(purchase)
            if (ackResult.responseCode != BillingClient.BillingResponseCode.OK) {
                Log.w(TAG, "Purchase acknowledgement failed with code ${ackResult.responseCode}")
                issueReporter.report(BillingIssue.ACKNOWLEDGE_FAILED, ackResult.responseCode, ackResult.debugMessage)
                extras.update { it.copy(isAcknowledgeFailing = true) }
                return false
            }
            Log.i(TAG, "Product purchase state: PURCHASED_AND_ACKNOWLEDGED")
        }

        extras.update { it.copy(isAcknowledgeFailing = false) }
        _state.emit(InAppPurchaseState.PURCHASED_AND_ACKNOWLEDGED)
        cachePurchase(purchase)
        return true
    }

    /**
     * Google Play can wrongly report a purchased product as not owned when its local cache is broken. If we have a
     * confirmed purchase, only revoke it once Play has consistently reported it missing for [MISSING_PURCHASE_GRACE_MS].
     */
    private suspend fun handleMissingPurchase() {
        extras.update { it.copy(playPurchase = null) }

        val cachedPurchase = getValidCachedPurchase()
        if (cachedPurchase == null) {
            Log.i(TAG, "Product purchase not found")
            _state.emit(InAppPurchaseState.NOT_PURCHASED)
            return
        }

        val now = currentTimeMs()
        if (cachedPurchase.missingSinceMs == null && cachedPurchase.isConfirmedRecently(now)) {
            Log.i(TAG, "Product purchase not found but confirmed recently, Google Play is not up to date yet")
            _state.emit(InAppPurchaseState.PURCHASED_AND_ACKNOWLEDGED)
            return
        }

        val missingSince = cachedPurchase.missingSinceMs
            ?: now.also {
                purchaseCache.setMissingSince(it)
                issueReporter.report(BillingIssue.CACHED_PURCHASE_MISSING)
            }

        if (now - missingSince < MISSING_PURCHASE_GRACE_MS) {
            Log.w(TAG, "Product purchase not found but cached, keeping it until grace period ends")
            _state.emit(InAppPurchaseState.PURCHASED_AND_ACKNOWLEDGED)
            return
        }

        Log.w(TAG, "Product purchase not found for too long, revoking cached purchase")
        issueReporter.report(BillingIssue.CACHED_PURCHASE_REVOKED)
        purchaseCache.revoke(
            RevokedPurchase(
                purchase = cachedPurchase.toProPurchase() ?: ProPurchase(orderId = null, purchaseTimeMs = null),
                revokedAtMs = now,
            )
        )
        _state.emit(InAppPurchaseState.NOT_PURCHASED)
    }

    private suspend fun getValidCachedPurchase(): CachedPurchase? {
        val cachedPurchase = purchaseCache.get() ?: return null
        if (signatureVerifier.isValid(cachedPurchase.originalJson, cachedPurchase.signature)) return cachedPurchase

        Log.w(TAG, "Cached purchase signature is invalid, clearing it")
        purchaseCache.clear()
        return null
    }

    /** Also saves the verification time, so the cache is written on each confirmation from Google Play. */
    private suspend fun cachePurchase(purchase: Purchase) {
        val now = currentTimeMs()
        reportRecoveredPurchase(now)
        purchaseCache.save(purchase.originalJson, purchase.signature, now)
    }

    private suspend fun reportRecoveredPurchase(now: Long) {
        val missingSinceMs = purchaseCache.get()?.missingSinceMs
        val debugMessage = when {
            missingSinceMs != null -> "during grace period, missing for ${(now - missingSinceMs).toDaysString()}"
            else -> purchaseCache.getRevoked()?.let { revoked ->
                "after revocation, revoked for ${(now - revoked.revokedAtMs).toDaysString()}"
            }
        } ?: return

        Log.i(TAG, "Missing purchase found again $debugMessage")
        issueReporter.report(BillingIssue.MISSING_PURCHASE_RECOVERED, debugMessage = debugMessage)
    }

    private suspend fun updateCacheExtras() {
        val cachedPurchase = purchaseCache.get()
        val revoked = purchaseCache.getRevoked()
        extras.update { extras ->
            extras.copy(
                cachedPurchase = cachedPurchase?.toProPurchase(),
                lastVerifiedMs = cachedPurchase?.lastVerifiedMs,
                missingSinceMs = cachedPurchase?.missingSinceMs,
                revoked = revoked,
            )
        }
    }

    private fun Purchase.toPurchaseState(): InAppPurchaseState =
        when (purchaseState) {
            Purchase.PurchaseState.UNSPECIFIED_STATE -> InAppPurchaseState.NOT_PURCHASED
            Purchase.PurchaseState.PENDING -> InAppPurchaseState.PENDING
            Purchase.PurchaseState.PURCHASED ->
                if (isAcknowledged) InAppPurchaseState.PURCHASED_AND_ACKNOWLEDGED
                else InAppPurchaseState.PURCHASED

            else -> {
                Log.e(TAG, "Purchase in unknown state: $purchaseState")
                issueReporter.report(BillingIssue.UNKNOWN_PURCHASE_STATE, purchaseState)
                InAppPurchaseState.ERROR
            }
        }
}

private data class PurchaseExtras(
    /** Last purchase returned by Google Play in this process, whatever its state. */
    val playPurchase: ProPurchase? = null,
    val cachedPurchase: ProPurchase? = null,
    val lastVerifiedMs: Long? = null,
    val missingSinceMs: Long? = null,
    val revoked: RevokedPurchase? = null,
    val isAcknowledgeFailing: Boolean = false,
    val isOwnedPurchaseNotFound: Boolean = false,
    val isQueryFailing: Boolean = false,
)

/**
 * Right after a purchase, the purchases query is answered from a Google Play cache that doesn't have it yet. The
 * difference is checked as a range, so a clock set back after the confirmation can't delay the grace period forever.
 */
private fun CachedPurchase.isConfirmedRecently(now: Long): Boolean =
    lastVerifiedMs?.let { verifiedMs -> now - verifiedMs in 0 until RECENTLY_CONFIRMED_PURCHASE_MS } ?: false

private fun Long.toDaysString(): String =
    "%.1f days".format(Locale.US, milliseconds.toDouble(DurationUnit.DAYS))

internal enum class InAppPurchaseState {
    NOT_PURCHASED,
    PENDING,
    PURCHASED,
    PURCHASED_AND_ACKNOWLEDGED,
    ERROR
}

internal val MISSING_PURCHASE_GRACE_MS = 30.days.inWholeMilliseconds
/** Time after a confirmation from Google Play during which a missing purchase is not handled as missing. */
@VisibleForTesting
internal val RECENTLY_CONFIRMED_PURCHASE_MS = 1.hours.inWholeMilliseconds
/**
 * Attempts to find a purchase reported as already owned by the billing flow. With the doubling delay, the last attempt
 * is made ~2.5 minutes after the first one.
 */
@VisibleForTesting
internal const val PURCHASES_QUERY_MAX_ATTEMPTS = 6
@VisibleForTesting
internal val PURCHASES_QUERY_INITIAL_RETRY_DELAY = 5.seconds
@VisibleForTesting
internal val PURCHASES_QUERY_MAX_RETRY_DELAY = 15.minutes
private const val TAG = "PurchaseManager"
