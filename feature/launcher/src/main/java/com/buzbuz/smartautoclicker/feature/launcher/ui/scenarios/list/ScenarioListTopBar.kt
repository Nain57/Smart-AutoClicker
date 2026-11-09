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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction

import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.core.common.designsystem.components.appbar.AppTopBar
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState

/**
 * Top bar of the scenario list, with the actions available for the [type] of the list.
 * When searching, the whole bar is replaced by the search field.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ScenarioListTopBar(
    type: ScenarioListUiState.Type,
    isSearchAvailable: Boolean,
    canExport: Boolean,
    onSearchClick: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onCloseSearchClick: () -> Unit,
    onImportExportClick: () -> Unit,
    onCancelExportClick: () -> Unit,
    onSelectAllClick: () -> Unit,
    onTutorialsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    if (type == ScenarioListUiState.Type.SEARCH) {
        SearchTopBar(
            onSearchQueryChange = onSearchQueryChange,
            onCloseSearchClick = onCloseSearchClick,
            modifier = modifier,
            scrollBehavior = scrollBehavior,
        )
        return
    }

    AppTopBar(
        title = stringResource(R.string.activity_scenario_title),
        modifier = modifier,
        scrollBehavior = scrollBehavior,
    ) {
        when (type) {
            ScenarioListUiState.Type.EXPORT -> {
                ActionIconButton(
                    icon = R.drawable.ds_ic_cancel,
                    contentDescription = stringResource(R.string.menu_item_title_cancel),
                    onClick = onCancelExportClick,
                )
                ActionIconButton(
                    icon = R.drawable.ic_select_all,
                    contentDescription = stringResource(R.string.menu_item_title_select_all),
                    onClick = onSelectAllClick,
                )
                ActionIconButton(
                    icon = R.drawable.ic_load,
                    contentDescription = stringResource(R.string.menu_item_title_export),
                    onClick = onImportExportClick,
                    enabled = canExport,
                )
            }

            else -> {
                if (isSearchAvailable) {
                    ActionIconButton(
                        icon = R.drawable.ds_ic_search,
                        contentDescription = stringResource(R.string.menu_item_title_search),
                        onClick = onSearchClick,
                    )
                }
                ActionIconButton(
                    icon = R.drawable.ic_load,
                    contentDescription = stringResource(R.string.dialog_title_backup),
                    onClick = onImportExportClick,
                )
                ActionIconButton(
                    icon = R.drawable.ic_tutorials,
                    contentDescription = stringResource(R.string.dialog_title_tutorial),
                    onClick = onTutorialsClick,
                )
                ActionIconButton(
                    icon = R.drawable.ds_ic_settings_filled,
                    contentDescription = stringResource(R.string.menu_item_title_settings),
                    onClick = onSettingsClick,
                )
            }
        }
    }
}

/** Top bar with a search field: `[query] [close search]`. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchTopBar(
    onSearchQueryChange: (String) -> Unit,
    onCloseSearchClick: () -> Unit,
    modifier: Modifier = Modifier,
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    val queryState = rememberTextFieldState()
    val currentOnSearchQueryChange by rememberUpdatedState(onSearchQueryChange)
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(queryState) {
        snapshotFlow { queryState.text.toString() }.collect { query -> currentOnSearchQueryChange(query) }
    }
    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }

    TopAppBar(
        title = {
            TextField(
                state = queryState,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                placeholder = { Text(text = stringResource(R.string.menu_item_title_search)) },
                lineLimits = TextFieldLineLimits.SingleLine,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
            )
        },
        modifier = modifier,
        actions = {
            ActionIconButton(
                icon = R.drawable.ds_ic_clear,
                contentDescription = stringResource(R.string.ds_content_desc_close_search),
                onClick = onCloseSearchClick,
            )
        },
        scrollBehavior = scrollBehavior,
    )
}

@ComponentPreviews
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScenarioListTopBarPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(vertical = KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            ) {
                ScenarioListUiState.Type.entries.forEach { type ->
                    ScenarioListTopBar(
                        type = type,
                        isSearchAvailable = true,
                        canExport = false,
                        onSearchClick = {},
                        onSearchQueryChange = {},
                        onCloseSearchClick = {},
                        onImportExportClick = {},
                        onCancelExportClick = {},
                        onSelectAllClick = {},
                        onTutorialsClick = {},
                        onSettingsClick = {},
                    )
                }
            }
        }
    }
}
