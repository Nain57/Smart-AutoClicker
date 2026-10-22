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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview

import com.buzbuz.smartautoclicker.core.common.designsystem.R
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme


/**
 * Top bar of the dialogs displaying a searchable list: `[dismiss] title [search] [actions]`.
 *
 * The search button replaces the whole bar with a search field: `[query] [close search]`. Closing the search clears the
 * query.
 *
 * @param onSearchQueryChange called with the query each time it changes, an empty one meaning that there is no search.
 */
@Composable
fun SearchDialogTopBar(
    title: String,
    searchHint: String,
    onSearchQueryChange: (String) -> Unit,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    var isSearching by rememberSaveable { mutableStateOf(false) }
    val queryState = rememberTextFieldState()
    val currentOnSearchQueryChange by rememberUpdatedState(onSearchQueryChange)

    LaunchedEffect(queryState) {
        snapshotFlow { queryState.text.toString() }.collect { query -> currentOnSearchQueryChange(query) }
    }

    val closeSearch: () -> Unit = {
        queryState.clearText()
        isSearching = false
    }

    if (!isSearching) {
        DialogTopBar(
            title = title,
            onDismissClick = onDismissClick,
            modifier = modifier,
        ) {
            ActionIconButton(
                icon = R.drawable.ds_ic_search,
                contentDescription = stringResource(R.string.ds_content_desc_search),
                onClick = { isSearching = true },
            )
            actions()
        }
        return
    }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }

    DialogTopBarSurface(modifier = modifier) {
        TextField(
            state = queryState,
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester),
            placeholder = { Text(text = searchHint) },
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
        )

        ActionIconButton(
            icon = R.drawable.ds_ic_clear,
            contentDescription = stringResource(R.string.ds_content_desc_close_search),
            onClick = closeSearch,
        )
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SearchDialogTopBarPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(vertical = KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            ) {
                SearchDialogTopBar(
                    title = "Searchable dialog",
                    searchHint = "Search by name",
                    onSearchQueryChange = {},
                    onDismissClick = {},
                ) {
                    ActionIconButton(
                        icon = R.drawable.ds_ic_add,
                        contentDescription = null,
                        onClick = {},
                        style = IconButtonStyle.Filled,
                    )
                }
            }
        }
    }
}
