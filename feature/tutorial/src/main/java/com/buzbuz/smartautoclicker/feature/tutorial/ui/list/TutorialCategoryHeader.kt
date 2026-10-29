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
package com.buzbuz.smartautoclicker.feature.tutorial.ui.list

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.tutorial.R
import com.buzbuz.smartautoclicker.feature.tutorial.domain.model.TutorialCategoryUiItems

/** Name, icon and long description of the displayed category, on top of its content. */
@Composable
internal fun TutorialCategoryHeader(
    header: TutorialCategoryUiItems.Header,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xl),
    ) {
        ContentCard(
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(HEADER_BORDER_WIDTH, colorResource(R.color.tutorial_header_card_border)),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(header.iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(HEADER_ICON_SIZE),
                )

                Text(
                    text = stringResource(header.categoryNameRes),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Text(
            text = stringResource(header.descriptionRes),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = KlickrTheme.spacing.l),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
    }
}

@ComponentPreviews
@Composable
private fun TutorialCategoryHeaderPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            TutorialCategoryHeader(
                header = TutorialCategoryUiItems.Header(
                    categoryNameRes = R.string.tutorial_category_root_name,
                    descriptionRes = R.string.tutorial_category_root_desc_long,
                    iconRes = R.drawable.ic_tutorials,
                ),
                modifier = Modifier.padding(KlickrTheme.spacing.l),
            )
        }
    }
}

/** Same as the View based header. */
private val HEADER_ICON_SIZE = 64.dp
private val HEADER_BORDER_WIDTH = 2.dp
