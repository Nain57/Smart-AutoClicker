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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.SegmentedButtonItem
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.TimeUnitDropdownItem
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
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.item.ScreenConditionCard
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.item.ScreenConditionCardSize
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.item.previewScreenConditionItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionVisualization
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.item.EventActionCard
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.listKey


@Composable
internal fun EventConditionsCard(
    uiState: EventDialogUiState,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    onConditionsClicked: () -> Unit,
    onScreenConditionClicked: (index: Int) -> Unit,
    onConditionOperatorChanged: (operator: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    EventSectionCard(
        title = stringResource(R.string.menu_item_title_conditions),
        color = R.color.event_conditions_color,
        modifier = modifier,
    ) {
        val conditionsModifier = Modifier.tutorialMonitored(MonitoredViewType.EVENT_DIALOG_FIELD_CONDITIONS)
        when (uiState) {
            is EventDialogUiState.Screen ->
                if (uiState.conditions.isEmpty()) EmptyChildrenField(
                    title = stringResource(R.string.message_empty_screen_condition_list_title),
                    description = stringResource(R.string.message_empty_screen_condition_list_desc),
                    onClick = onConditionsClicked,
                    modifier = conditionsModifier,
                )
                else ChildrenRow(onClick = onConditionsClicked, modifier = conditionsModifier) {
                    itemsIndexed(uiState.conditions, key = { _, item -> item.id.listKey }) { index, item ->
                        ScreenConditionCard(
                            item = item,
                            bitmapProvider = bitmapProvider,
                            onClick = dropUnlessResumed { onScreenConditionClicked(index) },
                            modifier = Modifier.size(ScreenConditionCardSize),
                        )
                    }
                }

            is EventDialogUiState.Trigger ->
                if (uiState.conditions.isEmpty()) EmptyChildrenField(
                    title = stringResource(R.string.message_empty_trigger_condition_list_title),
                    description = stringResource(R.string.message_empty_trigger_condition_list_desc),
                    onClick = onConditionsClicked,
                    modifier = conditionsModifier,
                )
                else ChildrenRow(onClick = onConditionsClicked, modifier = conditionsModifier) {
                    items(uiState.conditions) { item -> EventActionCard(item = item, onClick = onConditionsClicked) }
                }
        }

        HorizontalFieldDivider()

        val operatorIndex = if (uiState.conditionOperator == AND) 0 else 1
        SegmentedButtonsField(
            title = stringResource(R.string.field_operator_title),
            items = listOf(
                SegmentedButtonItem(text = stringResource(R.string.condition_operator_and)),
                SegmentedButtonItem(text = stringResource(R.string.condition_operator_or)),
            ),
            selectedIndex = operatorIndex,
            onSelectionChange = { index -> if (index != null) onConditionOperatorChanged(index.toConditionOperator()) },
            description = FieldDescription.Stable(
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
                    uiState = EventDialogUiState.Screen(
                        canBeSaved = true,
                        name = "Collect the daily reward",
                        nameError = false,
                        enabledOnStart = true,
                        conditionOperator = AND,
                        actions = emptyList(),
                        conditions = listOf(
                            previewScreenConditionItem(
                                name = "Red pixel",
                                visualization = ScreenConditionVisualization.Color(Color.RED),
                                isInError = false,
                            ),
                            previewScreenConditionItem(
                                name = "Victory",
                                visualization = ScreenConditionVisualization.Text("Victory"),
                                isInError = true,
                            ),
                        ),
                        keepDetecting = false,
                        cooldown = CooldownUiState(isEnabled = false, value = "0", unit = TimeUnitDropdownItem.Seconds),
                        canTryEvent = true,
                    ),
                    bitmapProvider = { null },
                    onConditionsClicked = {},
                    onScreenConditionClicked = {},
                    onConditionOperatorChanged = {},
                )
                EventConditionsCard(
                    uiState = EventDialogUiState.Trigger(
                        canBeSaved = false,
                        name = "On timer",
                        nameError = false,
                        enabledOnStart = true,
                        conditionOperator = OR,
                        actions = emptyList(),
                        conditions = emptyList(),
                    ),
                    bitmapProvider = { null },
                    onConditionsClicked = {},
                    onScreenConditionClicked = {},
                    onConditionOperatorChanged = {},
                )
            }
        }
    }
}