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

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.OR
import com.buzbuz.smartautoclicker.core.domain.model.condition.MAX_CONDITION_PARENTHESES
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ConditionConnectorUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.expression.conditionOperatorText

/**
 * A connector of the conditions expression, displayed in the gap before, between or after the conditions of the brief
 * panel. Between two conditions, it is a pill on a line crossing the gap, colored by its operator. The start and end
 * connectors are pills showing their parentheses, dashed while they have none.
 *
 * Fills the gap: in portrait, the gap is horizontal and the pill content is stacked on up to three lines. In landscape,
 * the gap is vertical, the line is on its start side and the pill content is on a single line.
 */
@Composable
internal fun ConditionConnectorGap(
    connector: ConditionConnectorUiState,
    isLandscape: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    pillModifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        val contentDescription = stringResource(
            when (connector) {
                is ConditionConnectorUiState.Start -> R.string.content_desc_condition_connector_start
                is ConditionConnectorUiState.Between -> R.string.content_desc_condition_connector
                is ConditionConnectorUiState.End -> R.string.content_desc_condition_connector_end
            }
        )
        val pillAlignment = if (isLandscape) Alignment.CenterStart else Alignment.Center
        val touchTargetModifier = pillModifier
            .align(pillAlignment)
            .padding(start = if (isLandscape) LandscapePillStart else 0.dp)
            .sizeIn(minWidth = PillTouchTarget, minHeight = PillTouchTarget)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription }

        when (connector) {
            is ConditionConnectorUiState.Between -> {
                val colors = connectorColors(connector.operator)
                Box(
                    modifier =
                        if (isLandscape) Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = LandscapeLineStart)
                            .width(LineThickness)
                            .fillMaxHeight()
                            .background(colors.line)
                        else Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .height(LineThickness)
                            .background(colors.line),
                )

                Box(modifier = touchTargetModifier, contentAlignment = pillAlignment) {
                    if (isLandscape) BetweenPillSingleLine(connector, colors)
                    else BetweenPillStacked(connector, colors)
                }
            }

            is ConditionConnectorUiState.Start -> Box(modifier = touchTargetModifier, contentAlignment = pillAlignment) {
                EdgePill(parenthesis = '(', count = connector.openingParentheses)
            }

            is ConditionConnectorUiState.End -> Box(modifier = touchTargetModifier, contentAlignment = pillAlignment) {
                EdgePill(parenthesis = ')', count = connector.closingParentheses)
            }
        }
    }
}

@Composable
private fun BetweenPillStacked(connector: ConditionConnectorUiState.Between, colors: ConnectorColors) {
    Column(
        modifier = Modifier
            .widthIn(min = 34.dp)
            .background(colors.pill, PillShape)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        if (connector.closingParentheses > 0) {
            Text(
                text = parenthesesText(')', connector.closingParentheses),
                color = colors.text,
                style = StackedParenthesesTextStyle,
            )
        }
        Text(text = conditionOperatorText(connector.operator), color = colors.text, style = PillTextStyle)
        if (connector.openingParentheses > 0) {
            Text(
                text = parenthesesText('(', connector.openingParentheses),
                color = colors.text,
                style = StackedParenthesesTextStyle,
            )
        }
    }
}

@Composable
private fun BetweenPillSingleLine(connector: ConditionConnectorUiState.Between, colors: ConnectorColors) {
    val text = connectorText(
        closing = connector.closingParentheses,
        operatorText = conditionOperatorText(connector.operator),
        opening = connector.openingParentheses,
    )

    Box(
        modifier = Modifier
            .height(24.dp)
            .background(colors.pill, PillShape)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, color = colors.text, style = PillTextStyle, maxLines = 1)
    }
}

/** The start or end pill: its parentheses on a white background, or a dashed outline while it has none. */
@Composable
private fun EdgePill(parenthesis: Char, count: Int) {
    val isSet = count > 0
    Box(
        modifier = Modifier
            .height(26.dp)
            .widthIn(min = 28.dp)
            .then(
                if (isSet) Modifier.background(EdgePillSetBackground, EdgePillShape)
                else Modifier.dashedBorder(EdgePillEmptyBorder, EdgePillBorderWidth, EdgePillCornerRadius)
            )
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (isSet) parenthesesText(parenthesis, count) else parenthesis.toString(),
            color = if (isSet) EdgePillSetText else EdgePillEmptyText,
            style = EdgePillTextStyle,
            maxLines = 1,
        )
    }
}

