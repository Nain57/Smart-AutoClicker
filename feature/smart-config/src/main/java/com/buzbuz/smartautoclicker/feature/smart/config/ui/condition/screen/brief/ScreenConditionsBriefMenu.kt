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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.screen.brief

import android.graphics.Point
import android.util.Log

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import com.buzbuz.smartautoclicker.core.common.overlays.compose.LocalOverlayMenuWindow
import com.buzbuz.smartautoclicker.core.common.overlays.compose.OverlayMenuWindow
import com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.OverlayMenuMoveButton
import com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.brief.ItemBriefScreenOverlay
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.MenuDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.feature.smart.config.R
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.brief.BriefCardLandscapeSize
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.confirmation.pushDeleteConditionWithAssociatedActionsAlert
import com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.screen.color.ColorConditionDestination
import com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.screen.color.capture.ColorCaptureDestination
import com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.screen.image.CaptureDestination
import com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.screen.image.ImageConditionDestination
import com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.screen.number.NumberConditionDestination
import com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.screen.selection.ScreenConditionType
import com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.screen.selection.ScreenConditionTypeSelectionDestination
import com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.screen.text.TextConditionDestination
import com.buzbuz.smartautoclicker.feature.smart.config.ui.copy.condition.ConditionCopyDestination
import com.buzbuz.smartautoclicker.feature.smart.config.ui.scenario.listKey

/**
 * The screen conditions of the edited event, displayed one at a time over the screen. The event edition must be
 * started before pushing it.
 *
 * @param initialFocusedIndex the index of the condition displayed when the menu is opened.
 */
internal class ScreenConditionsBriefDestination(val initialFocusedIndex: Int) : MenuDestination

@Composable
internal fun ScreenConditionsBriefScreen(
    backStack: OverlayBackStack,
    viewModel: ScreenConditionsBriefViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var isBriefVisible by rememberSaveable { mutableStateOf(true) }

    ScreenConditionsBriefMenu(
        isBriefVisible = isBriefVisible,
        onBackClicked = dropUnlessResumed {
            backStack.popUpTo(inclusive = true) { it is ScreenConditionsBriefDestination }
        },
        onAddClicked = dropUnlessResumed {
            backStack.pushScreenConditionTypeSelection(
                createColorCondition = { position, color -> viewModel.createColorCondition(context, position, color) },
                createNumberCondition = { viewModel.createNumberCondition(context) },
                createTextCondition = { viewModel.createTextCondition(context) },
                startConditionEdition = viewModel::startConditionEdition,
            )
        },
        onCopyClicked = dropUnlessResumed { backStack.pushScreenConditionCopy(viewModel::startConditionEdition) },
        onToggleBriefVisibilityClicked = { isBriefVisible = !isBriefVisible },
        onHelpClicked = dropUnlessResumed(block = ::onHelpClicked),
    )

    val state = uiState ?: return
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
            viewModel.getTryInfo(index)?.let { tryInfo ->
                onTryConditionClicked(tryInfo) { threshold -> viewModel.updateConditionThreshold(index, threshold) }
            }
        },
        onIndexClicked = { index -> onMoveConditionToClicked(index, state.conditions.size) },
        visible = isBriefVisible,
        isAutoHideEnabled = state.isAutoHideEnabled,
        landscapeItemSize = BriefCardLandscapeSize,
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
                        backStack.pushScreenConditionConfig(condition, viewModel::startConditionEdition)
                    }
                },
                modifier =
                    if (index == 0) Modifier.tutorialMonitored(MonitoredViewType.CONDITIONS_BRIEF_FIRST_ITEM)
                    else Modifier,
            )
        },
    )
}

/**
 * @param createColorCondition creates the condition for the color selected on the screen.
 * @param createNumberCondition creates a number condition with the default values.
 * @param createTextCondition creates a text condition with the default values.
 * @param startConditionEdition starts the edition of the created condition, before its configuration.
 */
private fun OverlayBackStack.pushScreenConditionTypeSelection(
    createColorCondition: (position: Point, color: Int) -> ScreenCondition.Color,
    createNumberCondition: () -> ScreenCondition.Number,
    createTextCondition: () -> ScreenCondition.Text,
    startConditionEdition: (ScreenCondition) -> Unit,
) {
    val onConditionCreated: (ScreenCondition) -> Unit = { condition ->
        pushScreenConditionConfig(condition, startConditionEdition)
    }

    push(
        ScreenConditionTypeSelectionDestination { type ->
            when (type) {
                ScreenConditionType.COLOR -> push(
                    ColorCaptureDestination { position, color ->
                        onConditionCreated(createColorCondition(position, color))
                    }
                )
                ScreenConditionType.IMAGE -> push(CaptureDestination(onConditionCreated = onConditionCreated))
                ScreenConditionType.NUMBER -> onConditionCreated(createNumberCondition())
                ScreenConditionType.TEXT -> onConditionCreated(createTextCondition())
            }
        }
    )
}

