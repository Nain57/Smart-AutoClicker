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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.screen.text.alphabet

import android.content.res.Configuration

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview

import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRAlphabet
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.smart.config.R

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

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = KlickrTheme.spacing.l),
    ) {
        if (alphabets.isNotEmpty()) {
            item(key = HEADER_KEY) {
                ContentCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = KlickrTheme.spacing.l)
                        .padding(bottom = KlickrTheme.spacing.l),
                ) {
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

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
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
