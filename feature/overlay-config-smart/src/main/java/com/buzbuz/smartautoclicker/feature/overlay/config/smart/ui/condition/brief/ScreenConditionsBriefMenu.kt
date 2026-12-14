/*
 * Copyright (C) 2024 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.brief

import android.content.res.Configuration
import android.graphics.Point

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.overlay.OverlayMenuButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.overlay.OverlayMenuButtonColumn
import com.buzbuz.smartautoclicker.core.common.designsystem.components.overlay.OverlayMenuSurface
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.navigation.navigator.getDebuggingNavigator
import com.buzbuz.smartautoclicker.core.common.navigation.navigator.getTutorialNavigator
import com.buzbuz.smartautoclicker.core.common.overlays.LocalOverlayMenuWindow
import com.buzbuz.smartautoclicker.core.common.overlays.OverlayMenuWindow
import com.buzbuz.smartautoclicker.core.common.overlays.composable.OverlayMenuMoveButton
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.MenuDefaultPosition
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.MenuDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.Tip
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.ui.composable.brief.ItemBriefGap
import com.buzbuz.smartautoclicker.core.ui.composable.brief.ItemBriefGaps
import com.buzbuz.smartautoclicker.core.ui.composable.brief.ItemBriefScreenOverlay
import com.buzbuz.smartautoclicker.core.ui.navigation.MoveToDialogDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ConditionConnectorUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ConditionExpressionUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.brief.BriefCardLandscapeSize
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.brief.BriefCardWidthPortrait
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.confirmation.pushDeleteConditionWithAssociatedActionsAlert
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.color.ColorConditionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.expression.connector.ConditionConnectorDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.expression.connector.ConditionConnectorGap
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.expression.connector.ConditionConnectorGapSize
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.expression.InvalidConditionExpressionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.item.conditionAlias
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.color.capture.ColorCaptureDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.image.CaptureDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.image.ImageConditionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.number.NumberConditionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.selection.ScreenConditionType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.selection.ConditionTypeSelectionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.text.TextConditionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.selection.TriggerConditionType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.broadcast.BroadcastReceivedConditionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.counter.CounterReachedConditionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.timer.TimerReachedConditionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.condition.ConditionCopyDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.listKey

/**
 * The screen conditions of the edited event, displayed one at a time over the screen. The event edition must be
 * started before pushing it.
 *
 * @param initialFocusedIndex the index of the condition displayed when the menu is opened.
 */
internal class ScreenConditionsBriefDestination(
    val initialFocusedIndex: Int,
) : MenuDestination, TutorialMonitoredDestination {
    override val menuPositionKey: String = "SmartScreenConditionsBrief"
    override val defaultMenuPosition: MenuDefaultPosition = MenuDefaultPosition.RightInLandscape
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.SCREEN_CONDITIONS_BRIEF_MENU
}

