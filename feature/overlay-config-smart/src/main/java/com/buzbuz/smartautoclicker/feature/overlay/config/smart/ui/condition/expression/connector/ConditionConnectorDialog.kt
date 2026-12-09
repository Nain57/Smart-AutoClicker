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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.expression.connector

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.AlertDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.OR
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ConditionConnectorUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.expression.conditionOperatorText
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.expression.connector.composable.OperatorSelector
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.expression.connector.composable.ParenthesesStepper

/**
 * Edits a connector of the conditions expression: the parentheses closed after the previous condition, the operator,
 * and the parentheses opened before the next condition. The start and end connectors only have their parentheses.
 *
 * The changes are applied as they are made, Done and back only close the dialog.
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param conditionNames the names of the conditions, to tell where the parentheses are.
 * @param onConnectorChanged called with the closing parentheses, the operator and the opening parentheses on each
 * change. The values that don't apply to the connector are the ones of [connector], or 0.
 */
internal class ConditionConnectorDestination(
    val connector: ConditionConnectorUiState,
    val conditionNames: List<String>,
    val onConnectorChanged: (closing: Int, operator: Int, opening: Int) -> Unit,
) : AlertDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.CONDITION_CONNECTOR
}

@Composable
internal fun ConditionConnectorScreen(
    backStack: OverlayBackStack,
    destination: ConditionConnectorDestination,
) {
    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }
    BackHandler(onBack = close)

    val initial = remember(destination) { destination.connector.toValues() }
    var closing by remember(destination) { mutableIntStateOf(initial.closing) }
    var operator by remember(destination) { mutableIntStateOf(initial.operator) }
    var opening by remember(destination) { mutableIntStateOf(initial.opening) }
    val notifyChange: () -> Unit = { destination.onConnectorChanged(closing, operator, opening) }

    ConditionConnectorDialog(
        connector = destination.connector,
        previousConditionName = destination.connector.previousConditionName(destination.conditionNames),
        nextConditionName = destination.connector.nextConditionName(destination.conditionNames),
        closing = closing,
        operator = operator,
        opening = opening,
        onClosingChanged = { closing = it; notifyChange() },
        onOperatorChanged = { operator = it; notifyChange() },
        onOpeningChanged = { opening = it; notifyChange() },
        onDoneClicked = dropUnlessResumed(block = close),
    )
}

/**
 * @param connector the edited connector, telling which values can be edited. Its values are the initial ones only.
 * @param closing the parentheses closed after [previousConditionName].
 * @param opening the parentheses opened before [nextConditionName].
 */
@Composable
internal fun ConditionConnectorDialog(
    connector: ConditionConnectorUiState,
    previousConditionName: String?,
    nextConditionName: String?,
    closing: Int,
    operator: Int,
    opening: Int,
    onClosingChanged: (Int) -> Unit,
    onOperatorChanged: (Int) -> Unit,
    onOpeningChanged: (Int) -> Unit,
    onDoneClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isBetween = connector is ConditionConnectorUiState.Between
    val hasClosing = connector !is ConditionConnectorUiState.Start
    val hasOpening = connector !is ConditionConnectorUiState.End

    Column(
        verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
        modifier = modifier
            .padding(KlickrTheme.spacing.xl)
            .verticalScroll(rememberScrollState()),
    ) {
        ConnectorPreview(
            previousConditionName = previousConditionName,
            nextConditionName = nextConditionName,
            text = when (connector) {
                is ConditionConnectorUiState.Start -> parenthesesText('(', opening).ifEmpty { NO_PARENTHESES_TEXT }
                is ConditionConnectorUiState.End -> parenthesesText(')', closing).ifEmpty { NO_PARENTHESES_TEXT }
                is ConditionConnectorUiState.Between -> connectorText(closing, conditionOperatorText(operator), opening)
            },
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (isBetween) Arrangement.SpaceBetween else Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (hasClosing) {
                ParenthesesStepper(
                    parenthesis = ')',
                    count = closing,
                    label = stringResource(R.string.field_condition_connector_close),
                    increaseDescription = stringResource(R.string.content_desc_add_closing_parenthesis),
                    decreaseDescription = stringResource(R.string.content_desc_remove_closing_parenthesis),
                    onCountChanged = onClosingChanged,
                )
            }

            if (isBetween) {
                OperatorSelector(
                    operator = operator,
                    onOperatorChanged = onOperatorChanged,
                    orItemModifier = Modifier.tutorialMonitored(MonitoredViewType.CONDITION_CONNECTOR_DIALOG_OPERATOR_ITEM_OR),
                )
            }

            if (hasOpening) {
                ParenthesesStepper(
                    parenthesis = '(',
                    count = opening,
                    label = stringResource(R.string.field_condition_connector_open),
                    increaseDescription = stringResource(R.string.content_desc_add_opening_parenthesis),
                    decreaseDescription = stringResource(R.string.content_desc_remove_opening_parenthesis),
                    onCountChanged = onOpeningChanged,
                )
            }
        }

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            Button(onClick = onDoneClicked, modifier = Modifier.height(44.dp)) {
                Text(text = stringResource(R.string.button_condition_connector_done))
            }
        }
    }
}

