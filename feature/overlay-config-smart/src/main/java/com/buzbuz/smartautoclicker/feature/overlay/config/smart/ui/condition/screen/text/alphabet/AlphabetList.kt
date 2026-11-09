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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.text.alphabet


import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRAlphabet
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.BoundedSizeGridCells
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

/**
 * The alphabets of the [AlphabetActivity] sheets, below a card explaining why they should be downloaded.
 *
 * @param alphabets the alphabets to display, null while they are loading. The header isn't shown when empty.
 */
@Composable
internal fun AlphabetList(
    header: String,
    alphabets: List<AlphabetModelUiState>?,
    onAlphabetClicked: (OCRAlphabet) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (alphabets == null) {
        Box(modifier = modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }
        return
    }

    LazyVerticalGrid(
        columns = BoundedSizeGridCells(minSize = AlphabetItemMinWidth, maxSize = AlphabetItemMaxWidth),
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(KlickrTheme.spacing.l),
        verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
        horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
    ) {
        if (alphabets.isNotEmpty()) {
            item(key = HEADER_KEY, span = { GridItemSpan(maxLineSpan) }) {
                ContentCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = header,
                        modifier = Modifier.fillMaxWidth().padding(vertical = KlickrTheme.spacing.s),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        items(items = alphabets, key = { it.alphabet }) { item ->
            AlphabetListItem(
                item = item,
                onClick = { onAlphabetClicked(item.alphabet) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

private const val HEADER_KEY = "header"

private val AlphabetItemMinWidth = 240.dp
private val AlphabetItemMaxWidth = 360.dp

@ComponentPreviews
@Composable
private fun AlphabetListPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            AlphabetList(
                header = "In order to run this scenario, you need to download the following alphabet models.",
                alphabets = listOf(
                    AlphabetModelUiState(
                        alphabet = OCRAlphabet.LATIN,
                        name = R.string.item_alphabet_name_latin,
                        description = R.string.item_alphabet_name_latin_desc,
                        state = AlphabetModelState.Installed,
                    ),
                    AlphabetModelUiState(
                        alphabet = OCRAlphabet.KOREAN,
                        name = R.string.item_alphabet_name_korean,
                        description = R.string.item_alphabet_name_korean_desc,
                        state = AlphabetModelState.Downloadable,
                    ),
                ),
                onAlphabetClicked = {},
            )
        }
    }
}