@Composable
internal fun ScreenConditionsBriefScreen(
    backStack: OverlayBackStack,
    viewModel: ScreenConditionsBriefViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var isBriefVisible by rememberSaveable { mutableStateOf(true) }

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it is ScreenConditionsBriefDestination } }

    ScreenConditionsBriefMenu(
        isBriefVisible = isBriefVisible,
        onBackClicked = dropUnlessResumed {
            val expression = viewModel.getExpression()
            if (viewModel.isExpressionValid() || expression == null) close()
            else backStack.push(
                InvalidConditionExpressionDestination(expression) {
                    viewModel.discardChanges()
                    close()
                }
            )
        },
        onAddClicked = dropUnlessResumed {
            backStack.pushScreenConditionTypeSelection(
                createColorCondition = { position, color -> viewModel.createColorCondition(context, position, color) },
                createNumberCondition = { viewModel.createNumberCondition(context) },
                createTextCondition = { viewModel.createTextCondition(context) },
                createTriggerCondition = { type -> viewModel.createTriggerCondition(context, type) },
                startConditionEdition = viewModel::startConditionEdition,
            )
        },
        onCopyClicked = dropUnlessResumed {
            backStack.pushConditionCopy(viewModel.getNewConditionInsertionIndex(), viewModel::startConditionEdition)
        },
        onToggleBriefVisibilityClicked = { isBriefVisible = !isBriefVisible },
        onHelpClicked = dropUnlessResumed { context.getTutorialNavigator().pushTip(backStack, Tip.SCREEN_CONDITION_BRIEF) },
    )

    val state = uiState ?: return
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    ItemBriefScreenOverlay(
        itemCount = state.conditions.size,
        focusedIndex = state.focusedIndex,
        emptyText = stringResource(R.string.brief_empty_image_conditions),
        itemKey = { index -> state.conditions[index].id.listKey },
        onFocusedIndexChanged = viewModel::setFocusedIndex,
        onMoveClicked = viewModel::moveCondition,
        onDeleteClicked = { index ->
            if (!viewModel.deleteCondition(index)) backStack.pushDeleteConditionWithAssociatedActionsAlert {
                viewModel.deleteCondition(index, force = true)
            }
        },
        onPlayClicked = { index ->
            viewModel.getTryInfo(index)?.let { (scenario, condition) ->
                context.getDebuggingNavigator().pushTryConditionMenu(backStack, scenario, condition) { threshold ->
                    viewModel.updateConditionThreshold(index, threshold)
                }
            }
        },
        onIndexClicked = { index ->
            backStack.push(
                MoveToDialogDestination(index, state.conditions.size) { to -> viewModel.moveCondition(index, to) }
            )
        },
        visible = isBriefVisible,
        isAutoHideEnabled = state.isAutoHideEnabled,
        isPlayEnabled = { index -> state.conditions.getOrNull(index)?.details is ScreenConditionBriefDetails.Screen },
        landscapeItemSize = BriefCardLandscapeSize,
        portraitItemWidth = BriefCardWidthPortrait,
        gaps = state.expression?.let { expression ->
            ItemBriefGaps(size = ConditionConnectorGapSize) { gap ->
                expression.connectorAt(gap)?.let { connector ->
                    ConditionConnectorGap(
                        connector = connector,
                        isLandscape = isLandscape,
                        onClick = dropUnlessResumed { backStack.pushConditionConnector(connector, viewModel) },
                        pillModifier =
                            if (connector is ConditionConnectorUiState.Between && connector.index == 0)
                                Modifier.tutorialMonitored(MonitoredViewType.CONDITIONS_BRIEF_FIRST_OPERATOR)
                            else Modifier,
                    )
                }
            }
        },
        movePreviousButtonModifier = Modifier.tutorialMonitored(MonitoredViewType.CONDITIONS_BRIEF_MOVE_PREVIOUS),
        visualization = {
            state.visualization?.let { visualization ->
                ScreenConditionBriefCanvas(visualization = visualization, bitmapProvider = viewModel::getConditionBitmap)
            }
        },
        itemContent = { index ->
            ScreenConditionBriefCard(
                item = state.conditions[index],
                onClick = dropUnlessResumed {
                    viewModel.getCondition(index)?.let { condition ->
                        backStack.pushConditionConfig(condition, viewModel::startConditionEdition)
                    }
                },
                modifier =
                    if (index == 0) Modifier.tutorialMonitored(MonitoredViewType.CONDITIONS_BRIEF_FIRST_ITEM)
                    else Modifier,
                alias = conditionAlias(index),
            )
        },
    )
}

private fun ConditionExpressionUiState.connectorAt(gap: ItemBriefGap): ConditionConnectorUiState? =
    when (gap) {
        ItemBriefGap.Start -> connectors.firstOrNull() as? ConditionConnectorUiState.Start
        is ItemBriefGap.Between -> connectors.firstOrNull { connector ->
            connector is ConditionConnectorUiState.Between && connector.index == gap.previousIndex
        }
        ItemBriefGap.End -> connectors.lastOrNull() as? ConditionConnectorUiState.End
    }

/** Push the edition of a [connector] of the conditions expression, applying its changes to the edited conditions. */
private fun OverlayBackStack.pushConditionConnector(
    connector: ConditionConnectorUiState,
    viewModel: ScreenConditionsBriefViewModel,
) {
    push(
        ConditionConnectorDestination(
            connector = connector,
            conditionNames = viewModel.getConditionNames(),
            onConnectorChanged = { closing, operator, opening ->
                when (connector) {
                    is ConditionConnectorUiState.Start -> viewModel.setStartParentheses(opening)
                    is ConditionConnectorUiState.Between ->
                        viewModel.setConnector(connector.index, closing, operator, opening)
                    is ConditionConnectorUiState.End -> viewModel.setEndParentheses(closing)
                }
            },
        )
    )
}

/**
 * @param createColorCondition creates the condition for the color selected on the screen.
 * @param createNumberCondition creates a number condition with the default values.
 * @param createTextCondition creates a text condition with the default values.
 * @param createTriggerCondition creates a trigger condition of the selected type with the default values.
 * @param startConditionEdition starts the edition of the created condition, before its configuration.
 */
