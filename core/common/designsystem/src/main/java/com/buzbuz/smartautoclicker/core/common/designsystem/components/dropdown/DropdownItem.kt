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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable


/**
 * Item of a [DropdownField].
 *
 * @param helperText text displayed below the field while this item is selected.
 * @param icon displayed before the title, in the menu and in the field while this item is selected.
 */
@Immutable
open class DropdownItem(
    @param:StringRes val title: Int,
    @param:StringRes val helperText: Int? = null,
    @param:DrawableRes val icon: Int? = null,
)
