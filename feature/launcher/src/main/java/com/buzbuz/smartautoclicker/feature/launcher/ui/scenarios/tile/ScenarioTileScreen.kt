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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.tile

import android.os.Build

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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

import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.AlertDialogContent
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.RadioButtonField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SwitchField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.launcher.R

import kotlinx.coroutines.launch

/**
 * Binds a scenario to a Quick Settings tile slot, with the tile options.
 *
 * @param onDismiss closes the dialog. Called by the user, or once the scenario is bound.
 */
@Composable
fun ScenarioTileScreen(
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

    val state = uiState ?: return
    ScenarioTileDialog(
        uiState = state,
        showAddTileHint = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU,
        onSlotClicked = viewModel::selectSlot,
        onAutoStartChanged = viewModel::setAutoStart,
        onHideOverlayChanged = viewModel::setHideOverlay,
        onConfirmClicked = viewModel::confirm,
        onCancelClicked = dropUnlessResumed(block = onDismiss),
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
    onCancelClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = AlertDialogDefaults.shape,
        color = AlertDialogDefaults.containerColor,
        tonalElevation = AlertDialogDefaults.TonalElevation,
    ) {
        AlertDialogContent(
            title = stringResource(R.string.dialog_title_scenario_tile),
            confirmButton = {
                TextButton(onClick = onConfirmClicked, enabled = uiState.canBeConfirmed) {
                    Text(text = stringResource(android.R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = onCancelClicked) {
                    Text(text = stringResource(android.R.string.cancel))
                }
            },
        ) {
            Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                Text(
                    text = stringResource(R.string.message_scenario_tile, uiState.scenarioName),
                    style = MaterialTheme.typography.bodyMedium,
                )

                Spacer(Modifier.height(KlickrTheme.spacing.s))

                Column(modifier = Modifier.selectableGroup()) {
                    uiState.slots.forEach { slot ->
                        RadioButtonField(
                            title = stringResource(R.string.item_title_tile_slot, slot.slot),
                            selected = slot.slot == uiState.selectedSlot,
                            onClick = { onSlotClicked(slot.slot) },
                            description = FieldDescription.Single(
                                slot.boundScenarioName ?: stringResource(R.string.item_desc_tile_slot_free)
                            ),
                        )
                    }
                }

                Spacer(Modifier.height(KlickrTheme.spacing.s))

                SwitchField(
                    title = stringResource(R.string.field_tile_auto_start_title),
                    checked = uiState.autoStart,
                    onCheckedChange = onAutoStartChanged,
                    description = FieldDescription.Single(stringResource(R.string.field_tile_auto_start_desc)),
                )
                SwitchField(
                    title = stringResource(R.string.field_tile_hide_overlay_title),
                    checked = uiState.hideOverlay,
                    onCheckedChange = onHideOverlayChanged,
                    description = FieldDescription.Single(stringResource(R.string.field_tile_hide_overlay_desc)),
                    enabled = uiState.hideOverlayEnabled,
                )

                if (showAddTileHint) {
                    Spacer(Modifier.height(KlickrTheme.spacing.m))
                    Text(
                        text = stringResource(R.string.message_scenario_tile_add_hint),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

@ComponentPreviews
@Composable
private fun ScenarioTileDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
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
                    boundTile = null,
                ),
                showAddTileHint = true,
                onSlotClicked = {},
                onAutoStartChanged = {},
                onHideOverlayChanged = {},
                onConfirmClicked = {},
                onCancelClicked = {},
            )
        }
    }
}
