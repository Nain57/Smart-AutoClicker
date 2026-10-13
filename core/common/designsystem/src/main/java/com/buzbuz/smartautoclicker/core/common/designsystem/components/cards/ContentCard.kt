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

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview

import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SliderField
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme


enum class CardStyle { Elevated, Filled, Outlined }

/**
 * Card grouping some content, with an optional [title] above it.
 * Clickable when [onClick] is set.
 *
 * @param contentPadding padding around the title and the content. Use [NoCardPadding] for edge to edge content.
 */
@Composable
fun ContentCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    style: CardStyle = CardStyle.Elevated,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = CardDefaultPadding,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cardContent: @Composable ColumnScope.() -> Unit = {
        Column(modifier = Modifier.fillMaxWidth().padding(contentPadding)) {
            if (title != null) {
                Text(
                    text = title,
                    modifier = Modifier.padding(bottom = KlickrTheme.spacing.m),
                    style = KlickrTheme.typography.cardTitle,
                )
            }
            content()
        }
    }

    when (style) {
        CardStyle.Elevated ->
            if (onClick == null) ElevatedCard(modifier = modifier, content = cardContent)
            else ElevatedCard(onClick = onClick, modifier = modifier, content = cardContent)

        CardStyle.Filled ->
            if (onClick == null) Card(modifier = modifier, content = cardContent)
            else Card(onClick = onClick, modifier = modifier, content = cardContent)

        CardStyle.Outlined ->
            if (onClick == null) OutlinedCard(modifier = modifier, content = cardContent)
            else OutlinedCard(onClick = onClick, modifier = modifier, content = cardContent)
    }
}

val NoCardPadding: PaddingValues = PaddingValues()

private val CardDefaultPadding: PaddingValues
    @Composable get() = PaddingValues(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.m)

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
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
                ContentCard(modifier = Modifier.fillMaxWidth(), style = CardStyle.Outlined, onClick = {}) {
                    Text("Clickable outlined card without title")
                }
            }
        }
    }
}
