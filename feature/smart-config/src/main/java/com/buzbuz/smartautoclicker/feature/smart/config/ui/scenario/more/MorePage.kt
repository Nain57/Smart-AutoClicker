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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.scenario.more

import android.content.res.Configuration
import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SelectorField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SwitchField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.smart.config.R

/**
 * The other configurations of the scenario: counters and debugging.
 * The debugging configuration is only saved with the scenario, see [MoreViewModel.saveConfig].
 */
@Composable
internal fun MorePage(
    onCountersClicked: () -> Unit,
    onDebugViewSettingsClicked: () -> Unit,
    viewModel: MoreViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    More(
        uiState = uiState ?: return,
        onCountersClicked = dropUnlessResumed(block = onCountersClicked),
        onDebugViewClicked = viewModel::toggleIsDebugViewEnabled,
        onDebugViewSettingsClicked = dropUnlessResumed(block = onDebugViewSettingsClicked),
        onDebugReportClicked = viewModel::toggleIsDebugReportEnabled,
        onShowDebugReportClicked = dropUnlessResumed {
            // TODO: DebugReportDialog not migrated to the Compose overlays yet
            Log.w(TAG, "Debug report is not available yet")
        },
    )
}

@Composable
internal fun More(
    uiState: MoreUiState,
    onCountersClicked: () -> Unit,
    onDebugViewClicked: () -> Unit,
    onDebugViewSettingsClicked: () -> Unit,
    onDebugReportClicked: () -> Unit,
    onShowDebugReportClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.xl),
        verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
    ) {
        ContentCard(modifier = Modifier.fillMaxWidth()) {
            SelectorField(
                title = stringResource(R.string.field_counters_title),
                onClick = onCountersClicked,
                description = FieldDescription.Single(uiState.countersDescription),
            )
        }

        ContentCard(modifier = Modifier.fillMaxWidth()) {
            SwitchField(
                title = stringResource(R.string.field_show_debug_view_title),
                checked = uiState.isDebugViewEnabled,
                onCheckedChange = { onDebugViewClicked() },
                description = FieldDescription.Single(stringResource(R.string.field_show_debug_view_desc)),
            )

            HorizontalFieldDivider()

            SelectorField(
                title = stringResource(R.string.field_debug_view_settings_title),
                onClick = onDebugViewSettingsClicked,
                description = FieldDescription.Single(stringResource(R.string.field_debug_view_settings_desc)),
            )
        }

        ContentCard(modifier = Modifier.fillMaxWidth()) {
            SwitchField(
                title = stringResource(R.string.item_title_debug_generate_report),
                checked = uiState.isDebugReportEnabled,
                onCheckedChange = { onDebugReportClicked() },
                description = FieldDescription.Single(stringResource(R.string.item_desc_debug_generate_report)),
            )

            HorizontalFieldDivider()

            SelectorField(
                title = stringResource(R.string.field_show_debug_report_title),
                onClick = onShowDebugReportClicked,
                description = FieldDescription.Stable(
                    texts = listOf(
                        stringResource(R.string.field_show_debug_report_desc_not_available),
                        stringResource(R.string.field_show_debug_report_desc_available),
                    ),
                    selectedIndex = if (uiState.isDebugReportAvailable) 1 else 0,
                ),
                enabled = uiState.isDebugReportAvailable,
            )
        }
    }
}

private const val TAG = "MorePage"

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MorePreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            More(
                uiState = MoreUiState(
                    countersDescription = "2 counters",
                    isDebugViewEnabled = true,
                    isDebugReportEnabled = false,
                    isDebugReportAvailable = false,
                ),
                onCountersClicked = {},
                onDebugViewClicked = {},
                onDebugViewSettingsClicked = {},
                onDebugReportClicked = {},
                onShowDebugReportClicked = {},
            )
        }
    }
}
