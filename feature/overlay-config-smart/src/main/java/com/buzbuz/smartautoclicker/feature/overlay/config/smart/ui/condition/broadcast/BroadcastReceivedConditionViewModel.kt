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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.broadcast

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.intents.broadcasts.SystemBroadcast
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyApp
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyRepository
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.condition.BroadcastSource
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.intent.ThirdPartyAppState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.EditTriggerConditionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.updateEditedCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.intent.GetThirdPartyAppsStateUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.intent.GetUsedThirdPartyMessagesUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.getBroadcastSourceItems
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.toReceptionUiState

import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import javax.inject.Inject

/** ViewModel for the [BroadcastReceivedConditionScreen]. The condition edition must be started before creating it. */
@OverlayViewModel
class BroadcastReceivedConditionViewModel @Inject constructor(
    private val editTriggerCondition: EditTriggerConditionUseCase,
    private val thirdPartyRepository: ThirdPartyRepository,
    private val getThirdPartyAppsState: GetThirdPartyAppsStateUseCase,
    getUsedThirdPartyMessages: GetUsedThirdPartyMessagesUseCase,
) : ViewModel() {

    /** The source when the edition started, always listed even if its app isn't installed. */
    private val initialSource: BroadcastSource? = getEditedCondition()?.source
    private val drafts: BroadcastReceivedDrafts = BroadcastReceivedDrafts()
    private var refreshJob: Job? = null

    private val editedConditionHasChanged: StateFlow<Boolean> = editTriggerCondition.editedConditionState
        .map { it.hasChanged }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** The messages already received from the third party apps, the dialog doesn't wait for them. */
    private val receivedMessages: StateFlow<Map<ThirdPartyApp, List<String>>> =
        getUsedThirdPartyMessages.getReceivedMessages()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** Tells if the user is currently editing a condition. If that's not the case, dialog should be closed. */
    val isEditingCondition: Flow<Boolean> = editTriggerCondition.isEditingCondition

    /** Null while loading. */
    val uiState: StateFlow<BroadcastReceivedConditionUiState?> =
        combine(
            editTriggerCondition.editedConditionState,
            getThirdPartyAppsState(),
            receivedMessages,
        ) { state, appsState, receivedMessages ->
            state.toUiState(appsState, receivedMessages)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** The user can install a third party app while the dialog is opened. */
    fun refreshThirdPartyApps() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch { getThirdPartyAppsState.refresh(withMessages = false) }
    }

    fun hasUnsavedModifications(): Boolean =
        editedConditionHasChanged.value

    fun setName(name: String) {
        editTriggerCondition.setName(name)
    }

    /** Set the source of the condition. The values of the previous one are kept until the end of the edition. */
    fun setSource(source: BroadcastSource) {
        updateEditedCondition { oldValue -> drafts.switchSource(oldValue, source) }
    }

    fun getIntentAction(): String? =
        getEditedCondition()?.intentAction

    /** Set the action of the system event, or of the custom broadcast. */
    fun setIntentAction(action: String) {
        updateEditedCondition { oldValue -> oldValue.copy(intentAction = action) }
    }

    fun setAppMessage(message: String) {
        updateEditedCondition { oldValue -> oldValue.copy(appMessage = message) }
    }

    fun setClearWhenVerified(clearWhenVerified: Boolean) {
        updateEditedCondition { oldValue -> oldValue.copy(clearWhenVerified = clearWhenVerified) }
    }

    /**
     * Add the edited condition to the event, or update it if it is already in it. Ends the condition edition.
     * Only the values of its source are saved.
     */
    fun saveCondition() {
        updateEditedCondition { oldValue -> oldValue.withSelectedSourceOnly() }
        editTriggerCondition.saveEditedCondition()
    }

    /** Remove the edited condition from the event. Ends the condition edition. */
    fun deleteCondition() {
        editTriggerCondition.deleteEditedCondition()
    }

    /** Drop all changes made to the edited condition. Ends the condition edition. */
    fun discardCondition() {
        editTriggerCondition.discardEditedCondition()
    }

    private fun getEditedCondition(): TriggerCondition.OnBroadcastReceived? =
        editTriggerCondition.getEditedCondition() as? TriggerCondition.OnBroadcastReceived

    private fun updateEditedCondition(
        closure: (oldValue: TriggerCondition.OnBroadcastReceived) -> TriggerCondition.OnBroadcastReceived,
    ) {
        editTriggerCondition.updateEditedCondition(closure)
    }

    private fun EditedElementState<TriggerCondition>.toUiState(
        appsState: Map<ThirdPartyApp, ThirdPartyAppState>,
        receivedMessages: Map<ThirdPartyApp, List<String>>,
    ): BroadcastReceivedConditionUiState? {
        val condition = value as? TriggerCondition.OnBroadcastReceived ?: return null

        return BroadcastReceivedConditionUiState(
            canBeSaved = canBeSaved,
            name = condition.name,
            nameError = condition.name.isEmpty(),
            source = condition.source,
            sources = getBroadcastSourceItems(
                appsState = appsState,
                keptSources = setOfNotNull(initialSource, condition.source),
            ),
            content = condition.toContentUiState(appsState, receivedMessages),
            clearWhenVerified = condition.clearWhenVerified,
        )
    }

    private fun TriggerCondition.OnBroadcastReceived.toContentUiState(
        appsState: Map<ThirdPartyApp, ThirdPartyAppState>,
        receivedMessages: Map<ThirdPartyApp, List<String>>,
    ): BroadcastContentUiState {
        source.app?.let { app ->
            val connector = thirdPartyRepository.getConnector(app)
            return BroadcastContentUiState.App(
                connector.toReceptionUiState(appMessage, appsState[app], receivedMessages[app].orEmpty())
            )
        }

        return if (source == BroadcastSource.SYSTEM) BroadcastContentUiState.System(
            event = SystemBroadcast.fromAction(intentAction),
        ) else BroadcastContentUiState.Raw(
            intentAction = intentAction,
            intentActionError = intentAction.isEmpty(),
        )
    }
}
