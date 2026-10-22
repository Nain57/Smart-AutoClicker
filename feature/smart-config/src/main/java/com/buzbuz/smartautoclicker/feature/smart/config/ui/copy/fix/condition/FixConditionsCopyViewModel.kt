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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.copy.fix.condition

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.overlays.compose.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.copy.model.MissingCopyReference
import com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.copy.references.GetConditionMissingReferencesUseCase
import com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.copy.references.ReplaceMissingCounterReferenceUseCase
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.condition.getIconRes

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

import javax.inject.Inject

/**
 * View model for the [FixConditionsCopyScreen].
 * The conditions are copied into the currently edited event, so its edition state is used as reference.
 */
@OverlayViewModel
class FixConditionsCopyViewModel @Inject constructor(
    destination: OverlayDestination,
    private val getConditionMissingReferencesUseCase: GetConditionMissingReferencesUseCase,
    private val replaceMissingCounterReferenceUseCase: ReplaceMissingCounterReferenceUseCase,
) : ViewModel() {

    private val args = destination as FixConditionsCopyDestination

    private val conditionsToCopy: MutableStateFlow<List<Condition>> = MutableStateFlow(args.conditionsToCopy)

    val uiState: StateFlow<FixConditionsCopyUiState?> = conditionsToCopy
        .map { conditions -> conditions.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)


    fun updateCounter(
        conditionId: Identifier,
        missingRef: MissingCopyReference.CounterReference,
        replacement: String,
    ) {
        val condition = conditionsToCopy.value.find { condition -> condition.id == conditionId } ?: return
        val newCondition = replaceMissingCounterReferenceUseCase(condition, missingRef, replacement) ?: return

        conditionsToCopy.update { old ->
            old.map { condition -> if (condition.id == newCondition.id) newCondition else condition }
        }
    }

    fun getFixedConditionsToCopy(): List<Condition> =
        conditionsToCopy.value

    private fun List<Condition>.toUiState(): FixConditionsCopyUiState {
        val items = map { condition ->
            FixConditionCopyItem(
                id = condition.id,
                icon = condition.getIconRes(),
                name = condition.name,
                missingReferences = getConditionMissingReferencesUseCase(condition).missingReferences,
            )
        }

        return FixConditionsCopyUiState(
            items = items,
            canBeCopied = items.all { item -> item.isValidForCopy },
        )
    }
}
