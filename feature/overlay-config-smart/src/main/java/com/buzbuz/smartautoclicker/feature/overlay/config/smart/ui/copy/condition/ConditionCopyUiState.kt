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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.condition

import androidx.annotation.StringRes

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.TriggerConditionUiItem

/**
 * @param items the conditions available for copy, by sections. Without sections when there is a search.
 * @param canBeCopied true when at least one condition is checked for copy.
 */
data class ConditionCopyUiState(
    val items: List<ConditionCopyItem>,
    val canBeCopied: Boolean,
)

/** Types of items in the condition copy list. */
sealed class ConditionCopyItem {

    /**
     * Header item, delimiting sections.
     * @param title the title for the header.
     */
    data class HeaderItem(@field:StringRes val title: Int) : ConditionCopyItem()

    /** A condition available for copy, checked or not for the copy. */
    sealed class ConditionItem : ConditionCopyItem() {

        abstract val id: Identifier
        abstract val checked: Boolean

        data class Screen(
            val uiCondition: ScreenConditionUiItem,
            override val checked: Boolean,
        ) : ConditionItem() {
            override val id: Identifier get() = uiCondition.id
        }

        data class Trigger(
            val uiCondition: TriggerConditionUiItem,
            override val checked: Boolean,
        ) : ConditionItem() {
            override val id: Identifier get() = uiCondition.id
        }
    }
}
