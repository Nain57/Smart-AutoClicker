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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.dropUnlessResumed
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.item.EventActionCard

@Composable
internal fun EventActionsCard(
    actions: List<EventChildUiItem>,
    onActionsClicked: () -> Unit,
    onActionClicked: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    EventSectionCard(
        title = stringResource(R.string.menu_item_title_actions),
        color = KlickrTheme.colors.eventActions,
        modifier = modifier,
    ) {
        val actionsModifier = Modifier.tutorialMonitored(MonitoredViewType.EVENT_DIALOG_FIELD_ACTIONS)

        if (actions.isEmpty()) EmptyChildrenField(
            title = stringResource(R.string.message_empty_action_list_title),
            description = stringResource(R.string.message_empty_action_list_desc),
            onClick = onActionsClicked,
            modifier = actionsModifier,
        )
        else ChildrenRow(onClick = onActionsClicked, modifier = actionsModifier) {
            itemsIndexed(actions) { index, item ->
                EventActionCard(item = item, onClick = dropUnlessResumed { onActionClicked(index) })
            }
        }
    }
}

@ComponentPreviews
@Composable
private fun EventActionsCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            ) {
                EventActionsCard(
                    actions = listOf(
                        EventChildUiItem(icon = R.drawable.ic_action_click, name = "Click on reward", isInError = false),
                        EventChildUiItem(icon = R.drawable.ic_action_pause, name = "Wait", isInError = true),
                    ),
                    onActionsClicked = {},
                    onActionClicked = {},
                )
                EventActionsCard(
                    actions = emptyList(),
                    onActionsClicked = {},
                    onActionClicked = {},
                )
            }
        }
    }
}