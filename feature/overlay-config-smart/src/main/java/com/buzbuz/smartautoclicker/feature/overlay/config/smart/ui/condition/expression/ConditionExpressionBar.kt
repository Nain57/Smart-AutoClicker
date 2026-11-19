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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.OR
import com.buzbuz.smartautoclicker.core.domain.model.condition.MAX_CONDITION_PARENTHESES
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ConditionConnectorUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ConditionExpressionError
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ConditionExpressionUiState

/**
 * The conditions of an event with the pills of their connectors: the start pill, a pill between each pair of
 * conditions, and the end pill. Clicking a pill edits its parentheses and operator.
 *
 * @param conditionNames the names of the conditions, in their order.
 * @param focusedIndex the index of the condition to highlight.
 */
@Composable
internal fun ConditionExpressionBar(
    expression: ConditionExpressionUiState,
    conditionNames: List<String>,
    focusedIndex: Int,
    onConnectorClicked: (ConditionConnectorUiState) -> Unit,
    onConditionClicked: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(KlickrTheme.spacing.s),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs),
        ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                expression.connectors.forEachIndexed { index, connector ->
                    ConnectorPill(connector = connector, onClick = { onConnectorClicked(connector) })

                    conditionNames.getOrNull(index)?.takeIf { index < expression.connectors.lastIndex }?.let { name ->
                        ConditionChip(
                            name = name,
                            isFocused = index == focusedIndex,
                            onClick = { onConditionClicked(index) },
                        )
                    }
                }
            }

            expression.error?.let { error ->
                Text(
                    text = conditionExpressionErrorText(error),
                    modifier = Modifier.padding(horizontal = KlickrTheme.spacing.xs),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

/** A connector, such as `) AND ((`. */
@Composable
private fun ConnectorPill(
    connector: ConditionConnectorUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentDescription = stringResource(R.string.content_desc_condition_connector)
    Surface(
        onClick = onClick,
        modifier = modifier.semantics { this.contentDescription = contentDescription },
        shape = CircleShape,
        color =
            if (connector.isInError) MaterialTheme.colorScheme.errorContainer
            else MaterialTheme.colorScheme.secondaryContainer,
        border = if (connector.isInError) BorderStroke(1.dp, MaterialTheme.colorScheme.error) else null,
    ) {
        Text(
            text = connector.toPillText(),
            modifier = Modifier
                .widthIn(min = PillMinWidth)
                .padding(horizontal = KlickrTheme.spacing.s, vertical = KlickrTheme.spacing.xxs),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun ConditionChip(
    name: String,
    isFocused: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = if (isFocused) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Text(
            text = name,
            modifier = Modifier
                .widthIn(max = ChipMaxWidth)
                .padding(horizontal = KlickrTheme.spacing.s, vertical = KlickrTheme.spacing.xxs),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ConditionConnectorUiState.toPillText(): String =
    when (this) {
        is ConditionConnectorUiState.Start -> parenthesesText('(', openingParentheses)
        is ConditionConnectorUiState.End -> parenthesesText(')', closingParentheses)
        is ConditionConnectorUiState.Between -> buildString {
            append(parenthesesText(')', closingParentheses, emptyText = ""))
            if (isNotEmpty()) append(' ')
            append(conditionOperatorText(operator))
            val opening = parenthesesText('(', openingParentheses, emptyText = "")
            if (opening.isNotEmpty()) append(' ').append(opening)
        }
    }

/** Counts above the maximum, after the merge of a deleted condition, are displayed as a number to be lowered. */
private fun parenthesesText(parenthesis: Char, count: Int, emptyText: String = EMPTY_PARENTHESES_TEXT): String =
    when {
        count <= 0 -> emptyText
        count > MAX_CONDITION_PARENTHESES -> "$parenthesis×$count"
        else -> parenthesis.toString().repeat(count)
    }

private const val EMPTY_PARENTHESES_TEXT = "·"
private val PillMinWidth = 32.dp
private val ChipMaxWidth = 120.dp

@ComponentPreviews
@Composable
private fun ConditionExpressionBarPreview() {
    KlickrTheme(dynamicColor = false) {
        Column(
            modifier = Modifier.padding(KlickrTheme.spacing.l),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
        ) {
            ConditionExpressionBar(
                expression = ConditionExpressionUiState(
                    tokens = emptyList(),
                    connectors = listOf(
                        ConditionConnectorUiState.Start(openingParentheses = 1, isInError = false),
                        ConditionConnectorUiState.Between(0, 0, OR, 0, isInError = false),
                        ConditionConnectorUiState.Between(1, 1, AND, 0, isInError = false),
                        ConditionConnectorUiState.End(closingParentheses = 0, isInError = false),
                    ),
                    error = null,
                ),
                conditionNames = listOf("Button", "Red pixel", "Every 10s"),
                focusedIndex = 1,
                onConnectorClicked = {},
                onConditionClicked = {},
            )
            ConditionExpressionBar(
                expression = ConditionExpressionUiState(
                    tokens = emptyList(),
                    connectors = listOf(
                        ConditionConnectorUiState.Start(openingParentheses = 0, isInError = false),
                        ConditionConnectorUiState.Between(0, 5, AND, 0, isInError = true),
                        ConditionConnectorUiState.End(closingParentheses = 0, isInError = false),
                    ),
                    error = ConditionExpressionError.UnopenedClosingParenthesis("Button"),
                ),
                conditionNames = listOf("Button", "Red pixel"),
                focusedIndex = 0,
                onConnectorClicked = {},
                onConditionClicked = {},
            )
        }
    }
}
