/*
 * Copyright (C) 2025 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report

sealed class DebugReportActionResult {

    data class CounterChange(
        val counterName: String,
        val previousValue: Double,
        val newValue: Double,
    ) : DebugReportActionResult()

    data class EventStateChange(
        val eventId: Long,
        val newValue: Boolean,
    ) : DebugReportActionResult()

    data class EventGroupStateChange(
        val groupId: Long,
        val newValue: Boolean,
    ) : DebugReportActionResult()
}