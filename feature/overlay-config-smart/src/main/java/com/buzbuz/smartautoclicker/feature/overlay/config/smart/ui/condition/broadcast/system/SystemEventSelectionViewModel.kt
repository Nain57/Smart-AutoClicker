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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.broadcast.system

import android.content.Context

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.intents.broadcasts.SystemBroadcast
import com.buzbuz.smartautoclicker.core.common.intents.broadcasts.SystemBroadcastCategory
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.toShortActionName

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [SystemEventSelectionScreen]. */
@OverlayViewModel
class SystemEventSelectionViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    destination: OverlayDestination,
) : ViewModel() {

    private val selectedEvent: SystemBroadcast? =
        (destination as SystemEventSelectionDestination).currentAction?.let(SystemBroadcast::fromAction)

    private val availableGroups: List<SystemEventGroup> = SystemBroadcast.getAvailable()
        .groupBy { event -> event.category }
        .map { (category, events) -> SystemEventGroup(category, events) }
        .sortedBy { group -> group.category }

    private val searchQuery: MutableStateFlow<String> = MutableStateFlow("")
    private val selectedCategory: MutableStateFlow<SystemBroadcastCategory?> = MutableStateFlow(null)

    val uiState: StateFlow<SystemEventSelectionUiState?> =
        combine(searchQuery, selectedCategory) { query, category -> toUiState(query.trim(), category) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    /** @param category the category to display, null for all of them. */
    fun setCategory(category: SystemBroadcastCategory?) {
        selectedCategory.value = category
    }

    private fun toUiState(query: String, category: SystemBroadcastCategory?) =
        SystemEventSelectionUiState(
            categories = availableGroups.map { group -> group.category },
            selectedCategory = category,
            groups = availableGroups
                .filter { group -> category == null || group.category == category }
                .map { group -> group.copy(events = group.events.filter { event -> event.matches(query) }) }
                .filter { group -> group.events.isNotEmpty() },
            selectedEvent = selectedEvent,
        )

    private fun SystemBroadcast.matches(query: String): Boolean =
        context.getString(nameRes).contains(query, ignoreCase = true) ||
                action.toShortActionName().contains(query, ignoreCase = true)
}
