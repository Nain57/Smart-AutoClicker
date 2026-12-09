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

import android.content.res.Configuration
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme


/**
 * Dialog window of an Activity, with the size and the container of a MaterialAlertDialogBuilder dialog: its width is a
 * fraction of the display and its height is limited, the [content] being responsible for scrolling.
 */
@Composable
fun AlertDialogWindow(
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    // Read from the Activity window: inside the Dialog, the window info is the one of the dialog itself.
    val configuration = LocalConfiguration.current
    val containerSize = LocalWindowInfo.current.containerSize
    val (displayWidth, displayHeight) = with(LocalDensity.current) {
        containerSize.width.toDp() to containerSize.height.toDp()
    }
    val isPortrait = containerSize.width < containerSize.height

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val isTallScreen = displayHeight >= TALL_SCREEN_MIN_HEIGHT
        val horizontalInset = if (isTallScreen) TALL_SCREEN_HORIZONTAL_INSET else SHORT_SCREEN_INSET
        val verticalInset = if (isTallScreen) TALL_SCREEN_VERTICAL_INSET else SHORT_SCREEN_INSET

        BoxWithConstraints {
            Surface(
                modifier = Modifier
                    .width(
                        (displayWidth * configuration.windowWidthFraction(isPortrait))
                            .coerceAtMost(maxWidth) - horizontalInset * 2,
                    )
                    .heightIn(max = maxHeight - verticalInset * 2),
                shape = AlertDialogDefaults.shape,
                color = AlertDialogDefaults.containerColor,
                tonalElevation = AlertDialogDefaults.TonalElevation,
                content = content,
            )
        }
    }
}

private fun Configuration.windowWidthFraction(isPortrait: Boolean): Float =
    when {
        isLayoutSizeAtLeast(Configuration.SCREENLAYOUT_SIZE_XLARGE) -> if (isPortrait) 0.72f else 0.45f
        isLayoutSizeAtLeast(Configuration.SCREENLAYOUT_SIZE_LARGE) -> if (isPortrait) 0.8f else 0.55f
        else -> if (isPortrait) 0.95f else 0.65f
    }

private val TALL_SCREEN_MIN_HEIGHT: Dp = 480.dp
private val TALL_SCREEN_HORIZONTAL_INSET: Dp = 24.dp
private val TALL_SCREEN_VERTICAL_INSET: Dp = 80.dp
private val SHORT_SCREEN_INSET: Dp = 10.dp

@ComponentPreviews
@Composable
private fun AlertDialogWindowPreview() {
    KlickrTheme(dynamicColor = false) {
        AlertDialogWindow(onDismissRequest = {}) {
            AlertDialogContent(
                title = "Warning",
                text = "Something went wrong while saving the scenario.",
                confirmButton = { TextButton(onClick = {}) { Text("OK") } },
            )
        }
    }
}