/** The connector as it is in the expression, between the names of the conditions around it. */
@Composable
private fun ConnectorPreview(previousConditionName: String?, nextConditionName: String?, text: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(PreviewBackground, RoundedCornerShape(12.dp))
            .padding(horizontal = KlickrTheme.spacing.m, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs),
    ) {
        previousConditionName?.let { PreviewConditionName(it) }
        Text(
            text = text,
            color = Color.White,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            maxLines = 1,
        )
        nextConditionName?.let { PreviewConditionName(it) }
    }
}

@Composable
private fun PreviewConditionName(name: String) {
    Text(
        text = name,
        color = PreviewConditionNameColor,
        fontSize = 13.sp,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

private data class ConnectorValues(val closing: Int, val operator: Int, val opening: Int)

private fun ConditionConnectorUiState.toValues(): ConnectorValues =
    when (this) {
        is ConditionConnectorUiState.Start -> ConnectorValues(closing = 0, operator = AND, opening = openingParentheses)
        is ConditionConnectorUiState.Between -> ConnectorValues(closingParentheses, operator, openingParentheses)
        is ConditionConnectorUiState.End -> ConnectorValues(closing = closingParentheses, operator = AND, opening = 0)
    }

private fun ConditionConnectorUiState.previousConditionName(conditionNames: List<String>): String? =
    when (this) {
        is ConditionConnectorUiState.Start -> null
        is ConditionConnectorUiState.Between -> conditionNames.getOrNull(index)
        is ConditionConnectorUiState.End -> conditionNames.lastOrNull()
    }

private fun ConditionConnectorUiState.nextConditionName(conditionNames: List<String>): String? =
    when (this) {
        is ConditionConnectorUiState.Start -> conditionNames.firstOrNull()
        is ConditionConnectorUiState.Between -> conditionNames.getOrNull(index + 1)
        is ConditionConnectorUiState.End -> null
    }

private const val NO_PARENTHESES_TEXT = "–"
private val PreviewBackground = Color(0xFF1F2230)
private val PreviewConditionNameColor = Color(0xFFC3C7D4)

@ComponentPreviews
@Composable
private fun ConditionConnectorDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface(modifier = Modifier.width(344.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            ConditionConnectorDialog(
                connector = ConditionConnectorUiState.Between(0, 1, OR, 1, isInError = false),
                previousConditionName = "Dark button",
                nextConditionName = "“GOT IT” text",
                closing = 1,
                operator = OR,
                opening = 1,
                onClosingChanged = {},
                onOperatorChanged = {},
                onOpeningChanged = {},
                onDoneClicked = {},
            )
        }
    }
}
