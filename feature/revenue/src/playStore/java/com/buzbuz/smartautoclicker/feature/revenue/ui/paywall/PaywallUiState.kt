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
package com.buzbuz.smartautoclicker.feature.revenue.ui.paywall

import com.buzbuz.smartautoclicker.feature.revenue.domain.ProModePurchaseState

internal sealed interface PaywallUiState {

    /** Waiting for Google Play, or for the ad to be closed. */
    data object Loading : PaywallUiState

    /** The user must choose between the trial, an ad or the purchase. */
    data class NotPurchased(
        val trial: TrialButtonUiState,
        val ad: AdButtonUiState,
        val purchase: ProModePurchaseState,
    ) : PaywallUiState

    /** The user owns the pro mode, the paywall is not needed anymore. */
    data object Purchased : PaywallUiState

    /** The ad has been watched, the scenario will start. */
    data object AdWatched : PaywallUiState

    /** Nothing left to display, the paywall can be dismissed. */
    data object Finished : PaywallUiState
}

internal data class TrialButtonUiState(
    val durationMinutes: Int,
    val enabled: Boolean,
)

internal enum class AdButtonUiState {
    LOADING,
    READY,
    DISABLED,
    ERROR,
}
