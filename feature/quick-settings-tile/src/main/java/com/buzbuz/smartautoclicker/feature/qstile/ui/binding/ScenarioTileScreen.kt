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
package com.buzbuz.smartautoclicker.feature.qstile.ui.binding

import android.os.Build

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.lifecycleScope

import com.buzbuz.smartautoclicker.core.common.designsystem.R as DsR
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.LocalDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.ProvideDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.isTwoPanes
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.VerticalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.RadioButtonField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SwitchField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.qstile.R

import kotlinx.coroutines.launch

/**
 * Binds a scenario to a Quick Settings tile slot, with the tile options.
 *
 * @param onDismiss closes the dialog. Called by the user, or once the scenario is bound or unbound.
 */
@Composable
internal fun ScenarioTileScreen(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ScenarioTileViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val activity = LocalActivity.current as? ComponentActivity

    val boundTile = uiState?.boundTile
    val scenarioName = uiState?.scenarioName
    LaunchedEffect(boundTile) {
        if (boundTile == null || scenarioName == null) return@LaunchedEffect

        // The request waits for the tile component to be ready, it must outlive this dialog.
        val componentName = boundTile.componentName
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && componentName != null && activity != null) {
            activity.lifecycleScope.launch {
                requestAddTileService(activity, componentName, scenarioName)
            }
        }
        currentOnDismiss()
    }

    val isUnbound = uiState?.isUnbound == true
    LaunchedEffect(isUnbound) {
        if (isUnbound) currentOnDismiss()
    }

    val state = uiState ?: return
    ScenarioTileDialog(
        uiState = state,
        showAddTileHint = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU,
        onSlotClicked = viewModel::selectSlot,
        onAutoStartChanged = viewModel::setAutoStart,
        onHideOverlayChanged = viewModel::setHideOverlay,
        onConfirmClicked = viewModel::confirm,
        onCancelClicked = dropUnlessResumed(block = onDismiss),
        onDeleteClicked = viewModel::delete,
        modifier = modifier,
    )
}

/** @param showAddTileHint true to explain how to add the tile, when the system can't do it. */
@Composable
internal fun ScenarioTileDialog(
    uiState: ScenarioTileUiState,
    showAddTileHint: Boolean,
    onSlotClicked: (Int) -> Unit,
    onAutoStartChanged: (Boolean) -> Unit,
    onHideOverlayChanged: (Boolean) -> Unit,
    onConfirmClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
    onCancelClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.dialog_title_scenario_tile),
        onDismissClick = onCancelClicked,
        modifier = modifier,
        actions = {
            if (uiState.deleteVisible) {
                ActionIconButton(
                    icon = DsR.drawable.ds_ic_delete,
                    contentDescription = null,
                    onClick = onDeleteClicked,
                    enabled = uiState.canBeDeleted,
                )
            }
            ActionIconButton(
                icon = DsR.drawable.ds_ic_save_filled,
                contentDescription = null,
                onClick = onConfirmClicked,
                style = IconButtonStyle.Filled,
                enabled = uiState.canBeConfirmed,
            )
        },
    ) {
        val columnCount = if (LocalDialogSizeClass.current.isTwoPanes) TWO_PANES_COLUMN_COUNT else 1

        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.xl),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
        ) {
            Text(
                text = stringResource(R.string.message_scenario_tile, uiState.scenarioName),
                style = MaterialTheme.typography.bodyMedium,
            )

            ContentCard(modifier = Modifier.fillMaxWidth()) {
                FieldGrid(
                    columnCount = columnCount,
                    modifier = Modifier.selectableGroup(),
                    fields = uiState.slots.map { slot ->
                        { fieldModifier ->
                            RadioButtonField(
                                title = stringResource(R.string.item_title_tile_slot, slot.slot),
                                selected = slot.slot == uiState.selectedSlot,
                                onClick = { onSlotClicked(slot.slot) },
                                modifier = fieldModifier,
                                description = FieldDescription.Single(
                                    slot.boundScenarioName ?: stringResource(R.string.item_desc_tile_slot_free)
                                ),
                            )
                        }
                    },
                )
            }

            ContentCard(modifier = Modifier.fillMaxWidth()) {
                FieldGrid(
                    columnCount = columnCount,
                    fields = listOf(
                        { fieldModifier ->
                            SwitchField(
                                title = stringResource(R.string.field_tile_auto_start_title),
                                checked = uiState.autoStart,
                                onCheckedChange = onAutoStartChanged,
                                modifier = fieldModifier,
                                description = FieldDescription.Single(
                                    stringResource(R.string.field_tile_auto_start_desc)
                                ),
                            )
                        },
                        { fieldModifier ->
                            SwitchField(
                                title = stringResource(R.string.field_tile_hide_overlay_title),
                                checked = uiState.hideOverlay,
                                onCheckedChange = onHideOverlayChanged,
                                modifier = fieldModifier,
                                description = FieldDescription.Single(
                                    stringResource(R.string.field_tile_hide_overlay_desc)
                                ),
                                enabled = uiState.hideOverlayEnabled,
                            )
                        },
                    ),
                )
            }

            if (showAddTileHint) {
                Text(
                    text = stringResource(R.string.message_scenario_tile_add_hint),
                    style = KlickrTheme.typography.fieldDescription,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * The [fields] of a card on [columnCount] columns, separated by dividers. The fields of a row have the height of the
 * tallest one.
 */
@Composable
private fun FieldGrid(
    columnCount: Int,
    fields: List<@Composable (Modifier) -> Unit>,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        fields.chunked(columnCount).forEachIndexed { rowIndex, rowFields ->
            if (rowIndex != 0) HorizontalFieldDivider()
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                repeat(columnCount) { columnIndex ->
                    if (columnIndex != 0) VerticalFieldDivider()

                    val fieldModifier = Modifier.weight(1f).fillMaxHeight()
                    rowFields.getOrNull(columnIndex)?.invoke(fieldModifier) ?: Spacer(fieldModifier)
                }
            }
        }
    }
}

private const val TWO_PANES_COLUMN_COUNT = 2

@ScreenPreviews
@Composable
private fun ScenarioTileDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ProvideDialogSizeClass {
            ScenarioTileDialog(
                uiState = ScenarioTileUiState(
                    scenarioName = "Daily login rewards",
                    slots = listOf(
                        TileSlotItem(slot = 1, boundScenarioName = "Cookie clicker burst"),
                        TileSlotItem(slot = 2, boundScenarioName = null),
                        TileSlotItem(slot = 3, boundScenarioName = null),
                        TileSlotItem(slot = 4, boundScenarioName = "Auto-collect farm"),
                    ),
                    selectedSlot = 2,
                    autoStart = true,
                    hideOverlay = false,
                    hideOverlayEnabled = true,
                    canBeConfirmed = true,
                    deleteVisible = true,
                    canBeDeleted = true,
                    boundTile = null,
                    isUnbound = false,
                ),
                showAddTileHint = true,
                onSlotClicked = {},
                onAutoStartChanged = {},
                onHideOverlayChanged = {},
                onConfirmClicked = {},
                onCancelClicked = {},
                onDeleteClicked = {},
            )
        }
    }
}