/**
 * Start the edition of [condition], and push the dialog configuring it, hiding this menu. The dialog ends the edition.
 *
 * @param startConditionEdition starts the edition of the condition.
 */
private fun OverlayBackStack.pushScreenConditionConfig(
    condition: ScreenCondition,
    startConditionEdition: (ScreenCondition) -> Unit,
) {
    when (condition) {
        is ScreenCondition.Image -> {
            startConditionEdition(condition)
            push(ImageConditionDestination)
        }
        is ScreenCondition.Color -> {
            startConditionEdition(condition)
            push(ColorConditionDestination)
        }
        is ScreenCondition.Number -> {
            startConditionEdition(condition)
            push(NumberConditionDestination)
        }
        is ScreenCondition.Text -> {
            startConditionEdition(condition)
            push(TextConditionDestination)
        }
    }
}

/** Push the screen conditions copy, and open the configuration of the copied condition if there is a single one. */
private fun OverlayBackStack.pushScreenConditionCopy(startConditionEdition: (ScreenCondition) -> Unit) {
    push(
        ConditionCopyDestination(requestTriggerConditions = false) { copiedConditions ->
            (copiedConditions.singleOrNull() as? ScreenCondition)?.let { condition ->
                pushScreenConditionConfig(condition, startConditionEdition)
            }
        }
    )
}

// TODO: MoveToDialog not migrated to the Compose overlays yet. Push it with the index + 1 as default value, and move
//  the condition with ScreenConditionsBriefViewModel.moveCondition once a new position is selected.
private fun onMoveConditionToClicked(index: Int, itemCount: Int) {
    Log.w(TAG, "Moving a screen condition to a position is not available yet, index $index/$itemCount")
}

// TODO: TryElementOverlayMenu of smart-debugging not migrated to the Compose overlays yet. Show it with
//  DebuggingNavigator.showTryConditionOverlayMenu, giving it onNewThresholdSelected.
private fun onTryConditionClicked(tryInfo: Pair<Scenario, ScreenCondition>, onNewThresholdSelected: (Int) -> Unit) {
    Log.w(TAG, "Screen condition try is not available yet for ${tryInfo.second.id} $onNewThresholdSelected")
}

// TODO: The tutorial slideshows are not migrated to the Compose overlays yet. Show the Tip.SCREEN_CONDITION_BRIEF one
//  with the TutorialNavigator.
private fun onHelpClicked() {
    Log.w(TAG, "Screen conditions brief help is not available yet")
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
                icon = R.drawable.ic_back,
                contentDescription = stringResource(R.string.content_desc_go_back),
                modifier = Modifier.tutorialMonitored(MonitoredViewType.CONDITIONS_BRIEF_MENU_BUTTON_SAVE),
                onClick = onBackClicked,
            )
            OverlayMenuButton(
                icon = R.drawable.ic_add,
                contentDescription = stringResource(R.string.content_desc_add_button),
                modifier = Modifier.tutorialMonitored(MonitoredViewType.CONDITIONS_BRIEF_MENU_BUTTON_CREATE),
                onClick = onAddClicked,
            )
            OverlayMenuButton(
                icon = R.drawable.ic_copy_small,
                contentDescription = stringResource(R.string.content_desc_copy_button),
                onClick = onCopyClicked,
            )
            OverlayMenuButton(
                icon = if (isBriefVisible) R.drawable.ic_visible_on else R.drawable.ic_visible_off,
                contentDescription = stringResource(R.string.content_desc_toggle_overlay_visibility),
                onClick = onToggleBriefVisibilityClicked,
            )
            OverlayMenuButton(
                icon = R.drawable.ic_help,
                contentDescription = stringResource(R.string.content_desc_help),
                onClick = onHelpClicked,
            )
            OverlayMenuMoveButton(
                icon = R.drawable.ic_move,
                contentDescription = stringResource(R.string.content_desc_move_menu),
            )
        }
    }
}

private const val TAG = "ScreenConditionsBriefMenu"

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
