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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition

import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState

import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged

import javax.inject.Inject
import kotlin.reflect.KClass
import kotlin.reflect.safeCast
import kotlin.time.Duration.Companion.milliseconds

/** The edition of the screen condition being edited, shared by the configuration dialogs of each condition type. */
@OptIn(FlowPreview::class)
class EditScreenConditionUseCase @Inject constructor(
    private val editionRepository: EditionRepository,
) {

    val editedConditionState: Flow<EditedElementState<ScreenCondition>> =
        editionRepository.editionState.editedScreenConditionState

    /** Tells if the user is currently editing a condition. If that's not the case, the dialog should be closed. */
    val isEditingCondition: Flow<Boolean> = editionRepository.isEditingCondition
        .distinctUntilChanged()
        .debounce(1000.milliseconds)

    /** @return the condition currently edited, null if there is none. */
    fun getEditedCondition(): ScreenCondition? =
        editionRepository.editionState.getEditedCondition()

    /** @return true if deleting the edited condition will also delete some actions referencing it. */
    fun isReferencedByAction(): Boolean =
        editionRepository.editionState.isEditedConditionReferencedByAction()

    /** Replace the edited condition with the result of [closure]. Ignored if the edited condition isn't a [type]. */
    fun <T : ScreenCondition> updateEditedCondition(type: KClass<T>, closure: (oldValue: T) -> T) {
        val condition = type.safeCast(editionRepository.editionState.getEditedCondition<ScreenCondition>()) ?: return
        editionRepository.updateEditedCondition(closure(condition))
    }

    fun setName(name: String) {
        updateEditedCondition(ScreenCondition::class) { condition ->
            when (condition) {
                is ScreenCondition.Color -> condition.copy(name = name)
                is ScreenCondition.Image -> condition.copy(name = name)
                is ScreenCondition.Number -> condition.copy(name = name)
                is ScreenCondition.Text -> condition.copy(name = name)
            }
        }
    }

    /** Ignored by number conditions, they are always expected to be detected. */
    fun toggleShouldBeDetected() {
        updateEditedCondition(ScreenCondition::class) { condition ->
            condition.copyCondition(shouldBeDetected = !condition.shouldBeDetected)
        }
    }

    fun setThreshold(threshold: Int) {
        updateEditedCondition(ScreenCondition::class) { condition -> condition.copyCondition(threshold = threshold) }
    }

    /** Add the edited condition to the edited event, or update it if it is already in it. Ends the edition. */
    fun saveEditedCondition() {
        editionRepository.upsertEditedCondition()
    }

    /** Remove the edited condition from the edited event. Ends the edition. */
    fun deleteEditedCondition() {
        editionRepository.deleteEditedCondition()
    }

    /** Drop all changes made to the edited condition. Ends the edition. */
    fun discardEditedCondition() {
        editionRepository.stopConditionEdition()
    }
}

/** Replace the edited condition with the result of [closure]. Ignored if the edited condition isn't a [T]. */
inline fun <reified T : ScreenCondition> EditScreenConditionUseCase.updateEditedCondition(
    noinline closure: (oldValue: T) -> T,
): Unit = updateEditedCondition(T::class, closure)
