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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.copy.fix.action

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.feature.smart.config.R
import com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.copy.model.MissingCopyReference
import com.buzbuz.smartautoclicker.feature.smart.config.ui.action.legacy.previewActionItem
import com.buzbuz.smartautoclicker.feature.smart.config.ui.action.toggleevent.EventTogglesDestination
import com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.screen.selection.ScreenConditionSelectionDestination
import com.buzbuz.smartautoclicker.feature.smart.config.ui.counter.selection.CounterSelectionDestination
import com.buzbuz.smartautoclicker.feature.smart.config.ui.scenario.listKey

/**
 * Fixes the missing references of actions being copied into the edited event. The event edition must be started
 * before pushing it. Push it over the copy dialog, as the user goes back to it if the fix is dismissed.
 *
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param actionsToCopy the copied actions.
 * @param onFixConfirmed called with the fixed copies once all references are valid, after closing the dialog.
 */
internal class FixActionsCopyDestination(
    val actionsToCopy: List<Action>,
    val onFixConfirmed: (List<Action>) -> Unit,
) : DialogDestination

@Composable
internal fun FixActionsCopyScreen(
    backStack: OverlayBackStack,
    destination: FixActionsCopyDestination,
    viewModel: FixActionsCopyViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    BackHandler(onBack = close)

    FixActionsCopyDialog(
        uiState = uiState,
        onDismissClicked = dropUnlessResumed(block = close),
        onSaveClicked = dropUnlessResumed {
            if (uiState?.canBeCopied != true) return@dropUnlessResumed

            close()
            destination.onFixConfirmed(viewModel.getFixedActionsToCopy())
        },
        onMissingReferenceClicked = { actionId, reference ->
            backStack.pushMissingReferenceReplacement(viewModel, actionId, reference)
        },
    )
}

private fun OverlayBackStack.pushMissingReferenceReplacement(
    viewModel: FixActionsCopyViewModel,
    actionId: Identifier,
    reference: MissingCopyReference,
) {
    when (reference) {
        is MissingCopyReference.EventToggleReference -> {
            val action = viewModel.startEventTogglesEdition(actionId) ?: return
            push(
                EventTogglesDestination(
                    scenarioEvents = viewModel.getScenarioEvents(),
                    eventToggles = action.eventToggles,
                    onConfirmClicked = { toggles -> viewModel.updateEventToggles(actionId, reference, toggles) },
                    onDismissed = viewModel::cancelEventTogglesEdition,
                ),
                displayOverCurrent = true,
            )
        }

        is MissingCopyReference.ScreenConditionReference -> push(
            ScreenConditionSelectionDestination(
                conditions = viewModel.getScreenConditionReplacementCandidates(),
                onConditionSelected = { condition -> viewModel.updateScreenCondition(actionId, reference, condition) },
            ),
            displayOverCurrent = true,
        )

        is MissingCopyReference.CounterReference -> push(
            CounterSelectionDestination(
                onCounterSelected = { counterName -> viewModel.updateCounter(actionId, reference, counterName) },
            ),
            displayOverCurrent = true,
        )
    }
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun FixActionsCopyDialog(
    uiState: FixActionsCopyUiState?,
    onDismissClicked: () -> Unit,
    onSaveClicked: () -> Unit,
    onMissingReferenceClicked: (actionId: Identifier, reference: MissingCopyReference) -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.dialog_title_copy_fix),
        onDismissClick = onDismissClicked,
        modifier = modifier,
        actions = {
            ActionIconButton(
                icon = R.drawable.ic_save_filled,
                contentDescription = null,
                onClick = onSaveClicked,
                style = IconButtonStyle.Filled,
                enabled = uiState?.canBeCopied == true,
            )
        },
    ) {
        if (uiState == null) {
            Box(modifier = Modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
            return@DialogScaffold
        }

        LazyColumn(
            contentPadding = PaddingValues(KlickrTheme.spacing.l),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
        ) {
            item(key = HEADER_KEY) {
                Text(
                    text = stringResource(R.string.item_header_event_copy_fix),
                    style = KlickrTheme.typography.listItemDescription,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            items(uiState.items, key = { item -> item.uiAction.id.listKey }) { item ->
                FixActionCopyCard(
                    item = item,
                    onMissingReferenceClicked = { reference -> onMissingReferenceClicked(item.uiAction.id, reference) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@Composable
private fun FixActionCopyCard(
    item: FixActionCopyItem,
    onMissingReferenceClicked: (MissingCopyReference) -> Unit,
    modifier: Modifier = Modifier,
) {
    val itemTypeColor = colorResource(R.color.event_actions_color)

    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(),
        border = BorderStroke(FixCardBorderWidth, itemTypeColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = KlickrTheme.dimensions.itemHeightBig)
                .padding(horizontal = KlickrTheme.spacing.l),
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(item.uiAction.icon),
                contentDescription = null,
                tint = if (item.uiAction.isInError) MaterialTheme.colorScheme.error else LocalContentColor.current,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = KlickrTheme.spacing.s),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xxs),
            ) {
                Text(
                    text = item.uiAction.name,
                    style = KlickrTheme.typography.listItemTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(
                        if (item.isValidForCopy) R.string.item_copy_fix_description_ok
                        else R.string.item_copy_fix_description_missing
                    ),
                    style = KlickrTheme.typography.listItemDescription,
                    color =
                        if (item.isValidForCopy) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.error,
                )
            }

            Icon(
                painter = painterResource(if (item.isValidForCopy) R.drawable.ic_confirm else R.drawable.ic_warning),
                contentDescription = null,
                tint = if (item.isValidForCopy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
        }

        item.missingReferences.forEach { reference ->
            HorizontalDivider()
            MissingReferenceItem(reference = reference, onClick = { onMissingReferenceClicked(reference) })
        }
    }
}

@Composable
private fun MissingReferenceItem(
    reference: MissingCopyReference,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = KlickrTheme.dimensions.itemHeight)
            .clickable(onClick = onClick)
            .padding(horizontal = KlickrTheme.spacing.l),
        horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(reference.iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
        )
        Text(
            text = reference.name,
            modifier = Modifier.weight(1f),
            style = KlickrTheme.typography.listItemDescription,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@get:DrawableRes
private val MissingCopyReference.iconRes: Int
    get() = when (this) {
        is MissingCopyReference.EventToggleReference -> R.drawable.ic_toggle_event
        is MissingCopyReference.ScreenConditionReference -> R.drawable.ic_image_condition
        is MissingCopyReference.CounterReference -> R.drawable.ic_change_counter
    }

private val FixCardBorderWidth = 2.dp
private const val HEADER_KEY = "header"

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun FixActionsCopyDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        FixActionsCopyDialog(
            uiState = FixActionsCopyUiState(
                items = listOf(
                    FixActionCopyItem(
                        uiAction = previewActionItem(id = 1, name = "Wait for the popup", isInError = false),
                        missingReferences = emptyList(),
                    ),
                    FixActionCopyItem(
                        uiAction = previewActionItem(id = 2, name = "Click on the button", isInError = true),
                        missingReferences = listOf(
                            MissingCopyReference.ScreenConditionReference(
                                name = "Button image",
                                conditionId = Identifier(id = 10L),
                            ),
                            MissingCopyReference.CounterReference(name = "Loop count"),
                        ),
                    ),
                ),
                canBeCopied = false,
            ),
            onDismissClicked = {},
            onSaveClicked = {},
            onMissingReferenceClicked = { _, _ -> },
        )
    }
}
