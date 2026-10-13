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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme


/**
 * Filled button displaying a progress indicator while [loading].
 * A loading button can't be clicked, but keeps its enabled colors.
 */
@Composable
fun LoadableButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val colors = ButtonDefaults.buttonColors()

    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled && !loading,
        colors = if (loading) colors.withEnabledColorsWhenDisabled() else colors,
    ) {
        LoadableButtonContent(text = text, loading = loading)
    }
}

/** Outlined version of [LoadableButton]. */
@Composable
fun OutlinedLoadableButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val colors = ButtonDefaults.outlinedButtonColors()

    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled && !loading,
        colors = if (loading) colors.withEnabledColorsWhenDisabled() else colors,
        border = ButtonDefaults.outlinedButtonBorder(enabled = enabled || loading),
    ) {
        LoadableButtonContent(text = text, loading = loading)
    }
}

@Composable
private fun LoadableButtonContent(text: String, loading: Boolean) {
    if (loading) {
        CircularProgressIndicator(
            modifier = Modifier.size(ButtonDefaults.IconSize),
            color = LocalContentColor.current,
            strokeWidth = PROGRESS_STROKE_WIDTH,
        )
        if (text.isNotEmpty()) Spacer(Modifier.width(ButtonDefaults.IconSpacing))
    }

    if (text.isNotEmpty()) Text(text = text)
}

private fun ButtonColors.withEnabledColorsWhenDisabled(): ButtonColors =
    copy(disabledContainerColor = containerColor, disabledContentColor = contentColor)

private val PROGRESS_STROKE_WIDTH = 2.dp

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun LoadableButtonPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
            ) {
                LoadableButton(text = "Enabled", onClick = {}, modifier = Modifier.fillMaxWidth())
                LoadableButton(text = "Loading", onClick = {}, modifier = Modifier.fillMaxWidth(), loading = true)
                LoadableButton(text = "", onClick = {}, modifier = Modifier.fillMaxWidth(), loading = true)
                LoadableButton(text = "Disabled", onClick = {}, modifier = Modifier.fillMaxWidth(), enabled = false)

                OutlinedLoadableButton(text = "Enabled", onClick = {}, modifier = Modifier.fillMaxWidth())
                OutlinedLoadableButton(text = "Loading", onClick = {}, modifier = Modifier.fillMaxWidth(), loading = true)
                OutlinedLoadableButton(text = "Disabled", onClick = {}, modifier = Modifier.fillMaxWidth(), enabled = false)
            }
        }
    }
}
