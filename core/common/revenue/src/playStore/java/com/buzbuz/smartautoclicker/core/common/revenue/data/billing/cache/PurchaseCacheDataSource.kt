/*
 * Copyright (C) 2026 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.core.common.revenue.data.billing.cache

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.buzbuz.smartautoclicker.core.base.PreferencesDataStore
import com.buzbuz.smartautoclicker.core.base.di.Dispatcher
import com.buzbuz.smartautoclicker.core.base.di.HiltCoroutineDispatchers.IO
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.ProPurchase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton


@Singleton
internal class PurchaseCacheDataSource @Inject constructor(
    @ApplicationContext context: Context,
    @Dispatcher(IO) ioDispatcher: CoroutineDispatcher,
) : PurchaseCache {

    private val dataStore: PreferencesDataStore =
        PreferencesDataStore(context, ioDispatcher, PREFERENCES_FILE_NAME)

    override suspend fun get(): CachedPurchase? {
        val preferences = dataStore.data.first()
        return CachedPurchase(
            originalJson = preferences[KEY_ORIGINAL_JSON] ?: return null,
            signature = preferences[KEY_SIGNATURE] ?: return null,
            missingSinceMs = preferences[KEY_MISSING_SINCE],
            lastVerifiedMs = preferences[KEY_LAST_VERIFIED],
        )
    }

    override suspend fun save(originalJson: String, signature: String, verifiedAtMs: Long) {
        dataStore.edit { preferences ->
            preferences[KEY_ORIGINAL_JSON] = originalJson
            preferences[KEY_SIGNATURE] = signature
            preferences[KEY_LAST_VERIFIED] = verifiedAtMs
            preferences.remove(KEY_MISSING_SINCE)
            preferences.removeRevoked()
        }
    }

    override suspend fun setMissingSince(timestampMs: Long) {
        dataStore.edit { preferences -> preferences[KEY_MISSING_SINCE] = timestampMs }
    }

    override suspend fun clear() {
        dataStore.edit { preferences -> preferences.removePurchase() }
    }

    override suspend fun getRevoked(): RevokedPurchase? {
        val preferences = dataStore.data.first()
        return RevokedPurchase(
            purchase = ProPurchase(
                orderId = preferences[KEY_REVOKED_ORDER_ID],
                purchaseTimeMs = preferences[KEY_REVOKED_PURCHASE_TIME],
            ),
            revokedAtMs = preferences[KEY_REVOKED_AT] ?: return null,
        )
    }

    override suspend fun revoke(revoked: RevokedPurchase) {
        dataStore.edit { preferences ->
            preferences.removePurchase()
            preferences.removeRevoked()
            preferences[KEY_REVOKED_AT] = revoked.revokedAtMs
            revoked.purchase.orderId?.let { preferences[KEY_REVOKED_ORDER_ID] = it }
            revoked.purchase.purchaseTimeMs?.let { preferences[KEY_REVOKED_PURCHASE_TIME] = it }
        }
    }

    private fun MutablePreferences.removePurchase() {
        remove(KEY_ORIGINAL_JSON)
        remove(KEY_SIGNATURE)
        remove(KEY_MISSING_SINCE)
        remove(KEY_LAST_VERIFIED)
    }

    private fun MutablePreferences.removeRevoked() {
        remove(KEY_REVOKED_AT)
        remove(KEY_REVOKED_ORDER_ID)
        remove(KEY_REVOKED_PURCHASE_TIME)
    }
}

private const val PREFERENCES_FILE_NAME = "billing_cache"
private val KEY_ORIGINAL_JSON: Preferences.Key<String> = stringPreferencesKey("purchaseOriginalJson")
private val KEY_SIGNATURE: Preferences.Key<String> = stringPreferencesKey("purchaseSignature")
private val KEY_MISSING_SINCE: Preferences.Key<Long> = longPreferencesKey("purchaseMissingSince")
private val KEY_LAST_VERIFIED: Preferences.Key<Long> = longPreferencesKey("purchaseLastVerified")
private val KEY_REVOKED_AT: Preferences.Key<Long> = longPreferencesKey("revokedAt")
private val KEY_REVOKED_ORDER_ID: Preferences.Key<String> = stringPreferencesKey("revokedOrderId")
private val KEY_REVOKED_PURCHASE_TIME: Preferences.Key<Long> = longPreferencesKey("revokedPurchaseTime")
