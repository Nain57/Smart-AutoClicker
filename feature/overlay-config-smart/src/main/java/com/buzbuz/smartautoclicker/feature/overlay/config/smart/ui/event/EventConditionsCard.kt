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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.event

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.ConditionOperator
import com.buzbuz.smartautoclicker.core.domain.model.OR
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ConditionConnectorUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.expression.ConditionExpressionText
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.expression.connector.ConditionConnectorText
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.expression.connector.hasText
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.item.ScreenConditionCard
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.item.conditionAlias
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.item.ScreenConditionCardSize
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.item.previewScreenConditionItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionVisualization
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.TriggerConditionUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.item.TriggerConditionCard
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.listKey


@Composable
internal fun EventConditionsCard(
    uiState: EventDialogUiState,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    onConditionsClicked: () -> Unit,
    onConditionClicked: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    EventSectionCard(
        title = stringResource(R.string.menu_item_title_conditions),
        color = R.color.event_conditions_color,
        modifier = modifier,
    ) {
        val conditionsModifier = Modifier.tutorialMonitored(MonitoredViewType.EVENT_DIALOG_FIELD_CONDITIONS)
        if (uiState.conditions.isEmpty()) EmptyChildrenField(
            title = stringResource(R.string.message_empty_trigger_condition_list_title),
            description = stringResource(R.string.message_empty_trigger_condition_list_desc),
            onClick = onConditionsClicked,
            modifier = conditionsModifier,
        )
        else ChildrenRow(onClick = onConditionsClicked, modifier = conditionsModifier) {
            val connectors = uiState.conditionExpression?.connectors.orEmpty()
            fun connectorItem(connector: ConditionConnectorUiState?, key: String) {
                if (connector == null || !connector.hasText) return
                item(key = key) { ConditionConnectorText(connector = connector, height = ScreenConditionCardSize) }
            }

            connectorItem(connectors.firstOrNull() as? ConditionConnectorUiState.Start, START_CONNECTOR_KEY)
            uiState.conditions.forEachIndexed { index, condition ->
                conditionItem(condition, index, bitmapProvider, onConditionClicked)
                connectorItem(
                    connector = connectors.getOrNull(index + 1),
                    key = if (index == uiState.conditions.lastIndex) END_CONNECTOR_KEY else "$BETWEEN_CONNECTOR_KEY$index",
                )
            }
        }

        val expression = uiState.conditionExpression
        if (expression != null && uiState.conditions.size > 1) ConditionExpressionText(
            expression = expression,
            modifier = Modifier.padding(bottom = KlickrTheme.spacing.xs),
            conditionText = { index, _ -> conditionAlias(index) },
        )
    }
}

private fun LazyListScope.conditionItem(
    condition: EventConditionUiItem,
    index: Int,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    onConditionClicked: (index: Int) -> Unit,
) {
    item(key = condition.id.listKey) {
        val onClick = dropUnlessResumed { onConditionClicked(index) }
        when (condition) {
            is EventConditionUiItem.Screen -> ScreenConditionCard(
                item = condition.item,
                bitmapProvider = bitmapProvider,
                onClick = onClick,
                modifier = Modifier.size(ScreenConditionCardSize),
                alias = conditionAlias(index),
            )

            is EventConditionUiItem.Trigger -> TriggerConditionCard(
                item = condition.item,
                onClick = onClick,
                modifier = Modifier.size(ScreenConditionCardSize),
                alias = conditionAlias(index),
            )
        }
    }
}

@ConditionOperator
private fun Int.toConditionOperator(): Int =
    if (this == 0) AND else OR

private const val START_CONNECTOR_KEY = "connectorStart"
private const val BETWEEN_CONNECTOR_KEY = "connectorBetween"
private const val END_CONNECTOR_KEY = "connectorEnd"

private val EventConditionUiItem.id: Identifier
    get() = when (this) {
        is EventConditionUiItem.Screen -> item.id
        is EventConditionUiItem.Trigger -> item.id
    }

@ComponentPreviews
@Composable
private fun EventConditionsCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            ) {
                EventConditionsCard(
                    uiState = previewEventDialogUiState(
                        conditions = listOf(
                            EventConditionUiItem.Screen(
                                previewScreenConditionItem(
                                    name = "Red pixel",
                                    visualization = ScreenConditionVisualization.Color(Color.RED),
                                    isInError = false,
                                ),
                            ),
                            EventConditionUiItem.Trigger(
                                TriggerConditionUiItem(
                                    id = Identifier(id = 10L),
                                    name = "Every 10s",
                                    description = "10 s",
                                    icon = R.drawable.ic_condition_timer_reached,
                                    isInError = true,
                                ),
                            ),
                        ),
                    ),
                    bitmapProvider = { null },
                    onConditionsClicked = {},
                    onConditionClicked = {},
                )
                EventConditionsCard(
                    uiState = previewEventDialogUiState(conditions = emptyList(), conditionOperator = null),
                    bitmapProvider = { null },
                    onConditionsClicked = {},
                    onConditionClicked = {},
                )
            }
        }
    }
}