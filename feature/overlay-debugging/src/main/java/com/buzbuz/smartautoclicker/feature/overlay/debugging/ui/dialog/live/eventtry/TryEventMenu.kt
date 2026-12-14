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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.live.eventtry

import android.graphics.Rect
import android.view.KeyEvent
import androidx.annotation.DrawableRes

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.base.isStopScenarioKey
import com.buzbuz.smartautoclicker.core.common.designsystem.components.overlay.OverlayMenuButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.overlay.OverlayMenuButtonColumn
import com.buzbuz.smartautoclicker.core.common.designsystem.components.overlay.OverlayMenuSurface
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.LocalOverlayMenuWindow
import com.buzbuz.smartautoclicker.core.common.overlays.OverlayMenuWindow
import com.buzbuz.smartautoclicker.core.common.overlays.composable.OverlayKeyEventHandler
import com.buzbuz.smartautoclicker.core.common.overlays.composable.OverlayMenuMoveButton
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.MenuDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.feature.overlay.debugging.R
import com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.live.DetectionResultsScreenOverlay
import com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.live.uistate.EventResultUiState
import com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.live.uistate.ScreenConditionResultUiState
import com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.live.uistate.TryEventActionsItem

/**
 * Tries [event] on the current screen, displaying the results of each of its processing until the menu is closed.
 *
 * @param scenario the scenario of the [event], providing its counters.
 */
internal class TryEventDestination(
    val scenario: Scenario,
    val event: Event,
) : MenuDestination {
    override val menuPositionKey: String = "DebugTryEvent"
}

@Composable
internal fun TryEventScreen(
    backStack: OverlayBackStack,
    destination: TryEventDestination,
    viewModel: TryEventViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val close: () -> Unit = {
        viewModel.stopTry()
        backStack.popUpTo(inclusive = true) { it === destination }
    }

    OverlayKeyEventHandler { event ->
        if (event.action == KeyEvent.ACTION_DOWN && event.isStopScenarioKey()) {
            close()
            true
        } else false
    }

    TryEventMenu(
        uiState = uiState,
        onBackClicked = dropUnlessResumed(block = close),
        onToggleOverlayVisibilityClicked = viewModel::toggleOverlayVisibility,
    )

    DetectionResultsScreenOverlay(
        results = uiState.result?.detectionResults.orEmpty(),
        visible = uiState.isOverlayVisible,
    )
}

@Composable
internal fun TryEventMenu(
    uiState: TryEventUiState,
    onBackClicked: () -> Unit,
    onToggleOverlayVisibilityClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OverlayMenuSurface(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OverlayMenuButtonColumn {
                OverlayMenuButton(
                    icon = R.drawable.ds_ic_back,
                    contentDescription = stringResource(R.string.content_desc_go_back),
                    onClick = onBackClicked,
                )
                OverlayMenuButton(
                    icon = if (uiState.isOverlayVisible) R.drawable.ds_ic_visible_on else R.drawable.ds_ic_visible_off,
                    contentDescription = stringResource(R.string.content_desc_toggle_overlay_visibility),
                    onClick = onToggleOverlayVisibilityClicked,
                )
                OverlayMenuMoveButton(
                    icon = R.drawable.ds_ic_move,
                    contentDescription = stringResource(R.string.content_desc_move_menu),
                )
            }

            TryEventResultPanel(result = uiState.result)
        }
    }
}

/** @param result the result to display, null to display an empty panel. */
@Composable
private fun TryEventResultPanel(result: EventResultUiState?) {
    Row(modifier = Modifier.width(PANEL_WIDTH).height(PANEL_HEIGHT).padding(vertical = KlickrTheme.spacing.s)) {
        VerticalDivider(color = KlickrTheme.overlay.viewPrimary)

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.SpaceBetween) {
            DebugLine(
                iconRes = result?.eventIcon,
                text = result?.eventName.orEmpty(),
                modifier = Modifier.fillMaxWidth().weight(1f),
            )

            HorizontalDivider(color = KlickrTheme.overlay.viewPrimary)
            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                DebugLine(
                    iconRes = null,
                    text = result?.eventConditionExpression.orEmpty(),
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                VerticalDivider(color = KlickrTheme.overlay.viewPrimary)
                DebugLine(
                    iconRes = result?.let { R.drawable.ic_duration },
                    text = result?.eventDuration.orEmpty(),
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }

            HorizontalDivider(color = KlickrTheme.overlay.viewPrimary)
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = KlickrTheme.spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                result?.actions?.forEach { action -> ActionIcon(action.icon) }
            }
        }
    }
}

@Composable
private fun DebugLine(
    @DrawableRes iconRes: Int?,
    text: String,
    modifier: Modifier = Modifier,
) {
    val color = KlickrTheme.overlay.menuContent

    Row(
        modifier = modifier.padding(horizontal = KlickrTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (iconRes != null) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = null,
                colorFilter = ColorFilter.tint(color),
                modifier = Modifier.size(LINE_ICON_SIZE),
            )
            Spacer(Modifier.width(KlickrTheme.spacing.xs))
        }

        BasicText(
            text = text,
            style = KlickrTheme.overlay.debugText.copy(color = color),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ActionIcon(@DrawableRes iconRes: Int) {
    Image(
        painter = painterResource(iconRes),
        contentDescription = null,
        colorFilter = ColorFilter.tint(KlickrTheme.overlay.viewPrimary),
        modifier = Modifier
            .padding(horizontal = KlickrTheme.spacing.xs)
            .size(ACTION_ICON_SIZE),
    )
}

private val PANEL_WIDTH = 200.dp
private val PANEL_HEIGHT = 140.dp
private val LINE_ICON_SIZE = 18.dp
private val ACTION_ICON_SIZE = 24.dp

@ComponentPreviews
@Composable
private fun TryEventMenuPreview() {
    val previewWindow = object : OverlayMenuWindow {
        override fun moveBy(dx: Int, dy: Int) = Unit
        override val isPositionLocked: Boolean = false
    }

    KlickrTheme(dynamicColor = false) {
        CompositionLocalProvider(LocalOverlayMenuWindow provides previewWindow) {
            TryEventMenu(
                uiState = TryEventUiState(
                    result = EventResultUiState(
                        eventIcon = R.drawable.ic_condition,
                        eventName = "Collect the daily reward",
                        eventFulfilled = true,
                        eventConditionExpression = "Reward AND Popup",
                        eventDuration = "142ms",
                        actions = listOf(TryEventActionsItem(R.drawable.ic_action_click), TryEventActionsItem(R.drawable.ic_action_pause)),
                        detectionResults = listOf(
                            ScreenConditionResultUiState(positive = true, coordinates = Rect(), confidenceRate = 0.98),
                        ),
                    ),
                ),
                onBackClicked = {},
                onToggleOverlayVisibilityClicked = {},
            )
        }
    }
}
