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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.OR
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ConditionConnectorUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.expression.conditionOperatorText

/**
 * A connector of the conditions expression displayed as plain text in a conditions list, stacked like the pills of the
 * brief panel but without their colors. In the error color when the connector is in error.
 */
@Composable
internal fun ConditionConnectorText(
    connector: ConditionConnectorUiState,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val color =
        if (connector.isInError) MaterialTheme.colorScheme.error
        else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier.height(height),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
    ) {
        when (connector) {
            is ConditionConnectorUiState.Start ->
                Text(text = parenthesesText('(', connector.openingParentheses), color = color, style = PillTextStyle)

            is ConditionConnectorUiState.End ->
                Text(text = parenthesesText(')', connector.closingParentheses), color = color, style = PillTextStyle)

            is ConditionConnectorUiState.Between -> {
                if (connector.closingParentheses > 0) Text(
                    text = parenthesesText(')', connector.closingParentheses),
                    color = color,
                    style = StackedParenthesesTextStyle,
                )
                Text(text = conditionOperatorText(connector.operator), color = color, style = PillTextStyle)
                if (connector.openingParentheses > 0) Text(
                    text = parenthesesText('(', connector.openingParentheses),
                    color = color,
                    style = StackedParenthesesTextStyle,
                )
            }
        }
    }
}

/** @return true if the connector has something to display: always between conditions, only parentheses at the edges. */
internal val ConditionConnectorUiState.hasText: Boolean
    get() = when (this) {
        is ConditionConnectorUiState.Start -> openingParentheses > 0
        is ConditionConnectorUiState.Between -> true
        is ConditionConnectorUiState.End -> closingParentheses > 0
    }

@ComponentPreviews
@Composable
private fun ConditionConnectorTextPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Row(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            ) {
                listOf(
                    ConditionConnectorUiState.Start(openingParentheses = 2, isInError = false),
                    ConditionConnectorUiState.Between(0, 0, AND, 0, isInError = false),
                    ConditionConnectorUiState.Between(1, 2, OR, 1, isInError = false),
                    ConditionConnectorUiState.Between(2, 5, AND, 3, isInError = true),
                    ConditionConnectorUiState.End(closingParentheses = 1, isInError = false),
                ).forEach { connector ->
                    ConditionConnectorText(connector = connector, height = 100.dp)
                }
            }
        }
    }
}
