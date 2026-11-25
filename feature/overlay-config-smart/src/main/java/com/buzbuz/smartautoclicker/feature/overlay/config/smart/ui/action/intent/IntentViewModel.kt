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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent

import android.content.ComponentName
import android.content.Context
import android.content.Intent as AndroidIntent
import android.content.SharedPreferences

import androidx.core.content.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.intents.application.AndroidApplicationInfo
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyApp
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyConnector
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyRepository
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.Intent
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentExtra
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentTarget
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.intent.ThirdPartyAppState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.EditActionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.updateEditedAction
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.intent.GetActivityApplicationInfoUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.intent.GetThirdPartyAppsStateUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.intent.GetUsedThirdPartyMessagesUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.getIntentTargetItems
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.toSendingUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.getEventConfigPreferences
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.putIntentTargetConfig

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import javax.inject.Inject

/** ViewModel for the [IntentScreen]. The action edition must be started before creating it. */
@OptIn(ExperimentalCoroutinesApi::class)
@OverlayViewModel
class IntentViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val editionRepository: EditionRepository,
    private val editAction: EditActionUseCase,
    private val thirdPartyRepository: ThirdPartyRepository,
    private val getThirdPartyAppsState: GetThirdPartyAppsStateUseCase,
    getActivityApplicationInfo: GetActivityApplicationInfoUseCase,
    getUsedThirdPartyMessages: GetUsedThirdPartyMessagesUseCase,
) : ViewModel() {

    /** Event configuration shared preferences, keeping the last saved target for the next intents. */
    private val sharedPreferences: SharedPreferences = context.getEventConfigPreferences()

    /** The target when the edition started, always listed even if its app isn't installed. */
    private val initialTarget: IntentTarget? = (editAction.getEditedAction() as? Intent)?.target
    private val drafts: IntentDrafts = IntentDrafts()
    private var refreshJob: Job? = null

    private val editedActionHasChanged: StateFlow<Boolean> = editAction.editedActionState
        .map { it.hasChanged }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** The application started by the intent. */
    private val application: Flow<AndroidApplicationInfo?> = editAction.editedActionState
        .map { state -> (state.value as? Intent)?.takeIf { it.target == IntentTarget.START_APP }?.componentName }
        .distinctUntilChanged()
        .mapLatest { componentName -> componentName?.let { getActivityApplicationInfo(it) } }

    /** The messages already sent to the third party apps, the dialog doesn't wait for them. */
    private val sentMessages: StateFlow<Map<ThirdPartyApp, List<String>>> =
        getUsedThirdPartyMessages.getSentMessages()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** Tells if the user is currently editing an action. If that's not the case, dialog should be closed. */
    val isEditingAction: Flow<Boolean> = editAction.isEditingAction

    /** Null while loading. */
    val uiState: StateFlow<IntentUiState?> =
        combine(
            editAction.editedActionState,
            application,
            getThirdPartyAppsState(),
            sentMessages,
        ) { state, application, appsState, sentMessages -> state.toUiState(application, appsState, sentMessages) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** The user can install or set up a third party app while the dialog is opened. */
    fun refreshThirdPartyApps() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch { getThirdPartyAppsState.refresh(withMessages = true) }
    }

    fun hasUnsavedModifications(): Boolean =
        editedActionHasChanged.value

    fun setName(name: String) {
        editAction.setName(name)
    }

    /** Set the target of the intent. The values of the previous one are kept until the end of the edition. */
    fun setTarget(target: IntentTarget) {
        val intent = editAction.getEditedAction() as? Intent ?: return
        if (intent.target == target) return
        editionRepository.updateEditedIntentAndExtras(drafts.switchTarget(intent, target))
    }

    fun setAppMessage(message: String) {
        editAction.updateEditedAction<Intent> { oldValue -> oldValue.copy(appMessage = message) }
    }

    /**
     * Set the activity of the application to start selected by the user.
     * This will change the component name, but also all other parameters required for a default start activity.
     */
    fun setActivitySelected(componentName: ComponentName) {
        editAction.updateEditedAction<Intent> { oldValue ->
            oldValue.copy(
                isBroadcast = false,
                intentAction = AndroidIntent.ACTION_MAIN,
                flags = AndroidIntent.FLAG_ACTIVITY_NEW_TASK or AndroidIntent.FLAG_ACTIVITY_CLEAR_TOP,
                componentName = componentName,
            )
        }
    }

    fun setSendingType(item: IntentSendingTypeDropdownItem) {
        editAction.updateEditedAction<Intent> { oldValue -> oldValue.copy(isBroadcast = item.isBroadcast) }
    }

    fun setIntentAction(action: String) {
        editAction.updateEditedAction<Intent> { oldValue -> oldValue.copy(intentAction = action) }
    }

    /** @param flags the new flags, as typed by the user. Anything that isn't a number removes the flags. */
    fun setIntentFlags(flags: String) {
        setIntentFlags(flags.toIntOrNull())
    }

    fun setIntentFlags(flags: Int?) {
        editAction.updateEditedAction<Intent> { oldValue -> oldValue.copy(flags = flags) }
    }

    /** @param componentName the flattened component name. An invalid one removes the component name. */
    fun setComponentName(componentName: String) {
        setComponentName(ComponentName.unflattenFromString(componentName))
    }

    fun setComponentName(componentName: ComponentName?) {
        editAction.updateEditedAction<Intent> { oldValue -> oldValue.copy(componentName = componentName?.clone()) }
    }

    fun getIntentAction(): String? =
        (editAction.getEditedAction() as? Intent)?.intentAction

    fun getIntentFlags(): Int =
        (editAction.getEditedAction() as? Intent)?.flags ?: 0

    fun isIntentBroadcast(): Boolean =
        (editAction.getEditedAction() as? Intent)?.isBroadcast ?: false

    /** @return a new extra for the edited intent, that must be edited to be added to it. */
    fun createNewExtra(): IntentExtra<Any> =
        editionRepository.editedItemsBuilder.createNewIntentExtra()

    /** Start the edition of an extra of the edited intent. Its config dialog must end it. */
    fun startExtraEdition(extra: IntentExtra<out Any>) {
        editionRepository.startIntentExtraEdition(extra)
    }

    /**
     * Add the edited action to the event, or update it if it is already in it. Ends the action edition.
     * Only the values of its target are saved, and this target is kept as default for the next ones.
     */
    fun saveAction() {
        (editAction.getEditedAction() as? Intent)?.let { intent ->
            sharedPreferences.edit { putIntentTargetConfig(intent.target) }
        }
        editAction.updateEditedAction<Intent> { oldValue -> oldValue.withSelectedTargetOnly() }
        editAction.saveEditedAction()
    }

    /** Remove the edited action from the event. Ends the action edition. */
    fun deleteAction() {
        editAction.deleteEditedAction()
    }

    /** Drop all changes made to the edited action. Ends the action edition. */
    fun discardAction() {
        editAction.discardEditedAction()
    }

    private fun EditedElementState<Action>.toUiState(
        application: AndroidApplicationInfo?,
        appsState: Map<ThirdPartyApp, ThirdPartyAppState>,
        sentMessages: Map<ThirdPartyApp, List<String>>,
    ): IntentUiState? {
        val intent = value as? Intent ?: return null

        return IntentUiState(
            canBeSaved = canBeSaved,
            name = intent.name ?: "",
            nameError = intent.name.isNullOrEmpty(),
            target = intent.target,
            targets = getIntentTargetItems(
                appsState = appsState,
                keptTargets = setOfNotNull(initialTarget, intent.target),
            ),
            content = intent.toContentUiState(application, appsState, sentMessages),
        )
    }

    private fun Intent.toContentUiState(
        application: AndroidApplicationInfo?,
        appsState: Map<ThirdPartyApp, ThirdPartyAppState>,
        sentMessages: Map<ThirdPartyApp, List<String>>,
    ): IntentContentUiState {
        target.app?.let { app ->
            return toAppUiState(thirdPartyRepository.getConnector(app), appsState[app], sentMessages[app].orEmpty())
        }

        return if (target == IntentTarget.START_APP) IntentContentUiState.StartApp(
            application = application,
            applicationError = componentName == null,
        ) else IntentContentUiState.Raw(
            sendingType = IntentSendingTypeDropdownItem(isBroadcast),
            intentAction = intentAction ?: "",
            intentActionError = intentAction.isNullOrEmpty(),
            flags = flags?.toString() ?: "",
            componentName = componentName?.flattenToString() ?: "",
            componentNameError = !isBroadcast && componentName == null,
            extras = extras.toItems(),
        )
    }

    private fun Intent.toAppUiState(
        connector: ThirdPartyConnector,
        state: ThirdPartyAppState?,
        usedMessages: List<String>,
    ) =
        IntentContentUiState.App(
            app = connector.toSendingUiState(appMessage, state, usedMessages),
            extras = extras.toItems(connector.getExtraNames(extras.orEmpty().mapNotNull { it.key }).orEmpty()),
        )

    private fun List<IntentExtra<out Any>>?.toItems(
        namesInApp: Map<String, String> = emptyMap(),
    ): List<IntentExtraItem> =
        orEmpty().map { extra ->
            IntentExtraItem(
                extra = extra,
                key = extra.key ?: "",
                value = extra.value?.toString() ?: "",
                nameInApp = namesInApp[extra.key],
            )
        }
}
