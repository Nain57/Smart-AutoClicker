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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.SegmentedButtonItem
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SegmentedButtonsField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.ConditionOperator
import com.buzbuz.smartautoclicker.core.domain.model.OR
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ConditionExpressionUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.expression.ConditionExpressionText
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.item.ScreenConditionCard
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
    onConditionOperatorChanged: (operator: Int) -> Unit,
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
            itemsIndexed(uiState.conditions, key = { _, condition -> condition.id.listKey }) { index, condition ->
                val onClick = dropUnlessResumed { onConditionClicked(index) }
                when (condition) {
                    is EventConditionUiItem.Screen -> ScreenConditionCard(
                        item = condition.item,
                        bitmapProvider = bitmapProvider,
                        onClick = onClick,
                        modifier = Modifier.size(ScreenConditionCardSize),
                    )

                    is EventConditionUiItem.Trigger -> TriggerConditionCard(
                        item = condition.item,
                        onClick = onClick,
                        modifier = Modifier.size(ScreenConditionCardSize),
                    )
                }
            }
        }

        val expression = uiState.conditionExpression
        if (expression != null && (uiState.conditions.size > 1 || !expression.isValid)) {
            HorizontalFieldDivider()
            ConditionExpressionField(expression = expression)
        }

        HorizontalFieldDivider()

        val operatorIndex = when (uiState.conditionOperator) {
            AND -> 0
            OR -> 1
            else -> null
        }
        SegmentedButtonsField(
            title = stringResource(R.string.field_operator_title),
            items = listOf(
                SegmentedButtonItem(text = stringResource(R.string.condition_operator_and)),
                SegmentedButtonItem(text = stringResource(R.string.condition_operator_or)),
            ),
            selectedIndex = operatorIndex,
            onSelectionChange = { index -> if (index != null) onConditionOperatorChanged(index.toConditionOperator()) },
            description =
                if (operatorIndex == null) FieldDescription.Single(stringResource(R.string.field_operator_desc_mixed))
                else FieldDescription.Stable(
                    texts = listOf(
                        stringResource(R.string.field_operator_desc_and),
                        stringResource(R.string.field_operator_desc_or),
                    ),
                    selectedIndex = operatorIndex,
                ),
            itemModifier = { index ->
                Modifier.tutorialMonitored(
                    if (index == 0) MonitoredViewType.EVENT_DIALOG_FIELD_OPERATOR_ITEM_AND
                    else MonitoredViewType.EVENT_DIALOG_FIELD_OPERATOR_ITEM_OR
                )
            },
        )
    }
}

@ConditionOperator
private fun Int.toConditionOperator(): Int =
    if (this == 0) AND else OR

/** The expression combining the conditions, with the reason why it is invalid if it isn't. */
@Composable
private fun ConditionExpressionField(expression: ConditionExpressionUiState, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.m),
        verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs),
    ) {
        Text(
            text = stringResource(R.string.field_condition_expression_title),
            style = MaterialTheme.typography.titleSmall,
        )
        ConditionExpressionText(expression = expression)
    }
}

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
                    onConditionOperatorChanged = {},
                )
                EventConditionsCard(
                    uiState = previewEventDialogUiState(conditions = emptyList(), conditionOperator = null),
                    bitmapProvider = { null },
                    onConditionsClicked = {},
                    onConditionClicked = {},
                    onConditionOperatorChanged = {},
                )
            }
        }
    }
}