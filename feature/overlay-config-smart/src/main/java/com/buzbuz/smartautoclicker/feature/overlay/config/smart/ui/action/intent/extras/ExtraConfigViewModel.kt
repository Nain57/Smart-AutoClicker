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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.extras

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentExtra
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState

import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

/** ViewModel for the [ExtraConfigScreen]. The intent extra edition must be started before creating it. */
@OptIn(FlowPreview::class)
@OverlayViewModel
class ExtraConfigViewModel @Inject constructor(
    private val editionRepository: EditionRepository,
) : ViewModel() {

    /** Tells if the user is currently editing an intent extra. If that's not the case, dialog should be closed. */
    val isEditingExtra: Flow<Boolean> = editionRepository.isEditingIntentExtra
        .distinctUntilChanged()
        .debounce(1000.milliseconds)

    /** Null while loading. */
    val uiState: StateFlow<ExtraConfigUiState?> = editionRepository.editionState.editedIntentExtraState
        .map { state -> state.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setKey(key: String) {
        updateEditedExtra { extra -> extra.copy(key = key) }
    }

    /** @param value the value typed by the user. An incomplete number, such as "-", sets 0. */
    fun setValue(value: String) {
        updateEditedExtra { extra -> extra.copyFromString(value) }
    }

    fun setBooleanValue(item: ExtraBooleanDropdownItem) {
        updateEditedExtra { extra -> extra.changeType(value = item.value) }
    }

    /** Change the type of the value, resetting it to the default value of the new type. */
    fun setType(item: ExtraTypeDropdownItem) {
        updateEditedExtra { extra ->
            if (extra.value?.toExtraValueType() == item.type) return@updateEditedExtra extra
            extra.changeType(value = item.type.defaultValue)
        }
    }

    /** Add the edited extra to the edited intent, or update it if it is already in it. Ends the extra edition. */
    fun saveExtra() {
        editionRepository.upsertEditedIntentExtra()
    }

    /** Remove the edited extra from the edited intent. Ends the extra edition. */
    fun deleteExtra() {
        editionRepository.deleteEditedIntentExtra()
    }

    /** Drop all changes made to the edited extra. Ends the extra edition. */
    fun discardExtra() {
        editionRepository.stopIntentExtraEdition()
    }

    private fun updateEditedExtra(closure: (oldValue: IntentExtra<out Any>) -> IntentExtra<out Any>) {
        val extra = editionRepository.editionState.getEditedIntentExtra() ?: return
        editionRepository.updateEditedIntentExtra(closure(extra))
    }

    private fun EditedElementState<IntentExtra<out Any>>.toUiState(): ExtraConfigUiState? {
        val extra = value ?: return null
        val extraValue = extra.value
        val type = extraValue?.toExtraValueType() ?: ExtraValueType.BOOLEAN

        return ExtraConfigUiState(
            canBeSaved = canBeSaved,
            key = extra.key ?: "",
            keyError = extra.key.isNullOrEmpty(),
            type = ExtraTypeDropdownItem(type),
            value =
                if (type == ExtraValueType.BOOLEAN) ExtraValueUiState.BooleanSelection(
                    selected = (extraValue as? Boolean)?.let(::ExtraBooleanDropdownItem),
                )
                else ExtraValueUiState.TextInput(type = type, value = extraValue.toString()),
            valueError = extraValue == null,
        )
    }
}

/** Copy this extra with the value parsed from [strValue], keeping its type. */
private fun IntentExtra<out Any>.copyFromString(strValue: String): IntentExtra<out Any> = when (value) {
    is Byte -> changeType(value = strValue.toByteOrNull() ?: 0.toByte())
    is Boolean -> changeType(value = strValue.toBoolean())
    is Char -> changeType(value = strValue.firstOrNull() ?: ' ')
    is Double -> changeType(value = strValue.toDoubleOrNull() ?: 0.0)
    is Int -> changeType(value = strValue.toIntOrNull() ?: 0)
    is Float -> changeType(value = strValue.toFloatOrNull() ?: 0f)
    is Short -> changeType(value = strValue.toShortOrNull() ?: 0.toShort())
    is String -> changeType(value = strValue)
    else -> this
}