private fun Modifier.dashedBorder(color: Color, width: Dp, cornerRadius: Dp): Modifier =
    drawBehind {
        val strokeWidth = width.toPx()
        val radius = cornerRadius.toPx()
        drawRoundRect(
            color = color,
            topLeft = Offset(strokeWidth / 2, strokeWidth / 2),
            size = Size(size.width - strokeWidth, size.height - strokeWidth),
            cornerRadius = CornerRadius(radius, radius),
            style = Stroke(
                width = strokeWidth,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())),
            ),
        )
    }

/** The colors of a connector, depending on its operator. */
internal data class ConnectorColors(val line: Color, val pill: Color, val text: Color)

internal fun connectorColors(operator: Int): ConnectorColors =
    if (operator == OR) ConnectorColors(line = OrColor, pill = OrColor, text = OrTextColor)
    else ConnectorColors(line = AndLineColor, pill = AndPillColor, text = AndTextColor)

/**
 * @return the [count] parentheses, or an empty text if there is none. Counts above the maximum, after the merge of a
 * deleted condition, are displayed as a number to be lowered.
 */
internal fun parenthesesText(parenthesis: Char, count: Int): String =
    when {
        count <= 0 -> ""
        count > MAX_CONDITION_PARENTHESES -> "$parenthesis×$count"
        else -> parenthesis.toString().repeat(count)
    }

/** @return the single line text of a connector, such as `)) OR (`. */
internal fun connectorText(closing: Int, operatorText: String, opening: Int): String =
    buildString {
        val closingText = parenthesesText(')', closing)
        if (closingText.isNotEmpty()) append(closingText).append(' ')
        append(operatorText)
        val openingText = parenthesesText('(', opening)
        if (openingText.isNotEmpty()) append(' ').append(openingText)
    }

/** The size of the gaps between the conditions of the brief panel, holding their connectors. */
internal val ConditionConnectorGapSize: Dp = 44.dp

internal val AndPillColor = Color(0xFF3355EE)
internal val AndTextColor = Color.White
internal val OrColor = Color(0xFFF2A93B)
internal val OrTextColor = Color(0xFF241703)
private val AndLineColor = Color(0xFF5B7CFF)

private val EdgePillSetBackground = Color.White
private val EdgePillSetText = Color(0xFF1B1D24)
private val EdgePillEmptyBorder = Color(0xFF5C6378)
private val EdgePillEmptyText = Color(0xFF8A8FA0)
private val EdgePillBorderWidth = 2.dp
private val EdgePillCornerRadius = 14.dp
private val EdgePillShape = RoundedCornerShape(EdgePillCornerRadius)

private val PillShape = RoundedCornerShape(13.dp)
private val PillTouchTarget = 44.dp
private val LineThickness = 2.dp
private val LandscapePillStart = 16.dp
private val LandscapeLineStart = 28.dp

internal val PillTextStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Bold,
    fontSize = 11.sp,
    lineHeight = 14.sp,
    letterSpacing = 0.02.em,
)
internal val StackedParenthesesTextStyle = PillTextStyle.copy(fontSize = 12.sp, lineHeight = 12.sp, letterSpacing = (-0.08).em)
private val EdgePillTextStyle = PillTextStyle.copy(fontSize = 15.sp, lineHeight = 15.sp, letterSpacing = (-0.04).em)

@ComponentPreviews
@Composable
private fun ConditionConnectorGapPreview() {
    Column(modifier = Modifier.background(Color(0xFF14161D)).padding(8.dp)) {
        Row {
            listOf(
                ConditionConnectorUiState.Start(openingParentheses = 0, isInError = false),
                ConditionConnectorUiState.Between(0, 0, AND, 0, isInError = false),
                ConditionConnectorUiState.Between(1, 2, OR, 1, isInError = false),
                ConditionConnectorUiState.Between(2, 5, AND, 3, isInError = true),
                ConditionConnectorUiState.End(closingParentheses = 2, isInError = false),
            ).forEach { connector ->
                Box(modifier = Modifier.size(width = ConditionConnectorGapSize, height = 80.dp)) {
                    ConditionConnectorGap(connector = connector, isLandscape = false, onClick = {})
                }
            }
        }

        listOf(
            ConditionConnectorUiState.Start(openingParentheses = 2, isInError = false),
            ConditionConnectorUiState.Between(0, 0, AND, 0, isInError = false),
            ConditionConnectorUiState.Between(1, 1, OR, 1, isInError = false),
            ConditionConnectorUiState.End(closingParentheses = 0, isInError = false),
        ).forEach { connector ->
            Box(modifier = Modifier.size(width = 225.dp, height = ConditionConnectorGapSize)) {
                ConditionConnectorGap(connector = connector, isLandscape = true, onClick = {})
            }
        }
    }
}
