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
package com.buzbuz.smartautoclicker.core.domain.model.event

/** What the processor does once an [Event] is fulfilled and its actions are executed. */
enum class EventExecutionFlow {
    /** Stop processing this frame. The next frame restarts from the first event of the list. */
    BREAK_FRAME,
    /** Skip the remaining events of this event's group, and continue with the next group on the same frame. */
    BREAK_GROUP,
    /** Continue with the next event of the list, on the same frame. */
    CONTINUE,
}
