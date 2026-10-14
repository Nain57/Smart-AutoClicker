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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.event

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.TimeUnitDropdownItem
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.findAppropriateTimeUnit
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.formatDuration
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.toDurationMs
import com.buzbuz.smartautoclicker.core.common.overlays.compose.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.TutorialRepository
import com.buzbuz.smartautoclicker.core.domain.model.ConditionOperator
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.core.domain.model.event.TriggerEvent
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.settings.domain.SettingsRepository
import com.buzbuz.smartautoclicker.feature.smart.config.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.condition.GetImageConditionBitmapUseCase
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.formatters.toEffectDescription
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.formatters.toNaturalDisplayString
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.action.getIconRes
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.condition.getIconRes
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.condition.toUiScreenCondition

import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

/** ViewModel for the [EventScreen]. The event edition must be started before creating it. */
@OptIn(FlowPreview::class)
@OverlayViewModel
class EventDialogViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val getImageConditionBitmap: GetImageConditionBitmapUseCase,
    private val editionRepository: EditionRepository,
    private val settingsRepository: SettingsRepository,
    private val tutorialRepository: TutorialRepository,
) : ViewModel() {

    /** The unit selected by the user for the cooldown. It can't be deduced from the duration, 60s and 1min are equals. */
    private val cooldownUnit: MutableStateFlow<TimeUnitDropdownItem> = MutableStateFlow(
        (editionRepository.editionState.getEditedEvent() as? ScreenEvent)?.cooldownMs
            .findAppropriateTimeUnit(cooldownTimeUnits)
    )

    /** The last cooldown set by the user, restored when the cooldown is enabled again. */
    private var lastCooldownMs: Long = (editionRepository.editionState.getEditedEvent() as? ScreenEvent)
        ?.cooldownMs?.takeIf { it > 0 }
        ?: DEFAULT_COOLDOWN_MS

    private val editedEventHasChanged: StateFlow<Boolean> = editionRepository.editionState.editedEventState
        .map { it.hasChanged }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Tells if the user is currently editing an event. If that's not the case, dialog should be closed. */
    val isEditingEvent: Flow<Boolean> = editionRepository.isEditingEvent
        .distinctUntilChanged()
        .debounce(1000.milliseconds)

    /** Null while loading. */
    val uiState: StateFlow<EventDialogUiState?> =
        combine(editionRepository.editionState.editedEventState, cooldownUnit) { eventState, unit ->
            when (val event = eventState.value) {
                is ScreenEvent -> event.toUiState(eventState.canBeSaved, unit)
                is TriggerEvent -> event.toUiState(eventState.canBeSaved)
                null -> null
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun hasUnsavedModifications(): Boolean =
        editedEventHasChanged.value

    fun isEventHaveRelatedActions(): Boolean =
        editionRepository.editionState.isEditedEventReferencedByAction()

    fun isLegacyActionUiEnabled(): Boolean =
        settingsRepository.isLegacyActionUiEnabled() && !tutorialRepository.isTutorialStarted()

    fun getTryInfo(): Pair<Scenario, ScreenEvent>? {
        val scenario = editionRepository.editionState.getScenario() ?: return null
        val event = (editionRepository.editionState.getEditedEvent() as? ScreenEvent) ?: return null

        return scenario to event
    }

    suspend fun getConditionBitmap(condition: ScreenCondition.Image): Bitmap? =
        getImageConditionBitmap(condition)

    fun setEventName(newName: String) {
        updateEditedEvent { oldValue -> oldValue.copyBase(name = newName) }
    }

    fun setConditionOperator(@ConditionOperator operator: Int) {
        updateEditedEvent { oldValue -> oldValue.copyBase(conditionOperator = operator) }
    }

    fun toggleEventState() {
        updateEditedEvent { oldValue -> oldValue.copyBase(enabledOnStart = !oldValue.enabledOnStart) }
    }

    fun toggleKeepDetectingState() {
        updateEditedScreenEvent { oldValue -> oldValue.copy(keepDetecting = !oldValue.keepDetecting) }
    }

    fun toggleCooldownState() {
        updateEditedScreenEvent { oldValue ->
            if (oldValue.cooldownMs > 0L) return@updateEditedScreenEvent oldValue.copy(cooldownMs = 0L)

            cooldownUnit.value = lastCooldownMs.findAppropriateTimeUnit(cooldownTimeUnits)
            oldValue.copy(cooldownMs = lastCooldownMs)
        }
    }

    fun setCooldownTimeUnit(unit: TimeUnitDropdownItem) {
        cooldownUnit.value = unit
    }

    /** @param value the new cooldown, in the selected unit. Ignored if it isn't a positive number. */
    fun setCooldownValue(value: String) {
        val newCooldownMs = value.toLongOrNull()
            ?.takeIf { it > 0L }
            ?.toDurationMs(cooldownUnit.value)
            ?: return

        lastCooldownMs = newCooldownMs
        updateEditedScreenEvent { oldValue -> oldValue.copy(cooldownMs = newCooldownMs) }
    }

    /** Add the edited event to the scenario, or update it if it is already in it. Ends the event edition. */
    fun saveEvent() {
        editionRepository.upsertEditedEvent()
    }

    /** Remove the edited event from the scenario. Ends the event edition. */
    fun deleteEvent() {
        editionRepository.deleteEditedEvent()
    }

    /** Drop all changes made to the edited event. Ends the event edition. */
    fun discardEvent() {
        editionRepository.stopEventEdition()
    }

    private fun updateEditedScreenEvent(closure: (oldValue: ScreenEvent) -> ScreenEvent) {
        updateEditedEvent { oldValue ->
            if (oldValue is ScreenEvent) closure(oldValue)
            else oldValue
        }
    }

    private fun updateEditedEvent(closure: (oldValue: Event) -> Event) {
        val oldValue = editionRepository.editionState.getEditedEvent() ?: return
        viewModelScope.launch {
            editionRepository.updateEditedEvent(closure(oldValue))
        }
    }

    private fun ScreenEvent.toUiState(canBeSaved: Boolean, unit: TimeUnitDropdownItem) =
        EventDialogUiState.Screen(
            canBeSaved = canBeSaved,
            name = name,
            nameError = name.isEmpty(),
            enabledOnStart = enabledOnStart,
            conditionOperator = conditionOperator,
            actions = actions.toChildrenUiItems(),
            conditions = conditions.map { condition -> condition.toUiItem() },
            keepDetecting = keepDetecting,
            cooldown = CooldownUiState(
                isEnabled = cooldownMs > 0L,
                value = unit.formatDuration(cooldownMs),
                unit = unit,
            ),
            canTryEvent = isComplete(),
        )

    private fun TriggerEvent.toUiState(canBeSaved: Boolean) =
        EventDialogUiState.Trigger(
            canBeSaved = canBeSaved,
            name = name,
            nameError = name.isEmpty(),
            enabledOnStart = enabledOnStart,
            conditionOperator = conditionOperator,
            actions = actions.toChildrenUiItems(),
            conditions = conditions.toChildrenUiItems(),
        )

    private fun ScreenCondition.toUiItem(): ScreenConditionUiItem {
        val uiCondition = toUiScreenCondition(context, shortThreshold = true, inError = !isComplete())

        return ScreenConditionUiItem(
            id = id,
            name = name,
            shouldBeDetectedIcon = uiCondition.shouldBeVisibleIconRes,
            detectionTypeIcon = if (this is ScreenCondition.Image) uiCondition.detectionTypeIconRes else null,
            thresholdText = uiCondition.thresholdText,
            visualization = toVisualization(),
            isInError = uiCondition.haveError,
        )
    }

    private fun ScreenCondition.toVisualization(): ScreenConditionVisualization =
        when (this) {
            is ScreenCondition.Color -> ScreenConditionVisualization.Color(color)
            is ScreenCondition.Image -> ScreenConditionVisualization.Image(this)
            is ScreenCondition.Text -> ScreenConditionVisualization.Text(text)
            is ScreenCondition.Number -> ScreenConditionVisualization.Text(
                comparisonOperation.toEffectDescription(context, operand = counterValue.toNaturalDisplayString())
            )
        }

    @JvmName("actionsToChildrenUiItems")
    private fun List<Action>.toChildrenUiItems(): List<EventChildUiItem> =
        map { action -> EventChildUiItem(icon = action.getIconRes(), isInError = !action.isComplete()) }

    @JvmName("conditionsToChildrenUiItems")
    private fun List<TriggerCondition>.toChildrenUiItems(): List<EventChildUiItem> =
        map { condition -> EventChildUiItem(icon = condition.getIconRes(), isInError = !condition.isComplete()) }
}

private const val DEFAULT_COOLDOWN_MS = 100L
