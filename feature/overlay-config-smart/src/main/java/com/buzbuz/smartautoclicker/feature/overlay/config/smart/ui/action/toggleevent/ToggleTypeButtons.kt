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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.toggleevent

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.SegmentedButtonItem
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

/** The toggle types, in the order of their segmented buttons. */
private val toggleTypes: List<ToggleEvent.ToggleType> = listOf(
    ToggleEvent.ToggleType.ENABLE,
    ToggleEvent.ToggleType.TOGGLE,
    ToggleEvent.ToggleType.DISABLE,
)

/** One segmented button per toggle type, ordered as [toggleTypes]. */
internal val toggleTypeButtonItems: List<SegmentedButtonItem> = listOf(
    SegmentedButtonItem(icon = R.drawable.ds_ic_confirm),
    SegmentedButtonItem(icon = R.drawable.ic_invert),
    SegmentedButtonItem(icon = R.drawable.ds_ic_cancel),
)

/** @return the index of the segmented button of this type, null if there is none. */
internal fun ToggleEvent.ToggleType?.toButtonIndex(): Int? =
    this?.let(toggleTypes::indexOf)

/** @return the toggle type of the segmented button at this index, null if no button is selected. */
internal fun Int?.toToggleType(): ToggleEvent.ToggleType? =
    this?.let(toggleTypes::getOrNull)
