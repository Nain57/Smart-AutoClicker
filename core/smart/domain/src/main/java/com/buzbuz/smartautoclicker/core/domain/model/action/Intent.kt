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
package com.buzbuz.smartautoclicker.core.domain.model.action

import android.content.ComponentName
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentExtra
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentTarget

/**
 * Intent action.
 *
 * @param id the unique identifier for the action.
 * @param eventId the identifier of the event for this action.
 * @param name the name of the action.
 * @param target what this intent interacts with.
 * @param isBroadcast true if this intent should be a broadcast, false for a startActivity. Not used for a third party
 *                    app.
 * @param intentAction the action of the intent. Not used for a third party app.
 * @param componentName the component name for the intent. Can be null for a broadcast. Not used for a third party app.
 * @param flags the flags for the intent. Not used for a third party app.
 * @param extras the list of extras to sent with the intent.
 * @param appMessage third party apps only: the message to send, such as the Tasker task name or the event name.
 */
data class Intent(
    override val id: Identifier,
    override val eventId: Identifier,
    override val name: String? = null,
    override var priority: Int,
    val target: IntentTarget,
    val isBroadcast: Boolean,
    val intentAction: String? = null,
    val componentName: ComponentName? = null,
    val flags: Int? = null,
    val extras: List<IntentExtra<out Any>>? = null,
    val appMessage: String? = null,
) : Action() {

    override fun isComplete(): Boolean {
        if (!super.isComplete()) return false

        if (extras?.all { extra -> extra.isComplete() } == false) return false

        return if (target.app != null) !appMessage.isNullOrEmpty()
        else intentAction != null && flags != null
    }

    override fun hashCodeNoIds(): Int =
        name.hashCode() + target.hashCode() + isBroadcast.hashCode() + intentAction.hashCode() +
                componentName.hashCode() + flags.hashCode() + extras.hashCode() + appMessage.hashCode()

    override fun deepCopy(): Intent = copy(name = "" + name)
}