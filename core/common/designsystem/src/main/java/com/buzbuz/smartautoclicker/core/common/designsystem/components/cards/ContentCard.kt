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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.cards

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

import com.buzbuz.smartautoclicker.core.common.designsystem.R
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.TitleIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SliderField
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme


enum class CardStyle { Elevated, Filled, Outlined }

/**
 * Card grouping some content, with an optional [title] above it.
 * Clickable when [onClick] is set.
 *
 * @param titleAction displayed at the end of the [title], usually a [TitleIconButton]. Ignored without title.
 * @param contentPadding padding around the title and the content. Use [NoCardPadding] for edge to edge content.
 * @param border border drawn around the card, replacing the default one of the [CardStyle.Outlined] style.
 */
@Composable
fun ContentCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    titleAction: (@Composable () -> Unit)? = null,
    style: CardStyle = CardStyle.Elevated,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = CardDefaultPadding,
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cardContent: @Composable ColumnScope.() -> Unit = {
        Column(modifier = Modifier.fillMaxWidth().padding(contentPadding)) {
            if (title != null) {
                CardTitle(title, titleAction)
            }
            content()
        }
    }

    // ElevatedCard has no border parameter, so all styles go through Card with the defaults of their own variant.
    val shape = when (style) {
        CardStyle.Elevated -> CardDefaults.elevatedShape
        CardStyle.Filled -> CardDefaults.shape
        CardStyle.Outlined -> CardDefaults.outlinedShape
    }
    val colors = when (style) {
        CardStyle.Elevated -> CardDefaults.elevatedCardColors()
        CardStyle.Filled -> CardDefaults.cardColors()
        CardStyle.Outlined -> CardDefaults.outlinedCardColors()
    }
    val elevation = when (style) {
        CardStyle.Elevated -> CardDefaults.elevatedCardElevation()
        CardStyle.Filled -> CardDefaults.cardElevation()
        CardStyle.Outlined -> CardDefaults.outlinedCardElevation()
    }
    val cardBorder = border ?: if (style == CardStyle.Outlined) CardDefaults.outlinedCardBorder() else null

    if (onClick == null) {
        Card(
            modifier = modifier,
            shape = shape,
            colors = colors,
            elevation = elevation,
            border = cardBorder,
            content = cardContent,
        )
    } else {
        Card(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            colors = colors,
            elevation = elevation,
            border = cardBorder,
            content = cardContent,
        )
    }
}

@Composable
private fun CardTitle(title: String, action: (@Composable () -> Unit)?) {
    if (action == null) {
        Text(
            text = title,
            modifier = Modifier.padding(bottom = KlickrTheme.spacing.m),
            style = KlickrTheme.typography.cardTitle,
        )
        return
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = KlickrTheme.spacing.m)
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = KlickrTheme.typography.cardTitle,
        )
        action()
    }
}

val NoCardPadding: PaddingValues = PaddingValues()

private val CardDefaultPadding: PaddingValues
    @Composable get() = PaddingValues(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.m)

@ComponentPreviews
@Composable
private fun ContentCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
            ) {
                ContentCard(modifier = Modifier.fillMaxWidth(), title = "Elevated card") {
                    SliderField(title = "Slider field", value = 4f, onValueChange = {}, valueRange = 0f..20f)
                }
                ContentCard(modifier = Modifier.fillMaxWidth(), title = "Filled card", style = CardStyle.Filled) {
                    Text("Card content")
                }
                ContentCard(
                    modifier = Modifier.fillMaxWidth(),
                    title = "Card with a title action",
                    titleAction = {
                        TitleIconButton(icon = R.drawable.ds_ic_add, contentDescription = null, onClick = {})
                    },
                ) {
                    Text("Card content")
                }
                ContentCard(modifier = Modifier.fillMaxWidth(), style = CardStyle.Outlined, onClick = {}) {
                    Text("Clickable outlined card without title")
                }
            }
        }
    }
}
