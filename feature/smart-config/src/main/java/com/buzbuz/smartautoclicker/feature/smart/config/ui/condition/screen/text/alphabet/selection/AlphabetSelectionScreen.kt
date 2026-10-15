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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.screen.text.alphabet.selection

import android.content.res.Configuration
import android.util.Log

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRAlphabet
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.smart.config.R
import com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.screen.text.alphabet.AlphabetList
import com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.screen.text.alphabet.AlphabetModelState
import com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.screen.text.alphabet.AlphabetModelUiState

/** Selection of the alphabet of the edited text condition. Closed if there is no condition edited. */
@Composable
internal fun AlphabetSelectionScreen(
    onDismiss: () -> Unit,
    viewModel: AlphabetSelectionViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    LaunchedEffect(viewModel) {
        viewModel.isEditingCondition.collect { isEditingCondition ->
            if (isEditingCondition) return@collect

            Log.e(TAG, "Closing AlphabetSelectionScreen because there is no condition edited")
            currentOnDismiss()
        }
    }

    AlphabetSelectionSheet(
        uiState = uiState,
        onDismissClicked = dropUnlessResumed(block = onDismiss),
        onAlphabetClicked = viewModel::onAlphabetClicked,
    )
}

/** @param uiState the state of the sheet, null while it is loading. */
@Composable
internal fun AlphabetSelectionSheet(
    uiState: AlphabetSelectionUiState?,
    onDismissClicked: () -> Unit,
    onAlphabetClicked: (OCRAlphabet) -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.field_text_detection_alphabet_title),
        onDismissClick = onDismissClicked,
        modifier = modifier,
    ) {
        AlphabetList(
            header = stringResource(R.string.item_alphabet_selection_header),
            alphabets = uiState?.alphabets,
            onAlphabetClicked = onAlphabetClicked,
        )
    }
}

private const val TAG = "AlphabetSelectionScreen"

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AlphabetSelectionSheetPreview() {
    KlickrTheme(dynamicColor = false) {
        AlphabetSelectionSheet(
            uiState = AlphabetSelectionUiState(
                alphabets = listOf(
                    AlphabetModelUiState(
                        alphabet = OCRAlphabet.LATIN,
                        name = R.string.item_alphabet_name_latin,
                        description = R.string.item_alphabet_name_latin_desc,
                        state = AlphabetModelState.Selectable(selected = true),
                    ),
                    AlphabetModelUiState(
                        alphabet = OCRAlphabet.CYRILLIC,
                        name = R.string.item_alphabet_name_cyrillic,
                        description = R.string.item_alphabet_name_cyrillic_desc,
                        state = AlphabetModelState.Selectable(selected = false),
                    ),
                    AlphabetModelUiState(
                        alphabet = OCRAlphabet.JAPANESE,
                        name = R.string.item_alphabet_name_japanese,
                        description = R.string.item_alphabet_name_japanese_desc,
                        state = AlphabetModelState.Downloading(progress = 42),
                    ),
                    AlphabetModelUiState(
                        alphabet = OCRAlphabet.KOREAN,
                        name = R.string.item_alphabet_name_korean,
                        description = R.string.item_alphabet_name_korean_desc,
                        state = AlphabetModelState.Downloadable,
                    ),
                ),
            ),
            onDismissClicked = {},
            onAlphabetClicked = {},
        )
    }
}
