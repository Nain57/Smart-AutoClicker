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
package com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.base.interfaces.Completable
import com.buzbuz.smartautoclicker.core.base.interfaces.Identifiable
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent

/**
 * Toggle applied by a [ToggleEvent] action.
 *
 * @param toggleTarget the kind of item targeted by this toggle.
 * @param toggleTargetId the identifier of the targeted item: an event or an event group, depending on [toggleTarget].
 */
data class EventToggle(
    override val id: Identifier,
    val actionId: Identifier,
    val toggleTarget: ToggleTarget,
    val toggleTargetId: Identifier?,
    val toggleType: ToggleEvent.ToggleType,
): Identifiable, Completable {

    override fun isComplete(): Boolean = true
}