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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.event

import android.content.res.Configuration
import androidx.annotation.ColorRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.smart.config.R

/** A section of the event dialog, outlined with [color] and with a header of the same color. */
@Composable
internal fun EventSectionCard(
    title: String,
    @ColorRes color: Int,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sectionColor = colorResource(color)

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(),
        elevation = CardDefaults.elevatedCardElevation(),
        border = BorderStroke(EventSectionBorderWidth, sectionColor),
    ) {
        Text(
            text = title,
            modifier = Modifier
                .fillMaxWidth()
                .background(sectionColor)
                .padding(vertical = KlickrTheme.spacing.xs),
            color = EventSectionTitleColor,
            style = KlickrTheme.typography.eventCardTitle,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.s),
            content = content,
        )
    }
}

private val EventSectionBorderWidth = 2.dp
private val EventSectionTitleColor = Color.White

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun EventSectionCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            ) {
                EventSectionCard(title = "Conditions", color = R.color.event_conditions_color) {
                    Text("Conditions content")
                }
                EventSectionCard(title = "Actions", color = R.color.event_actions_color) {
                    Text("Actions content")
                }
                EventSectionCard(title = "State", color = R.color.event_state_color) {
                    Text("State content")
                }
            }
        }
    }
}
