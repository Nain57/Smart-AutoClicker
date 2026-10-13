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
package com.buzbuz.smartautoclicker.core.common.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.colors.DarkColorScheme
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.colors.DarkKlickrColors
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.colors.KlickrColors
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.colors.LightColorScheme
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.colors.LightKlickrColors
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.colors.LocalKlickrColors
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.dimensions.Dimensions
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.dimensions.Spacing
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.styles.OverlayStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.typography.KlickrTypography
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.typography.LocalKlickrTypography
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.typography.klickrTypography

/**
 * Root theme of the Compose UI.
 *
 * Material 3 tokens are read through [MaterialTheme], app specific ones through [KlickrTheme].
 * Dynamic colors are applied when available, as with DynamicColors.wrapContextIfAvailable for the View UI.
 */
@Composable
fun KlickrTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = colorScheme(darkTheme, dynamicColor)
    val klickrColors = if (darkTheme) DarkKlickrColors else LightKlickrColors
    val typography = Typography()

    CompositionLocalProvider(
        LocalKlickrColors provides klickrColors,
        LocalKlickrTypography provides klickrTypography(typography),
        LocalOverlayStyle provides OverlayStyle(),
        LocalSpacing provides Spacing(),
        LocalDimensions provides Dimensions(),
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = Shapes(),
            content = content,
        )
    }
}

object KlickrTheme {

    val colors: KlickrColors
        @Composable @ReadOnlyComposable get() = LocalKlickrColors.current

    val typography: KlickrTypography
        @Composable @ReadOnlyComposable get() = LocalKlickrTypography.current

    val overlay: OverlayStyle
        @Composable @ReadOnlyComposable get() = LocalOverlayStyle.current

    val spacing: Spacing
        @Composable @ReadOnlyComposable get() = LocalSpacing.current

    val dimensions: Dimensions
        @Composable @ReadOnlyComposable get() = LocalDimensions.current
}

@Composable
private fun colorScheme(darkTheme: Boolean, dynamicColor: Boolean): ColorScheme =
    when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(LocalContext.current)
            else dynamicLightColorScheme(LocalContext.current)

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

private val LocalOverlayStyle = staticCompositionLocalOf { OverlayStyle() }
private val LocalSpacing = staticCompositionLocalOf { Spacing() }
private val LocalDimensions = staticCompositionLocalOf { Dimensions() }
