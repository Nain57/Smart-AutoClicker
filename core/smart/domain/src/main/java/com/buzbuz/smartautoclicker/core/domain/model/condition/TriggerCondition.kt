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
package com.buzbuz.smartautoclicker.core.domain.model.condition

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation

sealed class TriggerCondition: Condition() {

    override fun hashCodeNoIds(): Int =
        name.hashCode()

    data class OnBroadcastReceived(
        override val id: Identifier,
        override val eventId: Identifier,
        override val name: String,
        override var priority: Int,
        val intentAction: String,
        override val link: ConditionLink = ConditionLink(),
    ) : TriggerCondition() {

        override fun isComplete(): Boolean =
            super.isComplete() && intentAction.isNotEmpty()

        override fun hashCodeNoIds(): Int =
            super.hashCode() + intentAction.hashCode() + priority.hashCode() + link.hashCode()
    }

    data class OnCounterCountReached(
        override val id: Identifier,
        override val eventId: Identifier,
        override val name: String,
        override var priority: Int,
        val counterName: String,
        val comparisonOperation: ComparisonOperation,
        val counterValue: CounterOperationValue,
        override val link: ConditionLink = ConditionLink(),
    ) : TriggerCondition() {

        override fun isComplete(): Boolean =
            super.isComplete() && counterName.isNotEmpty() && counterValue.isComplete() &&
                    counterValue !is CounterOperationValue.Condition

        override fun hashCodeNoIds(): Int =
            super.hashCode() + counterName.hashCode() + comparisonOperation.hashCode() + counterValue.hashCode() +
                priority.hashCode() + link.hashCode()
    }

    data class OnTimerReached(
        override val id: Identifier,
        override val eventId: Identifier,
        override val name: String,
        override var priority: Int,
        val durationMs: Long,
        val restartWhenReached: Boolean,
        override val link: ConditionLink = ConditionLink(),
    ) : TriggerCondition() {

        override fun isComplete(): Boolean =
            super.isComplete() && durationMs > 0

        override fun hashCodeNoIds(): Int =
            super.hashCode() + durationMs.hashCode() + priority.hashCode() + link.hashCode()
    }
}