private fun OverlayBackStack.pushScreenConditionTypeSelection(
    createColorCondition: (position: Point, color: Int) -> ScreenCondition.Color,
    createNumberCondition: () -> ScreenCondition.Number,
    createTextCondition: () -> ScreenCondition.Text,
    createTriggerCondition: (TriggerConditionType) -> TriggerCondition,
    startConditionEdition: (Condition) -> Unit,
) {
    val onConditionCreated: (Condition) -> Unit = { condition ->
        pushConditionConfig(condition, startConditionEdition)
    }

    push(
        ConditionTypeSelectionDestination(
            onTypeSelected = { type ->
                when (type) {
                    ScreenConditionType.COLOR -> push(
                        ColorCaptureDestination { position, color ->
                            onConditionCreated(createColorCondition(position, color))
                        }
                    )
                    ScreenConditionType.IMAGE -> push(CaptureDestination(onConditionCreated = onConditionCreated))
                    ScreenConditionType.NUMBER -> onConditionCreated(createNumberCondition())
                    ScreenConditionType.TEXT -> onConditionCreated(createTextCondition())
                    is TriggerConditionType -> onConditionCreated(createTriggerCondition(type))
                }
            },
        )
    )
}

/**
 * Start the edition of [condition], and push the dialog configuring it, hiding this menu. The dialog ends the edition.
 *
 * @param startConditionEdition starts the edition of the condition.
 */
private fun OverlayBackStack.pushConditionConfig(
    condition: Condition,
    startConditionEdition: (Condition) -> Unit,
) {
    startConditionEdition(condition)

    when (condition) {
        is ScreenCondition.Image -> push(ImageConditionDestination)
        is ScreenCondition.Color -> push(ColorConditionDestination)
        is ScreenCondition.Number -> push(NumberConditionDestination)
        is ScreenCondition.Text -> push(TextConditionDestination)
        is TriggerCondition.OnBroadcastReceived -> push(BroadcastReceivedConditionDestination)
        is TriggerCondition.OnCounterCountReached -> push(CounterReachedConditionDestination)
        is TriggerCondition.OnTimerReached -> push(TimerReachedConditionDestination)
    }
}

/**
 * Push the screen conditions copy, and open the configuration of the copied condition if there is a single one.
 *
 * @param insertionIndex the index of the first copy in the event conditions, null to add them at the end.
 */
private fun OverlayBackStack.pushConditionCopy(insertionIndex: Int?, startConditionEdition: (Condition) -> Unit) {
    push(
        ConditionCopyDestination(insertionIndex) { copiedConditions ->
            (copiedConditions.singleOrNull() as? ScreenCondition)?.let { condition ->
                pushConditionConfig(condition, startConditionEdition)
            }
        }
    )
}

@Composable
internal fun ScreenConditionsBriefMenu(
    isBriefVisible: Boolean,
    onBackClicked: () -> Unit,
    onAddClicked: () -> Unit,
    onCopyClicked: () -> Unit,
    onToggleBriefVisibilityClicked: () -> Unit,
    onHelpClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OverlayMenuSurface(modifier = modifier) {
        OverlayMenuButtonColumn {
            OverlayMenuButton(
                icon = R.drawable.ds_ic_back,
                contentDescription = stringResource(R.string.content_desc_go_back),
                modifier = Modifier.tutorialMonitored(MonitoredViewType.CONDITIONS_BRIEF_MENU_BUTTON_SAVE),
                onClick = onBackClicked,
            )
            OverlayMenuButton(
                icon = R.drawable.ds_ic_add,
                contentDescription = stringResource(R.string.content_desc_add_button),
                modifier = Modifier.tutorialMonitored(MonitoredViewType.CONDITIONS_BRIEF_MENU_BUTTON_CREATE),
                onClick = onAddClicked,
            )
            OverlayMenuButton(
                icon = R.drawable.ds_ic_copy_small,
                contentDescription = stringResource(R.string.content_desc_copy_button),
                onClick = onCopyClicked,
            )
            OverlayMenuButton(
                icon = if (isBriefVisible) R.drawable.ds_ic_visible_on else R.drawable.ds_ic_visible_off,
                contentDescription = stringResource(R.string.content_desc_toggle_overlay_visibility),
                onClick = onToggleBriefVisibilityClicked,
            )
            OverlayMenuButton(
                icon = R.drawable.ds_ic_help,
                contentDescription = stringResource(R.string.content_desc_help),
                onClick = onHelpClicked,
            )
            OverlayMenuMoveButton(
                icon = R.drawable.ds_ic_move,
                contentDescription = stringResource(R.string.content_desc_move_menu),
            )
        }
    }
}


@ComponentPreviews
@Composable
private fun ScreenConditionsBriefMenuPreview() {
    val previewWindow = object : OverlayMenuWindow {
        override fun moveBy(dx: Int, dy: Int) = Unit
        override val isPositionLocked: Boolean = false
    }

    KlickrTheme(dynamicColor = false) {
        CompositionLocalProvider(LocalOverlayMenuWindow provides previewWindow) {
            ScreenConditionsBriefMenu(
                isBriefVisible = true,
                onBackClicked = {},
                onAddClicked = {},
                onCopyClicked = {},
                onToggleBriefVisibilityClicked = {},
                onHelpClicked = {},
            )
        }
    }
}
