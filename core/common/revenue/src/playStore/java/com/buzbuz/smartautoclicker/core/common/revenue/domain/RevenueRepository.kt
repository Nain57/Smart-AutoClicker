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
package com.buzbuz.smartautoclicker.core.common.revenue.domain

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.annotation.VisibleForTesting

import com.buzbuz.smartautoclicker.core.base.addDumpTabulationLvl
import com.buzbuz.smartautoclicker.core.base.di.Dispatcher
import com.buzbuz.smartautoclicker.core.base.di.HiltCoroutineDispatchers
import com.buzbuz.smartautoclicker.core.base.dumpWithTimeout
import com.buzbuz.smartautoclicker.core.common.quality.domain.Quality
import com.buzbuz.smartautoclicker.core.common.quality.domain.QualityRepository
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.UserBillingState
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.UserConsentState
import com.buzbuz.smartautoclicker.core.common.revenue.data.InstallSourceDataSource
import com.buzbuz.smartautoclicker.core.common.revenue.data.UserConsentDataSource
import com.buzbuz.smartautoclicker.core.common.revenue.data.ads.InterstitialAdsDataSource
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.RemoteAdState
import com.buzbuz.smartautoclicker.core.common.revenue.data.billing.BillingDataSource
import com.buzbuz.smartautoclicker.core.common.revenue.data.billing.InAppPurchaseState
import com.buzbuz.smartautoclicker.core.common.revenue.data.billing.MISSING_PURCHASE_GRACE_MS
import com.buzbuz.smartautoclicker.core.common.revenue.data.billing.PurchaseDetails
import com.buzbuz.smartautoclicker.core.common.revenue.data.billing.issue.BillingIssueReporter
import com.buzbuz.smartautoclicker.core.common.revenue.data.billing.sdk.InAppProduct
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.AdState
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.ProDiagnostics
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.ProModeInfo
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.ProPurchase
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.ProStatus
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.PurchaseState

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

import java.io.PrintWriter
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds


@Singleton
internal class RevenueRepository @Inject constructor(
    @ApplicationContext context: Context,
    @Dispatcher(HiltCoroutineDispatchers.IO) ioDispatcher: CoroutineDispatcher,
    private val userConsentDataSource: UserConsentDataSource,
    private val adsDataSource: InterstitialAdsDataSource,
    private val billingDataSource: BillingDataSource,
    private val installSourceDataSource: InstallSourceDataSource,
    private val billingIssueReporter: BillingIssueReporter,
    qualityRepository: QualityRepository,
): IRevenueRepository {

    private val coroutineScopeIo: CoroutineScope =
        CoroutineScope(SupervisorJob() + ioDispatcher)

    /** Reset the ad watched state after a while */
    private var resetAdJob: Job? = null

    private val trialRequest: MutableStateFlow<Boolean> =
        MutableStateFlow(false)

    private val trialRequestCount: MutableStateFlow<Int> =
        MutableStateFlow(0)

    override val proModeInfo: Flow<ProModeInfo?> =
        billingDataSource.product.map(::toProModeInfo)

    override val userConsentState: Flow<UserConsentState> =
        combine(
            billingDataSource.purchaseState,
            userConsentDataSource.isInitialized,
            userConsentDataSource.isUserConsentingForAds,
            ::toUserConsentState,
        )

    override val isPrivacySettingRequired: Flow<Boolean> =
        userConsentDataSource.isPrivacyOptionsRequired

    override val adsState: StateFlow<AdState> =
        adsDataSource.remoteAdState.map(::toAdState)
            .stateIn(coroutineScopeIo, SharingStarted.Eagerly, AdState.NOT_INITIALIZED)

    override val purchaseState: StateFlow<PurchaseState> =
        combine(
            billingDataSource.purchaseState,
            billingDataSource.product,
            ::toPurchaseState,
        ).stateIn(coroutineScopeIo, SharingStarted.Eagerly, PurchaseState.CANNOT_PURCHASE)

    override val trialAvailable: Flow<Boolean> =
        trialRequestCount.map { requestCount -> requestCount < MAX_TRIAL_COUNT }

    private val _paywallFinished: MutableSharedFlow<Unit> = MutableSharedFlow(extraBufferCapacity = 1)
    override val paywallFinished: SharedFlow<Unit> = _paywallFinished

    override val userBillingState: StateFlow<UserBillingState> = combine(
        adsState,
        purchaseState,
        trialRequest,
        qualityRepository.quality,
        ::toUserBillingState,
    ).stateIn(coroutineScopeIo, SharingStarted.Eagerly, UserBillingState.AD_REQUESTED)

    override val proStatus: StateFlow<ProStatus> = combine(
        billingDataSource.purchaseDetails,
        billingDataSource.product,
        ::toProStatus,
    ).stateIn(coroutineScopeIo, SharingStarted.Eagerly, ProStatus.BillingUnavailable(isVerifying = true))


    init {
        // Once the user has given his consent, initialize the ads sdk
        initAdsOnConsentFlow(context, userConsentDataSource.isUserConsentingForAds, adsState)
            .launchIn(coroutineScopeIo)

        // Some user state are temporary, monitor that and act accordingly
        userStateInvalidatorFlow(userBillingState)
            .launchIn(coroutineScopeIo)
    }


    override fun startUserConsentRequestUiFlowIfNeeded(activity: Activity) {
        if (userBillingState.value == UserBillingState.PURCHASED) return
        userConsentDataSource.requestUserConsent(activity)
    }

    override fun startPrivacySettingUiFlow(activity: Activity) {
        userConsentDataSource.showPrivacyOptionsForm(activity)
    }

    override fun loadAdIfNeeded(context: Context) {
        if (userBillingState.value != UserBillingState.AD_REQUESTED) return
        adsDataSource.loadAd(context)
    }

    override fun showAd(activity: Activity) {
        when (adsState.value) {
            AdState.READY -> adsDataSource.showAd(activity)
            AdState.ERROR -> adsDataSource.forceShown()
            else -> Unit
        }
    }

    override fun notifyPaywallFinished() {
        _paywallFinished.tryEmit(Unit)
    }

    override fun startPlayStoreBillingUiFlow(activity: Activity) {
        if (purchaseState.value != PurchaseState.NOT_PURCHASED) return
        billingDataSource.launchBillingFlow(activity)
    }

    override fun requestTrial() {
        Log.d(TAG, "User requesting trial period")
        trialRequest.value = true
    }

    override fun refreshPurchases() {
        coroutineScopeIo.launch {
            billingDataSource.refreshPurchases()
        }
    }

    override suspend fun refreshUnsettledPurchases() {
        withTimeoutOrNull(UNSETTLED_PURCHASES_REFRESH_TIMEOUT) {
            billingDataSource.refreshUnsettledPurchases()

            // The user billing state is computed asynchronously, wait for it to grant the purchase.
            if (billingDataSource.purchaseState.first() == InAppPurchaseState.PURCHASED_AND_ACKNOWLEDGED) {
                userBillingState.first { it == UserBillingState.PURCHASED }
            }
        }
    }

    override suspend fun checkPurchasesAgain(): Boolean =
        withTimeoutOrNull(CHECK_PURCHASES_AGAIN_TIMEOUT) { billingDataSource.checkPurchases() } ?: false

    override fun getProDiagnostics(): ProDiagnostics {
        val status = proStatus.value
        return ProDiagnostics(
            status = status.diagnosticName(),
            orderId = status.purchase()?.orderId,
            purchaseTimeMs = status.purchase()?.purchaseTimeMs,
            lastVerifiedMs = when (status) {
                is ProStatus.Cached -> status.lastVerifiedMs
                is ProStatus.GracePeriod -> status.lastVerifiedMs
                else -> null
            },
            missingSinceMs = (status as? ProStatus.GracePeriod)?.missingSinceMs,
            revokedAtMs = (status as? ProStatus.Revoked)?.revokedAtMs,
            lastBillingIssue = billingIssueReporter.lastIssueKey,
            installerPackageName = installSourceDataSource.installerPackageName,
        )
    }

    override fun consumeTrial(): Duration? {
        if (!trialRequest.value) return null

        Log.d(TAG, "User consuming trial period")

        trialRequest.value = false
        trialRequestCount.value += 1
        return TRIAL_SESSION_DURATION_DURATION
    }


    private fun toProStatus(details: PurchaseDetails, product: InAppProduct?): ProStatus =
        when (details.state) {
            InAppPurchaseState.PURCHASED_AND_ACKNOWLEDGED -> when {
                details.missingSinceMs != null -> ProStatus.GracePeriod(
                    purchase = details.purchase,
                    lastVerifiedMs = details.lastVerifiedMs,
                    missingSinceMs = details.missingSinceMs,
                    graceEndMs = details.missingSinceMs + MISSING_PURCHASE_GRACE_MS,
                    isInstalledFromPlay = installSourceDataSource.isInstalledFromPlay,
                )
                details.isSettled -> ProStatus.Verified(details.purchase)
                else -> ProStatus.Cached(details.purchase, details.lastVerifiedMs)
            }

            InAppPurchaseState.PURCHASED -> ProStatus.Finalizing(details.purchase, details.isAcknowledgeFailing)
            InAppPurchaseState.PENDING -> ProStatus.PaymentPending
            InAppPurchaseState.ERROR -> ProStatus.Error

            InAppPurchaseState.NOT_PURCHASED -> when {
                details.isOwnedPurchaseNotFound ->
                    ProStatus.OwnedNotDelivered(installSourceDataSource.isInstalledFromPlay)
                details.revoked != null -> ProStatus.Revoked(
                    purchase = details.revoked.purchase,
                    revokedAtMs = details.revoked.revokedAtMs,
                    price = product?.price,
                    isInstalledFromPlay = installSourceDataSource.isInstalledFromPlay,
                )
                product != null -> ProStatus.NotPurchased(product.price)
                else -> ProStatus.BillingUnavailable(isVerifying = !details.isSettled && !details.isQueryFailing)
            }
        }

    private fun toProModeInfo(product: InAppProduct?): ProModeInfo? =
        product?.let { ProModeInfo(it.title, it.description, it.price) }

    private fun initAdsOnConsentFlow(context: Context, consent: Flow<Boolean>, adsState: Flow<AdState>) : Flow<Unit> =
        combine(consent, adsState) { isConsenting, state ->
            if (!isConsenting || state != AdState.NOT_INITIALIZED) return@combine

            Log.i(TAG, "User consenting for ads, initialize ads SDK")
            adsDataSource.initialize(context)
        }

    private fun userStateInvalidatorFlow(userBillingState: Flow<UserBillingState>) : Flow<Any> =
        userBillingState.onEach { state ->
            if (state != UserBillingState.AD_WATCHED) return@onEach

            resetAdJob?.cancel()
            resetAdJob = coroutineScopeIo.launch {
                Log.i(TAG, "Ad watched, starting grace delay")
                delay(AD_WATCHED_STATE_DURATION)
                Log.i(TAG, "Ad watched grace delay over, reset ad data source")

                adsDataSource.reset()
                resetAdJob = null
            }
        }


    override fun dump(writer: PrintWriter, prefix: CharSequence) {
        super.dump(writer, prefix)
        val contentPrefix = prefix.addDumpTabulationLvl()

        writer.apply {
            append(contentPrefix)
                .append("- userConsentState=${userConsentState.dumpWithTimeout()}; ")
                .append("adsState=${adsState.value}; ")
                .append("purchaseState=${purchaseState.value}; ")
                .append("proStatus=${proStatus.value.diagnosticName()}; ")
                .println()
            append(contentPrefix)
                .append("- proModeInfo=${proModeInfo.dumpWithTimeout()}; ")
                .println()
        }
    }
}

