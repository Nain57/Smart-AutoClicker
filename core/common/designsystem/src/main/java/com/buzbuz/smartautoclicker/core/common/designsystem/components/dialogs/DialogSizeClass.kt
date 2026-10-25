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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.window.core.layout.WindowSizeClass
import androidx.window.core.layout.computeWindowSizeClass

/**
 * Size class of the dialog displaying the current content. The dialogs are displayed in an overlay window that can
 * be much wider than the dialog itself, so the window size class can't be used to choose the content layout.
 *
 * Defaults to compact when no dialog provides it (previews), the layout that always fits.
 */
val LocalDialogSizeClass = staticCompositionLocalOf { WindowSizeClass(minWidthDp = 0, minHeightDp = 0) }

/** True when the dialog is wide enough to display its content on two panes (landscape phones and tablets). */
val WindowSizeClass.isTwoPanes: Boolean
    get() = isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)

/** Measures the dialog container and provides its size class to [content] through [LocalDialogSizeClass]. */
@Composable
fun ProvideDialogSizeClass(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    BoxWithConstraints(modifier = modifier) {
        val sizeClass = remember(maxWidth, maxHeight) {
            WindowSizeClass.BREAKPOINTS_V1.computeWindowSizeClass(maxWidth.value, maxHeight.value)
        }

        CompositionLocalProvider(LocalDialogSizeClass provides sizeClass) {
            content()
        }
    }
}
