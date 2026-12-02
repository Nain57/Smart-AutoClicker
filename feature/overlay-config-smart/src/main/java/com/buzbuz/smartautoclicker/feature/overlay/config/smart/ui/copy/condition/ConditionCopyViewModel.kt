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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.condition

import android.graphics.Bitmap

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.copy.CopyListEntry
import com.buzbuz.smartautoclicker.core.base.copy.CopySection
import com.buzbuz.smartautoclicker.core.base.copy.GetCopyListEntriesUseCase
import com.buzbuz.smartautoclicker.core.base.copy.allItems
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ConditionLink
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetImageConditionBitmapUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.GetScreenConditionsForCopyUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.GetTriggerConditionsForCopyUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.ConditionsForCopy
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.unreachable.IsConditionRelatedToUnreachableItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetScreenConditionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetTriggerConditionUiItemUseCase

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

import javax.inject.Inject

/** ViewModel for the [ConditionCopyScreen]. The event edition must be started before creating it. */
@OverlayViewModel
class ConditionCopyViewModel @Inject constructor(
    getScreenConditionsForCopyUseCase: GetScreenConditionsForCopyUseCase,
    getTriggerConditionsForCopyUseCase: GetTriggerConditionsForCopyUseCase,
    private val getCopyListEntries: GetCopyListEntriesUseCase,
    private val getScreenConditionUiItem: GetScreenConditionUiItemUseCase,
    private val getTriggerConditionUiItem: GetTriggerConditionUiItemUseCase,
    private val getImageConditionBitmap: GetImageConditionBitmapUseCase,
    private val isConditionRelatedToUnreachableItemUseCase: IsConditionRelatedToUnreachableItemUseCase,
    private val editionRepository: EditionRepository,
) : ViewModel() {

    private val searchQuery: MutableStateFlow<String> = MutableStateFlow("")
    private val checkedForCopy: MutableStateFlow<Set<Identifier>> = MutableStateFlow(emptySet())

    /** The conditions available for copy, in their displayed order. */
    private val sortedConditionsToCopy: StateFlow<List<CopySection<Condition>>?> =
        combine(getScreenConditionsForCopyUseCase(), getTriggerConditionsForCopyUseCase()) { screen, trigger ->
            ConditionsForCopy<Condition>(
                thisEvent = screen.thisEvent + trigger.thisEvent,
                thisScenario = screen.thisScenario + trigger.thisScenario,
                otherScenario = screen.otherScenario + trigger.otherScenario,
            ).toSortedSections()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val uiState: StateFlow<ConditionCopyUiState?> =
        combine(sortedConditionsToCopy, checkedForCopy, searchQuery) { sections, checked, query ->
            sections ?: return@combine null
            ConditionCopyUiState(
                items = getCopyListEntries(sections, query, Condition::name).map { entry ->
                    when (entry) {
                        is CopyListEntry.Header -> ConditionCopyItem.HeaderItem(entry.title)
                        is CopyListEntry.Item -> entry.value.toCopyItem(checked)
                    }
                },
                canBeCopied = sections.allItems().any { condition -> condition.id in checked },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)


    fun updateSearchQuery(query: String) {
        searchQuery.update { query }
    }

    fun toggleCheckedForCopy(conditionId: Identifier) {
        checkedForCopy.update { old ->
            if (conditionId in old) old - conditionId
            else old + conditionId
        }
    }

    suspend fun getConditionBitmap(condition: ScreenCondition.Image): Bitmap? =
        getImageConditionBitmap(condition)

    /** @return a copy of each checked condition, including the ones hidden by the search, in their displayed order. */
    fun getConditionsCopy(): List<Condition> {
        val checked = checkedForCopy.value
        return sortedConditionsToCopy.value?.allItems()
            ?.filter { condition -> condition.id in checked }
            ?.map { condition -> condition.createCopy() }
            ?: emptyList()
    }

    fun conditionsCopyShouldWarnUser(copyConditions: List<Condition>): Boolean =
        copyConditions.any { condition -> isConditionRelatedToUnreachableItemUseCase(condition) }

    /**
     * Add the copies to the edited event, in their order.
     *
     * @param insertionIndex the index of the first copy in the event conditions, null to add them at the end.
     */
    fun saveCopyConditions(conditionCopies: List<Condition>, insertionIndex: Int? = null) {
        conditionCopies.forEachIndexed { index, condition ->
            if (insertionIndex == null) editionRepository.startConditionEdition(condition)
            else editionRepository.startConditionEdition(condition, insertionIndex + index)
            editionRepository.upsertEditedCondition()
        }
    }

    /** The links of the original condition are meaningless at the position of its copy. */
    private fun Condition.createCopy(): Condition =
        when (this) {
            is ScreenCondition -> editionRepository.editedItemsBuilder.createNewScreenConditionFrom(this)
            is TriggerCondition -> editionRepository.editedItemsBuilder.createNewTriggerConditionFrom(this)
        }.copyWithLink(ConditionLink())

    private fun ConditionsForCopy<out Condition>.toSortedSections(): List<CopySection<Condition>> =
        listOf(
            CopySection(R.string.list_header_copy_conditions_this, thisEvent.sortedBy { it.name }),
            CopySection(R.string.list_header_copy_conditions_this_scenario, thisScenario.sortedBy { it.name }),
            CopySection(R.string.list_header_copy_conditions_all, otherScenario.sortedBy { it.name }),
        )

    private fun Condition.toCopyItem(checked: Set<Identifier>): ConditionCopyItem.ConditionItem =
        when (this) {
            is ScreenCondition -> ConditionCopyItem.ConditionItem.Screen(
                uiCondition = getScreenConditionUiItem(this),
                checked = id in checked,
            )
            is TriggerCondition -> ConditionCopyItem.ConditionItem.Trigger(
                uiCondition = getTriggerConditionUiItem(this),
                checked = id in checked,
            )
        }
}
