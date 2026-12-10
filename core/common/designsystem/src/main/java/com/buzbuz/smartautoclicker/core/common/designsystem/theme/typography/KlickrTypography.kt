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
package com.buzbuz.smartautoclicker.core.common.designsystem.theme.typography

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign

/**
 * Semantic text styles of the app, replacing the AppTheme.TextAppearance XML styles.
 *
 * Plain body texts have no token here: use [androidx.compose.material3.MaterialTheme.typography] directly.
 * Colors are not part of those styles, they are set by the caller or the content color.
 */
@Immutable
data class KlickrTypography(
    val topBarTitle: TextStyle,
    val cardTitle: TextStyle,
    val sectionHeader: TextStyle,
    val listItemTitle: TextStyle,
    val listItemDescription: TextStyle,
    val fieldTitle: TextStyle,
    val fieldDescription: TextStyle,
    val emptyTitle: TextStyle,
    val emptyDescription: TextStyle,
    val eventCardTitle: TextStyle,
    val bannerTitle: TextStyle,
    val bannerBody: TextStyle,
)

internal fun klickrTypography(material: Typography): KlickrTypography =
    KlickrTypography(
        topBarTitle = material.titleLarge,
        cardTitle = material.titleMedium,
        sectionHeader = material.titleMedium,
        listItemTitle = material.titleMedium,
        listItemDescription = material.bodyMedium,
        fieldTitle = material.bodyLarge,
        fieldDescription = material.bodySmall.copy(fontStyle = FontStyle.Italic),
        emptyTitle = material.headlineSmall,
        emptyDescription = material.bodyMedium.copy(fontStyle = FontStyle.Italic),
        eventCardTitle = material.bodyLarge.copy(textAlign = TextAlign.Center),
        bannerTitle = material.headlineSmall.copy(textAlign = TextAlign.Center),
        bannerBody = material.bodyLarge.copy(textAlign = TextAlign.Center),
    )

internal val LocalKlickrTypography = staticCompositionLocalOf { klickrTypography(Typography()) }
