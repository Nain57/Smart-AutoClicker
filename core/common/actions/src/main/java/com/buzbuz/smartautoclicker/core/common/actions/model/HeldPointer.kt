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
package com.buzbuz.smartautoclicker.core.common.actions.model

import com.buzbuz.smartautoclicker.core.common.actions.AndroidActionExecutor
import com.buzbuz.smartautoclicker.core.common.actions.gesture.builder.AndroidGestureBuilder

/**
 * A pointer left down on the screen by a gesture holding its first finger.
 *
 * It is an opaque handle on what the system currently has down: only [AndroidGestureBuilder] can create one, and it
 * must be given back to [AndroidGestureBuilder.build] for every gesture executed while it is held, as returned by
 * [AndroidActionExecutor.getHeldPointer]. The system only honours a continuation when the first step of the dispatched
 * gesture holds exactly one stroke for each pointer currently down, so a gesture ignoring the held pointer would have
 * the hold cancelled.
 */
interface HeldPointer {

    /**
     * What the gesture holding the pointer was executed for, as given to [AndroidGestureBuilder.build]. The gestures
     * carrying the pointer along keep it, only a gesture taking the hold over replaces it: it always tells who the
     * pointer currently down belongs to.
     */
    val owner: Any?
}
