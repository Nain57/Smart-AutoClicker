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
package com.buzbuz.smartautoclicker.feature.launcher.ui.settings.pro

import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.ProStatus

/** State of the Pro field of the settings. Not displayed when the app flavour has no billing. */
data class ProFieldUiState(
    val status: ProStatus,
    val check: ProCheckState,
)

/** Progress and result of the last "check again" request. */
enum class ProCheckState {
    IDLE,
    CHECKING,
    /** Google Play didn't answer in time. */
    PLAY_UNREACHABLE,
    /** Google Play answered, but still doesn't report the purchase. */
    STILL_NOT_FOUND,
}

/** True when Google Play doesn't report a purchase the user is supposed to own. */
internal fun ProStatus.isPurchaseMissing(): Boolean =
    this is ProStatus.GracePeriod || this is ProStatus.Revoked || this is ProStatus.OwnedNotDelivered