private fun toUserConsentState(purchaseState: InAppPurchaseState, isConsentInit: Boolean, isConsenting: Boolean): UserConsentState =
    when {
        purchaseState == InAppPurchaseState.PURCHASED_AND_ACKNOWLEDGED -> UserConsentState.ADS_NOT_NEEDED
        isConsenting -> UserConsentState.CAN_REQUEST_ADS
        isConsentInit && !isConsenting -> UserConsentState.CANNOT_REQUEST_ADS
        else -> UserConsentState.UNKNOWN
    }

private fun toAdState(remoteAdState: RemoteAdState): AdState =
    when (remoteAdState) {
        RemoteAdState.SdkNotInitialized -> AdState.NOT_INITIALIZED
        RemoteAdState.Initialized -> AdState.INITIALIZED
        RemoteAdState.Loading -> AdState.LOADING
        is RemoteAdState.NotShown -> AdState.READY
        RemoteAdState.Showing -> AdState.SHOWING
        is RemoteAdState.Shown -> AdState.VALIDATED

        is RemoteAdState.Error.LoadingError,
        is RemoteAdState.Error.ShowError,
        RemoteAdState.Error.NoImpressionError -> AdState.ERROR
    }

private fun toPurchaseState(state: InAppPurchaseState, product: InAppProduct?): PurchaseState =
    when {
        state == InAppPurchaseState.PURCHASED_AND_ACKNOWLEDGED -> PurchaseState.PURCHASED
        state == InAppPurchaseState.PURCHASED -> PurchaseState.PENDING
        state == InAppPurchaseState.PENDING -> PurchaseState.PENDING
        state == InAppPurchaseState.NOT_PURCHASED && product != null -> PurchaseState.NOT_PURCHASED
        else -> PurchaseState.CANNOT_PURCHASE
    }

