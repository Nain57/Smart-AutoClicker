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
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.Intent
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentExtra
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentTarget
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.EditActionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.updateEditedAction
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.intent.GetActivityApplicationInfoUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.getEventConfigPreferences
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.putIntentIsAdvancedConfig

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [IntentScreen]. The action edition must be started before creating it. */
@OptIn(ExperimentalCoroutinesApi::class)
@OverlayViewModel
class IntentViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val editionRepository: EditionRepository,
    private val editAction: EditActionUseCase,
    getActivityApplicationInfo: GetActivityApplicationInfoUseCase,
) : ViewModel() {

    /** Event configuration shared preferences, keeping the last saved configuration mode for the next intents. */
    private val sharedPreferences: SharedPreferences = context.getEventConfigPreferences()

    private val editedActionHasChanged: StateFlow<Boolean> = editAction.editedActionState
        .map { it.hasChanged }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** The application started by the intent in simple mode. */
    private val application: Flow<AndroidApplicationInfo?> = editAction.editedActionState
        .map { state -> (state.value as? Intent)?.takeIf { it.target != IntentTarget.RAW }?.componentName }
        .distinctUntilChanged()
        .mapLatest { componentName -> componentName?.let { getActivityApplicationInfo(it) } }

    /** Tells if the user is currently editing an action. If that's not the case, dialog should be closed. */
    val isEditingAction: Flow<Boolean> = editAction.isEditingAction

    /** Null while loading. */
    val uiState: StateFlow<IntentUiState?> =
        combine(editAction.editedActionState, application) { state, app -> state.toUiState(app) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun hasUnsavedModifications(): Boolean =
        editedActionHasChanged.value

    fun setName(name: String) {
        editAction.setName(name)
    }

    /** Set the configuration mode. Only activities can be started in simple mode. */
    fun setIsAdvancedConfiguration(isAdvanced: Boolean) {
        editAction.updateEditedAction<Intent> { oldValue ->
            val target = if (isAdvanced) IntentTarget.RAW else IntentTarget.START_APP
            if (oldValue.target == target) return@updateEditedAction oldValue
            oldValue.copy(
                target = target,
                isBroadcast = if (isAdvanced) oldValue.isBroadcast else false,
            )
        }
    }

    /**
     * Set the activity selected by the user in simple mode.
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
     * The configuration mode of the intent is kept as default for the next ones.
     */
    fun saveAction() {
        (editAction.getEditedAction() as? Intent)?.let { intent ->
            sharedPreferences.edit { putIntentIsAdvancedConfig(intent.target == IntentTarget.RAW) }
        }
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

    private fun EditedElementState<Action>.toUiState(application: AndroidApplicationInfo?): IntentUiState? {
        val intent = value as? Intent ?: return null

        return IntentUiState(
            canBeSaved = canBeSaved,
            name = intent.name ?: "",
            nameError = intent.name.isNullOrEmpty(),
            isAdvanced = intent.target == IntentTarget.RAW,
            application = application,
            sendingType = IntentSendingTypeDropdownItem(intent.isBroadcast),
            intentAction = intent.intentAction ?: "",
            intentActionError = intent.intentAction.isNullOrEmpty(),
            flags = intent.flags?.toString() ?: "",
            componentName = intent.componentName?.flattenToString() ?: "",
            componentNameError = !intent.isBroadcast && intent.componentName == null,
            extras = intent.extras.orEmpty().map { extra ->
                IntentExtraItem(extra = extra, key = extra.key ?: "", value = extra.value?.toString() ?: "")
            },
        )
    }
}
