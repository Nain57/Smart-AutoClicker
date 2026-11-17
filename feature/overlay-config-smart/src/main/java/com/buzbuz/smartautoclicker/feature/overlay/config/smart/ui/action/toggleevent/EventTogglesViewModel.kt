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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.toggleevent

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.EventToggle
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.ToggleTarget
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

import javax.inject.Inject

/**
 * ViewModel for the [EventTogglesScreen]. The action edition must be started before creating it, the toggles are
 * created for the edited action.
 *
 * Only the groups and events of the scenario can be picked: the toggles targeting anything else are dropped.
 */
@OverlayViewModel
class EventTogglesViewModel @Inject constructor(
    destination: OverlayDestination,
    private val editionRepository: EditionRepository,
) : ViewModel() {

    private val args = destination as EventTogglesDestination

    private val scenarioEventsByGroup: Map<Identifier, List<Event>> = args.scenarioEvents.groupBy { it.groupId }

    /** The targets of the scenario, groups first, then events in the scenario order. */
    private val scenarioTargets: List<TargetKey> =
        args.scenarioGroups.map { group -> TargetKey(ToggleTarget.EVENT_GROUP, group.id) } +
                args.scenarioGroups.flatMap { group ->
                    scenarioEventsByGroup[group.id].orEmpty().map { event -> TargetKey(ToggleTarget.EVENT, event.id) }
                }

    /** The toggle type picked for each target of the scenario. Targets that are not changed are absent. */
    private val picks: MutableStateFlow<Map<TargetKey, ToggleEvent.ToggleType>> = MutableStateFlow(
        args.eventToggles
            .mapNotNull { toggle -> toggle.targetKey()?.let { key -> key to toggle.toggleType } }
            .filter { (key, _) -> key in scenarioTargets }
            .toMap()
    )

    /** The expanded state chosen by the user for each group. Groups without a choice use the default state. */
    private val userExpandedGroups: MutableStateFlow<Map<Identifier, Boolean>> = MutableStateFlow(emptyMap())

    val uiState: StateFlow<EventTogglesUiState?> = combine(picks, userExpandedGroups, ::toUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** @param type the change of the group own state, null to not change it. Has no effect on its events. */
    fun setGroupToggleType(groupId: Identifier, type: ToggleEvent.ToggleType?) {
        setToggleType(TargetKey(ToggleTarget.EVENT_GROUP, groupId), type)
    }

    /** @param type the change of the event state, null to not change it. */
    fun setEventToggleType(eventId: Identifier, type: ToggleEvent.ToggleType?) {
        setToggleType(TargetKey(ToggleTarget.EVENT, eventId), type)
    }

    fun setGroupExpanded(groupId: Identifier, expanded: Boolean) {
        userExpandedGroups.update { expandedGroups -> expandedGroups + (groupId to expanded) }
    }

    /**
     * @return the toggles of the groups and events with a picked type. The existing toggles keep their identifier, so
     * they are updated instead of being recreated.
     */
    fun getEventToggles(): List<EventToggle> {
        val currentPicks = picks.value

        return scenarioTargets.mapNotNull { key ->
            val type = currentPicks[key] ?: return@mapNotNull null
            val existingToggle = args.eventToggles.find { toggle -> toggle.targetKey() == key }

            existingToggle?.copy(toggleType = type)
                ?: editionRepository.editedItemsBuilder.createNewEventToggle(
                    toggleTarget = key.target,
                    toggleTargetId = key.id,
                    toggleType = type,
                )
        }
    }

    private fun setToggleType(key: TargetKey, type: ToggleEvent.ToggleType?) {
        if (key !in scenarioTargets) return

        picks.update { currentPicks ->
            if (type == null) currentPicks - key
            else currentPicks + (key to type)
        }
    }

    private fun toUiState(
        picks: Map<TargetKey, ToggleEvent.ToggleType>,
        userExpandedGroups: Map<Identifier, Boolean>,
    ): EventTogglesUiState {
        val isExpandedByDefault = args.scenarioGroups.size == 1

        return EventTogglesUiState(
            groups = args.scenarioGroups.map { group ->
                val groupEvents = scenarioEventsByGroup[group.id].orEmpty()
                val isExpanded = userExpandedGroups[group.id] ?: isExpandedByDefault
                val eventPicks = groupEvents.map { event -> picks[TargetKey(ToggleTarget.EVENT, event.id)] }

                GroupToggleUiItem(
                    groupId = group.id,
                    name = group.name,
                    isExpanded = isExpanded,
                    hiddenChangesCount = if (isExpanded) 0 else eventPicks.count { it != null },
                    toggleType = picks[TargetKey(ToggleTarget.EVENT_GROUP, group.id)],
                    events = groupEvents.mapIndexed { index, event -> event.toUiItem(eventPicks[index]) },
                )
            },
        )
    }

    private data class TargetKey(val target: ToggleTarget, val id: Identifier)

    private fun EventToggle.targetKey(): TargetKey? =
        toggleTargetId?.let { targetId -> TargetKey(toggleTarget, targetId) }
}

internal fun Event.toUiItem(toggleType: ToggleEvent.ToggleType?): EventToggleUiItem =
    EventToggleUiItem(
        eventId = id,
        name = name,
        actionsCount = actions.size.toString(),
        conditionsCount = conditions.size.toString(),
        conditionIcon = R.drawable.ic_condition,
        toggleType = toggleType,
    )