private fun toUserBillingState(adState: AdState, purchaseState: PurchaseState, trial: Boolean, quality: Quality): UserBillingState =
    when {
        purchaseState == PurchaseState.PURCHASED -> UserBillingState.PURCHASED
        quality != Quality.High -> UserBillingState.EXEMPTED
        adState == AdState.VALIDATED -> UserBillingState.AD_WATCHED
        trial -> UserBillingState.TRIAL
        else -> UserBillingState.AD_REQUESTED
    }

private fun ProStatus.purchase(): ProPurchase? =
    when (this) {
        is ProStatus.Verified -> purchase
        is ProStatus.Cached -> purchase
        is ProStatus.GracePeriod -> purchase
        is ProStatus.Revoked -> purchase
        is ProStatus.Finalizing -> purchase
        else -> null
    }

/** Class names are obfuscated in release builds. */
private fun ProStatus.diagnosticName(): String =
    when (this) {
        ProStatus.NotAvailable -> "NOT_AVAILABLE"
        is ProStatus.Verified -> "VERIFIED"
        is ProStatus.Cached -> "CACHED"
        is ProStatus.GracePeriod -> "GRACE_PERIOD"
        is ProStatus.Revoked -> "REVOKED"
        ProStatus.PaymentPending -> "PAYMENT_PENDING"
        is ProStatus.Finalizing -> if (isAcknowledgeFailing) "FINALIZING_ACK_FAILING" else "FINALIZING"
        is ProStatus.OwnedNotDelivered -> "OWNED_NOT_DELIVERED"
        is ProStatus.BillingUnavailable -> if (isVerifying) "BILLING_UNAVAILABLE_VERIFYING" else "BILLING_UNAVAILABLE"
        ProStatus.Error -> "ERROR"
        is ProStatus.NotPurchased -> "NOT_PURCHASED"
    }

val TRIAL_SESSION_DURATION_DURATION = 30.minutes
@VisibleForTesting internal val AD_WATCHED_STATE_DURATION = 30.minutes
/** Keeps the user waiting before the paywall only for a short time when Google Play is slow or unreachable. */
@VisibleForTesting internal val UNSETTLED_PURCHASES_REFRESH_TIMEOUT = 5.seconds
@VisibleForTesting internal val CHECK_PURCHASES_AGAIN_TIMEOUT = 10.seconds

private const val MAX_TRIAL_COUNT = 3
private const val TAG = "RevenueRepository"