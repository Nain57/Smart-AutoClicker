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

import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.LocalDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.ProvideDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.isTwoPanes
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SelectorField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SwitchField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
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
        CountersCard(
            countersDescription = uiState.countersDescription,
            onCountersClicked = onCountersClicked,
            modifier = Modifier.fillMaxWidth(),
        )

        if (LocalDialogSizeClass.current.isTwoPanes) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            ) {
                DebugViewCard(
                    isDebugViewEnabled = uiState.isDebugViewEnabled,
                    onDebugViewClicked = onDebugViewClicked,
                    onDebugViewSettingsClicked = onDebugViewSettingsClicked,
                    modifier = Modifier.weight(1f),
                )
                DebugReportCard(
                    isDebugReportEnabled = uiState.isDebugReportEnabled,
                    isDebugReportAvailable = uiState.isDebugReportAvailable,
                    onDebugReportClicked = onDebugReportClicked,
                    onShowDebugReportClicked = onShowDebugReportClicked,
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            DebugViewCard(
                isDebugViewEnabled = uiState.isDebugViewEnabled,
                onDebugViewClicked = onDebugViewClicked,
                onDebugViewSettingsClicked = onDebugViewSettingsClicked,
                modifier = Modifier.fillMaxWidth(),
            )
            DebugReportCard(
                isDebugReportEnabled = uiState.isDebugReportEnabled,
                isDebugReportAvailable = uiState.isDebugReportAvailable,
                onDebugReportClicked = onDebugReportClicked,
                onShowDebugReportClicked = onShowDebugReportClicked,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun CountersCard(
    countersDescription: String,
    onCountersClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ContentCard(modifier = modifier) {
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_counter_reached),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(1f, matchHeightConstraintsFirst = true),
            )
            SelectorField(
                title = stringResource(R.string.field_counters_title),
                onClick = onCountersClicked,
                modifier = Modifier.weight(1f),
                description = FieldDescription.Single(countersDescription),
            )
        }
    }
}

@Composable
private fun DebugViewCard(
    isDebugViewEnabled: Boolean,
    onDebugViewClicked: () -> Unit,
    onDebugViewSettingsClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ContentCard(modifier = modifier) {
        SwitchField(
            title = stringResource(R.string.field_show_debug_view_title),
            checked = isDebugViewEnabled,
            onCheckedChange = { onDebugViewClicked() },
            description = FieldDescription.Single(stringResource(R.string.field_show_debug_view_desc)),
            titleIcon = painterResource(R.drawable.ic_debug_view),
        )

        HorizontalFieldDivider()

        SelectorField(
            title = stringResource(R.string.field_debug_view_settings_title),
            onClick = onDebugViewSettingsClicked,
            description = FieldDescription.Single(stringResource(R.string.field_debug_view_settings_desc)),
        )
    }
}

@Composable
private fun DebugReportCard(
    isDebugReportEnabled: Boolean,
    isDebugReportAvailable: Boolean,
    onDebugReportClicked: () -> Unit,
    onShowDebugReportClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ContentCard(modifier = modifier) {
        SwitchField(
            title = stringResource(R.string.item_title_debug_generate_report),
            checked = isDebugReportEnabled,
            onCheckedChange = { onDebugReportClicked() },
            description = FieldDescription.Single(stringResource(R.string.item_desc_debug_generate_report)),
            titleIcon = painterResource(R.drawable.ic_debug_report),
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
                selectedIndex = if (isDebugReportAvailable) 1 else 0,
            ),
            enabled = isDebugReportAvailable,
        )
    }
}

private const val TAG = "MorePage"

@ScreenPreviews
@Composable
private fun MorePreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            ProvideDialogSizeClass {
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
}
