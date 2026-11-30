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
package com.buzbuz.smartautoclicker.feature.backup.ui.common

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/** The backup screens are single column: on large screens, their content is centered with this maximum width. */
internal val BackupContentMaxWidth = 600.dp

internal val BackupButtonHeight = 48.dp

internal val BackupCardPadding = 20.dp

/** Shape of a row in a list of scenarios: the list has round outer corners, its rows are separated by small gaps. */
internal fun backupListRowShape(isFirst: Boolean, isLast: Boolean): Shape =
    RoundedCornerShape(
        topStart = if (isFirst) OuterCornerRadius else InnerCornerRadius,
        topEnd = if (isFirst) OuterCornerRadius else InnerCornerRadius,
        bottomStart = if (isLast) OuterCornerRadius else InnerCornerRadius,
        bottomEnd = if (isLast) OuterCornerRadius else InnerCornerRadius,
    )

/** Vertical space between the rows of a list of scenarios. */
internal val BackupListRowSpacing = 2.dp

private val OuterCornerRadius = 20.dp
private val InnerCornerRadius = 4.dp
