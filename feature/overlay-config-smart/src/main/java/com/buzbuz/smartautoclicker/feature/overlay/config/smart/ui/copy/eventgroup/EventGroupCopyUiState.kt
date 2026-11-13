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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.eventgroup

import androidx.annotation.StringRes

import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup

/**
 * @param items the event groups available for copy, by sections. Without sections when there is a search.
 * @param canBeCopied true when at least one group is checked for copy.
 */
data class EventGroupCopyUiState(
    val items: List<EventGroupCopyItem>,
    val canBeCopied: Boolean,
)

/** Types of items in the event group copy list. */
sealed class EventGroupCopyItem {

    /**
     * Header item, delimiting sections.
     * @param title the title for the header.
     */
    data class Header(
        @field:StringRes val title: Int,
    ) : EventGroupCopyItem()

    data class GroupItem(
        val group: EventGroup,
        val haveError: Boolean,
        val checked: Boolean,
    ) : EventGroupCopyItem()
}
