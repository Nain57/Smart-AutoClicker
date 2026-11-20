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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.OR
import com.buzbuz.smartautoclicker.core.domain.model.condition.ConditionExpressionValidity
import com.buzbuz.smartautoclicker.core.domain.model.condition.MAX_CONDITION_PARENTHESES
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ConditionExpressionError
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ConditionExpressionUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ConditionExpressionUiToken

/**
 * The text of a conditions expression, such as `((A OR B) AND C) OR D`, followed by the reason why it is invalid if it
 * isn't. The parentheses only showing how AND binds tighter than OR are dimmed.
 */
@Composable
internal fun ConditionExpressionText(
    expression: ConditionExpressionUiState,
    modifier: Modifier = Modifier,
    conditionText: (index: Int, name: String) -> String = { _, name -> name },
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs)) {
        Text(
            text = expression.toAnnotatedString(conditionText),
            style = MaterialTheme.typography.bodyMedium,
        )

        expression.error?.let { error ->
            Text(
                text = conditionExpressionErrorText(error, conditionText(error.conditionIndex, error.conditionName)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

/** @return the message explaining the [error] to the user, designating its condition with [conditionText]. */
@Composable
private fun conditionExpressionErrorText(error: ConditionExpressionError, conditionText: String): String =
    when (error) {
        is ConditionExpressionError.TooManyParentheses -> stringResource(
            when (error.side) {
                ConditionExpressionValidity.ParenthesesSide.OPENING -> R.string.condition_expression_error_too_many_opening
                ConditionExpressionValidity.ParenthesesSide.CLOSING -> R.string.condition_expression_error_too_many_closing
            },
            conditionText,
            MAX_CONDITION_PARENTHESES,
        )

        is ConditionExpressionError.UnopenedClosingParenthesis ->
            stringResource(R.string.condition_expression_error_unopened_closing, conditionText)

        is ConditionExpressionError.UnclosedOpeningParentheses -> pluralStringResource(
            R.plurals.condition_expression_error_unclosed_opening,
            error.count,
            conditionText,
            error.count,
        )
    }

/** @return the text of the operator, as displayed in the expression and on the connectors. */
@Composable
internal fun conditionOperatorText(operator: Int): String =
    stringResource(if (operator == OR) R.string.condition_operator_or else R.string.condition_operator_and).trim()

@Composable
private fun ConditionExpressionUiState.toAnnotatedString(
    conditionText: (index: Int, name: String) -> String,
): AnnotatedString {
    val operatorStyle = SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
    val implicitStyle = SpanStyle(color = MaterialTheme.colorScheme.outline)
    val operandStyle = SpanStyle(fontWeight = FontWeight.Medium)
    val andText = conditionOperatorText(AND)
    val orText = conditionOperatorText(OR)

    return buildAnnotatedString {
        tokens.forEach { token ->
            when (token) {
                is ConditionExpressionUiToken.OpeningParenthesis ->
                    if (token.isImplicit) withStyle(implicitStyle) { append('(') }
                    else append('(')

                is ConditionExpressionUiToken.ClosingParenthesis ->
                    if (token.isImplicit) withStyle(implicitStyle) { append(')') }
                    else append(')')

                is ConditionExpressionUiToken.Operator -> {
                    append(' ')
                    withStyle(operatorStyle) { append(if (token.operator == OR) orText else andText) }
                    append(' ')
                }

                is ConditionExpressionUiToken.Operand -> withStyle(operandStyle) { append(conditionText(token.conditionIndex, token.name)) }
            }
        }
    }
}

@ComponentPreviews
@Composable
private fun ConditionExpressionTextPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            ) {
                ConditionExpressionText(
                    expression = ConditionExpressionUiState(
                        tokens = listOf(
                            ConditionExpressionUiToken.OpeningParenthesis(isImplicit = true),
                            ConditionExpressionUiToken.Operand(0, "Button"),
                            ConditionExpressionUiToken.Operator(AND),
                            ConditionExpressionUiToken.Operand(1, "Red pixel"),
                            ConditionExpressionUiToken.ClosingParenthesis(isImplicit = true),
                            ConditionExpressionUiToken.Operator(OR),
                            ConditionExpressionUiToken.Operand(2, "Every 10s"),
                        ),
                        connectors = emptyList(),
                        error = null,
                    ),
                )
                ConditionExpressionText(
                    expression = ConditionExpressionUiState(
                        tokens = listOf(
                            ConditionExpressionUiToken.OpeningParenthesis(isImplicit = false),
                            ConditionExpressionUiToken.Operand(0, "Button"),
                            ConditionExpressionUiToken.Operator(OR),
                            ConditionExpressionUiToken.Operand(1, "Red pixel"),
                        ),
                        connectors = emptyList(),
                        error = ConditionExpressionError.UnclosedOpeningParentheses(0, "Button", 1),
                    ),
                )
            }
        }
    }
}
