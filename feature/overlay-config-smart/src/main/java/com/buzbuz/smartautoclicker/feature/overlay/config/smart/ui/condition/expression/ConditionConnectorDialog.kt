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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.expression

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.SegmentedButtonItem
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SegmentedButtonsField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.OR
import com.buzbuz.smartautoclicker.core.domain.model.condition.MAX_CONDITION_PARENTHESES
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ConditionConnectorUiState

/**
 * Edits a connector of the conditions expression: the parentheses closed after the previous condition, the operator,
 * and the parentheses opened before the next condition. The start and end connectors only have one of them.
 *
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param conditionNames the names of the conditions, to tell where the parentheses are.
 * @param onConnectorSaved called with the closing parentheses, the operator and the opening parentheses when the user
 * saves. The values that don't apply to the connector are the ones of [connector], or 0.
 */
internal class ConditionConnectorDestination(
    val connector: ConditionConnectorUiState,
    val conditionNames: List<String>,
    val onConnectorSaved: (closing: Int, operator: Int, opening: Int) -> Unit,
) : DialogDestination

@Composable
internal fun ConditionConnectorScreen(
    backStack: OverlayBackStack,
    destination: ConditionConnectorDestination,
) {
    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }
    BackHandler(onBack = close)

    ConditionConnectorDialog(
        connector = destination.connector,
        conditionNames = destination.conditionNames,
        onSaveClicked = { closing, operator, opening ->
            destination.onConnectorSaved(closing, operator, opening)
            close()
        },
        onDismissClicked = dropUnlessResumed(block = close),
    )
}

@Composable
internal fun ConditionConnectorDialog(
    connector: ConditionConnectorUiState,
    conditionNames: List<String>,
    onSaveClicked: (closing: Int, operator: Int, opening: Int) -> Unit,
    onDismissClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val initial = remember(connector) { connector.toValues() }
    var closing by remember(connector) { mutableIntStateOf(initial.closing) }
    var operator by remember(connector) { mutableIntStateOf(initial.operator) }
    var opening by remember(connector) { mutableIntStateOf(initial.opening) }

    DialogScaffold(
        title = stringResource(
            when (connector) {
                is ConditionConnectorUiState.Start -> R.string.dialog_title_condition_connector_start
                is ConditionConnectorUiState.Between -> R.string.dialog_title_condition_connector_between
                is ConditionConnectorUiState.End -> R.string.dialog_title_condition_connector_end
            }
        ),
        onDismissClick = onDismissClicked,
        modifier = modifier,
        actions = {
            ActionIconButton(
                icon = R.drawable.ds_ic_save_filled,
                contentDescription = null,
                onClick = dropUnlessResumed { onSaveClicked(closing, operator, opening) },
                style = IconButtonStyle.Filled,
                enabled = closing <= MAX_CONDITION_PARENTHESES && opening <= MAX_CONDITION_PARENTHESES,
            )
        },
    ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            val previousName = when (connector) {
                is ConditionConnectorUiState.Start -> null
                is ConditionConnectorUiState.Between -> conditionNames.getOrNull(connector.index)
                is ConditionConnectorUiState.End -> conditionNames.lastOrNull()
            }
            val nextName = when (connector) {
                is ConditionConnectorUiState.Start -> conditionNames.firstOrNull()
                is ConditionConnectorUiState.Between -> conditionNames.getOrNull(connector.index + 1)
                is ConditionConnectorUiState.End -> null
            }

            if (previousName != null) {
                ParenthesesCountField(
                    title = stringResource(R.string.field_condition_connector_closing_title),
                    description = stringResource(R.string.field_condition_connector_closing_desc, previousName),
                    count = closing,
                    onCountChanged = { closing = it },
                )
            }

            if (connector is ConditionConnectorUiState.Between) {
                HorizontalFieldDivider()
                val operatorIndex = if (operator == OR) 1 else 0
                SegmentedButtonsField(
                    title = stringResource(R.string.field_operator_title),
                    items = listOf(
                        SegmentedButtonItem(text = conditionOperatorText(AND)),
                        SegmentedButtonItem(text = conditionOperatorText(OR)),
                    ),
                    selectedIndex = operatorIndex,
                    onSelectionChange = { index -> if (index != null) operator = if (index == 0) AND else OR },
                    description = FieldDescription.Stable(
                        texts = listOf(
                            stringResource(R.string.field_operator_desc_and),
                            stringResource(R.string.field_operator_desc_or),
                        ),
                        selectedIndex = operatorIndex,
                    ),
                )
                HorizontalFieldDivider()
            }

            if (nextName != null) {
                ParenthesesCountField(
                    title = stringResource(R.string.field_condition_connector_opening_title),
                    description = stringResource(R.string.field_condition_connector_opening_desc, nextName),
                    count = opening,
                    onCountChanged = { opening = it },
                )
            }
        }
    }
}

/** A count from 0 to the maximum. A count above it, after the merge of a deleted condition, selects nothing. */
@Composable
private fun ParenthesesCountField(
    title: String,
    description: String,
    count: Int,
    onCountChanged: (Int) -> Unit,
) {
    val isOutOfRange = count > MAX_CONDITION_PARENTHESES
    SegmentedButtonsField(
        title = title,
        items = (0..MAX_CONDITION_PARENTHESES).map { SegmentedButtonItem(text = it.toString()) },
        selectedIndex = count.takeIf { !isOutOfRange },
        onSelectionChange = { index -> if (index != null) onCountChanged(index) },
        description = FieldDescription.Single(
            if (isOutOfRange) stringResource(
                R.string.field_condition_connector_count_out_of_range,
                count,
                MAX_CONDITION_PARENTHESES,
            )
            else description
        ),
    )
}

private data class ConnectorValues(val closing: Int, val operator: Int, val opening: Int)

private fun ConditionConnectorUiState.toValues(): ConnectorValues =
    when (this) {
        is ConditionConnectorUiState.Start -> ConnectorValues(closing = 0, operator = AND, opening = openingParentheses)
        is ConditionConnectorUiState.Between -> ConnectorValues(closingParentheses, operator, openingParentheses)
        is ConditionConnectorUiState.End -> ConnectorValues(closing = closingParentheses, operator = AND, opening = 0)
    }

@ScreenPreviews
@Composable
private fun ConditionConnectorDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ConditionConnectorDialog(
            connector = ConditionConnectorUiState.Between(
                index = 0,
                closingParentheses = 5,
                operator = OR,
                openingParentheses = 1,
                isInError = true,
            ),
            conditionNames = listOf("Button", "Red pixel"),
            onSaveClicked = { _, _, _ -> },
            onDismissClicked = {},
        )
    }
}
