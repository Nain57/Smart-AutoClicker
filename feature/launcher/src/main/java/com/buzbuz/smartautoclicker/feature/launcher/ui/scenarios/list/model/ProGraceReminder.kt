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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model

import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.ProStatus

import kotlin.time.Duration.Companion.days

/**
 * Reminds the user that Google Play can't find their Pro purchase, and that Pro will end at [graceEndMs].
 *
 * @param graceEndMs end of the grace period, in epoch ms.
 */
data class ProGraceReminderUiState(
    val graceEndMs: Long,
)

/**
 * @param dismissedAtMs the last time the user dismissed the reminder, in epoch ms. 0 if never.
 * @return the reminder to display during the last days of the grace period, null if there is none.
 */
internal fun ProStatus.toGraceReminder(dismissedAtMs: Long, nowMs: Long): ProGraceReminderUiState? {
    if (this !is ProStatus.GracePeriod) return null
    if (nowMs < graceEndMs - PRO_GRACE_REMINDER_DURATION_MS) return null
    if (nowMs in dismissedAtMs until dismissedAtMs + PRO_GRACE_REMINDER_DISMISS_DURATION_MS) return null

    return ProGraceReminderUiState(graceEndMs)
}

/** The reminder is displayed during the last days of the grace period only. */
internal val PRO_GRACE_REMINDER_DURATION_MS: Long = 7.days.inWholeMilliseconds
/** Once dismissed, the reminder comes back after this delay. */
internal val PRO_GRACE_REMINDER_DISMISS_DURATION_MS: Long = 1.days.inWholeMilliseconds
