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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.counter.config

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.compose.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.feature.smart.config.R
import com.buzbuz.smartautoclicker.feature.smart.config.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.counter.GetCounterReadReferencesUseCase
import com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.counter.GetCounterWriteReferencesUseCase
import com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.counter.ReplaceCounterUseCase
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.formatters.toNaturalDisplayString

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

/** ViewModel for the [CountersConfigDialog]. */
@OverlayViewModel
class CountersConfigViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    getCounterReadReferencesUseCase: GetCounterReadReferencesUseCase,
    getCounterWriteReferencesUseCase: GetCounterWriteReferencesUseCase,
    private val replaceCounterUseCase: ReplaceCounterUseCase,
    private val editionRepository: EditionRepository,
) : ViewModel() {

    /** Eagerly collected: the user actions are resolved against its current value. Null while loading. */
    private val counters: StateFlow<List<ReferencedCounter>?> = combine(
        editionRepository.editionState.allEditedCountersFlow,
        getCounterReadReferencesUseCase(),
        getCounterWriteReferencesUseCase(),
    ) { counters, readRefs, writeRefs ->
        counters
            .map { counter ->
                ReferencedCounter(
                    counter = counter,
                    readCount = readRefs[counter.counterName]?.size ?: 0,
                    writeCount = writeRefs[counter.counterName]?.size ?: 0,
                )
            }
            .sortedBy { it.counter.counterName }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val expandedCounterNames = MutableStateFlow<Set<String>>(emptySet())
    private val replacedCounterName = MutableStateFlow<String?>(null)

    /** Null while loading. */
    val uiState: StateFlow<CountersConfigUiState?> = combine(
        counters.filterNotNull(),
        expandedCounterNames,
        replacedCounterName,
    ) { counters, expanded, replaced ->
        CountersConfigUiState(
            counters = counters.map { counter ->
                counter.toUiItem(
                    context = context,
                    counterCount = counters.size,
                    isExpanded = counter.counter.counterName in expanded,
                    isSelectedForReplacement = counter.counter.counterName == replaced,
                )
            },
            isReplacing = replaced != null,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun isReplacing(): Boolean =
        replacedCounterName.value != null

    /** Expands a collapsed counter, or selects it as the replacement while replacing. */
    fun onCounterClicked(name: String) {
        if (isReplacing()) replaceAndDelete(replacementName = name)
        else expandedCounterNames.update { it + name }
    }

    /** Expands or collapses a counter, or selects it as the replacement while replacing. */
    fun onExpandCollapseClicked(name: String) {
        if (isReplacing()) replaceAndDelete(replacementName = name)
        else expandedCounterNames.update { if (name in it) it - name else it + name }
    }

    fun setStartingValue(name: String, value: String) {
        if (isReplacing()) return
        val startingValue = value.toDoubleOrNull() ?: return
        val counter = findCounter(name)?.counter ?: return
        if (counter.defaultValue == startingValue) return

        editionRepository.updateCounter(counter.copy(defaultValue = startingValue))
    }

    /** A referenced counter can't be deleted directly: the user must select another counter to replace it with. */
    fun selectForReplacement(name: String) {
        if (isReplacing()) return
        val counter = findCounter(name) ?: return
        if (!counter.isReferenced || counters.value.orEmpty().size < 2) return

        expandedCounterNames.value = setOf(name)
        replacedCounterName.value = name
    }

    fun cancelReplacement() {
        replacedCounterName.value = null
    }

    /** Only for unreferenced counters, see [selectForReplacement] for the others. */
    fun deleteCounter(name: String) {
        if (isReplacing()) return
        val counter = findCounter(name) ?: return
        if (counter.isReferenced) return

        editionRepository.deleteCounter(counter.counter)
        expandedCounterNames.update { it - name }
    }

    private fun replaceAndDelete(replacementName: String) {
        val replaced = replacedCounterName.value?.let(::findCounter) ?: return
        if (replacementName == replaced.counter.counterName) return
        val replacement = findCounter(replacementName) ?: return

        replaceCounterUseCase(from = replaced.counter, to = replacement.counter)
        editionRepository.deleteCounter(replaced.counter)
        expandedCounterNames.update { it - replaced.counter.counterName }
        replacedCounterName.value = null
    }

    private fun findCounter(name: String): ReferencedCounter? =
        counters.value?.find { it.counter.counterName == name }
}

private data class ReferencedCounter(
    val counter: Counter,
    val readCount: Int,
    val writeCount: Int,
) {
    val referencesCount: Int = readCount + writeCount
    val isReferenced: Boolean = referencesCount > 0
}

private fun ReferencedCounter.toUiItem(
    context: Context,
    counterCount: Int,
    isExpanded: Boolean,
    isSelectedForReplacement: Boolean,
): CounterUiItem =
    CounterUiItem(
        name = counter.counterName,
        description = context.getDescription(referencesCount, isExpanded, counter.defaultValue),
        isExpanded = isExpanded,
        startingValue = counter.defaultValue.toNaturalDisplayString(),
        writtenByText = context.getWrittenByText(writeCount),
        writtenByEnabled = writeCount > 0,
        readByText = context.getReadByText(readCount),
        readByEnabled = readCount > 0,
        deleteText = context.getDeleteText(referencesCount),
        deleteEnabled = !isReferenced || counterCount > 1,
        isReferenced = isReferenced,
        isSelectedForReplacement = isSelectedForReplacement,
    )

private fun Context.getDescription(referencesCount: Int, isExpanded: Boolean, startingValue: Double): String =
    if (isExpanded) {
        if (referencesCount == 0) getString(R.string.item_counter_desc_expanded_no_reference)
        else getString(R.string.item_counter_desc_expanded_referenced, referencesCount)
    } else {
        val startingValueText = startingValue.toNaturalDisplayString(maxFractionDigits = 2)

        if (referencesCount == 0) getString(R.string.item_counter_desc_collapsed_no_reference, startingValueText)
        else getString(R.string.item_counter_desc_collapsed_referenced, referencesCount, startingValueText)
    }

private fun Context.getWrittenByText(actionsCount: Int): String =
    if (actionsCount == 0) getString(R.string.button_text_counter_actions_no_reference)
    else getString(R.string.button_text_counter_actions_references, actionsCount)

private fun Context.getReadByText(conditionsCount: Int): String =
    if (conditionsCount == 0) getString(R.string.button_text_counter_conditions_no_reference)
    else getString(R.string.button_text_counter_conditions_references, conditionsCount)

private fun Context.getDeleteText(referencesCount: Int): String =
    if (referencesCount == 0) getString(R.string.button_text_counter_delete)
    else getString(R.string.button_text_counter_delete_and_replace)
