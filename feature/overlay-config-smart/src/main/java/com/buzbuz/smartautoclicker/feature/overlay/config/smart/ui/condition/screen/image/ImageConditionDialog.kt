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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.image

import android.graphics.Bitmap
import android.graphics.Rect
import android.util.Log

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.SegmentedButtonItem
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.LocalDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.ProvideDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.isTwoPanes
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SegmentedButtonsField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SelectorField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SliderField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SwitchField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.Tip
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.core.domain.model.DetectionType
import com.buzbuz.smartautoclicker.core.domain.model.EXACT
import com.buzbuz.smartautoclicker.core.domain.model.IN_AREA
import com.buzbuz.smartautoclicker.core.domain.model.WHOLE_SCREEN
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.item.ScreenConditionThumbnail
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.item.previewImageCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.confirmation.pushCloseWithoutSavingAlert
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.confirmation.pushDeleteConditionWithAssociatedActionsAlert
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionVisualization
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.areaselector.ConditionAreaSelectorDestination

/**
 * The configuration of the edited image condition. The condition edition must be started before pushing it, and this
 * dialog ends it: the condition is either saved, deleted or discarded once closed.
 */
internal data object ImageConditionDestination : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.IMAGE_CONDITION
}

@Composable
internal fun ImageConditionScreen(
    backStack: OverlayBackStack,
    viewModel: ImageConditionViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: (onClosed: () -> Unit) -> Unit = { onClosed ->
        backStack.popUpTo(inclusive = true) { it === ImageConditionDestination }
        onClosed()
    }
    val onDismiss: () -> Unit = {
        if (viewModel.hasUnsavedModifications()) backStack.pushCloseWithoutSavingAlert {
            close(viewModel::discardCondition)
        }
        else close(viewModel::discardCondition)
    }
    val onDelete: () -> Unit = {
        if (viewModel.isConditionRelatedToClick()) backStack.pushDeleteConditionWithAssociatedActionsAlert {
            close(viewModel::deleteCondition)
        }
        else close(viewModel::deleteCondition)
    }

    BackHandler(onBack = onDismiss)

    LaunchedEffect(viewModel) {
        viewModel.isEditingCondition.collect { isEditingCondition ->
            if (isEditingCondition) return@collect

            Log.e(TAG, "Closing ImageConditionDialog because there is no condition edited")
            backStack.popUpTo(inclusive = true) { it === ImageConditionDestination }
        }
    }

    ImageConditionDialog(
        uiState = uiState,
        bitmapProvider = viewModel::getConditionBitmap,
        onSaveClicked = dropUnlessResumed { close(viewModel::saveCondition) },
        onDeleteClicked = dropUnlessResumed(block = onDelete),
        onDismissClicked = dropUnlessResumed(block = onDismiss),
        onNameChanged = viewModel::setName,
        onShouldBeDetectedClicked = viewModel::toggleShouldBeDetected,
        onDetectionTypeSelected = viewModel::setDetectionType,
        onDetectionAreaClicked = dropUnlessResumed {
            backStack.push(
                ConditionAreaSelectorDestination(
                    helpTip = Tip.IMAGE_DETECTION_AREA,
                    onAreaSelected = viewModel::setDetectionArea,
                )
            )
        },
        onThresholdChanged = viewModel::setThreshold,
    )
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun ImageConditionDialog(
    uiState: ImageConditionUiState?,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    onSaveClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    onNameChanged: (String) -> Unit,
    onShouldBeDetectedClicked: () -> Unit,
    onDetectionTypeSelected: (type: Int) -> Unit,
    onDetectionAreaClicked: () -> Unit,
    onThresholdChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.dialog_title_condition_config),
        onDismissClick = onDismissClicked,
        modifier = modifier,
        actions = {
            ActionIconButton(
                icon = R.drawable.ds_ic_delete,
                contentDescription = null,
                onClick = onDeleteClicked,
                enabled = uiState != null,
            )
            ActionIconButton(
                icon = R.drawable.ds_ic_save_filled,
                contentDescription = null,
                onClick = onSaveClicked,
                modifier = Modifier.tutorialMonitored(MonitoredViewType.SCREEN_CONDITION_DIALOG_BUTTON_SAVE),
                style = IconButtonStyle.Filled,
                enabled = uiState?.canBeSaved == true,
            )
        },
    ) {
        if (uiState == null) {
            Box(modifier = Modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
            return@DialogScaffold
        }

        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.xl),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
        ) {
            TextInputField(
                value = uiState.name,
                onValueChange = onNameChanged,
                label = stringResource(R.string.generic_name),
                isError = uiState.nameError,
                inputTransformation = InputTransformation.maxLength(integerResource(R.integer.name_max_length)),
            )

            if (LocalDialogSizeClass.current.isTwoPanes) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
                ) {
                    ThumbnailCard(
                        uiState = uiState,
                        bitmapProvider = bitmapProvider,
                        onShouldBeDetectedClicked = onShouldBeDetectedClicked,
                        modifier = Modifier.weight(1f),
                    )
                    DetectionTypeCard(
                        detectionType = uiState.detectionType,
                        detectionArea = uiState.detectionArea,
                        onDetectionTypeSelected = onDetectionTypeSelected,
                        onDetectionAreaClicked = onDetectionAreaClicked,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                ThumbnailCard(
                    uiState = uiState,
                    bitmapProvider = bitmapProvider,
                    onShouldBeDetectedClicked = onShouldBeDetectedClicked,
                )
                DetectionTypeCard(
                    detectionType = uiState.detectionType,
                    detectionArea = uiState.detectionArea,
                    onDetectionTypeSelected = onDetectionTypeSelected,
                    onDetectionAreaClicked = onDetectionAreaClicked,
                )
            }

            ContentCard(modifier = Modifier.fillMaxWidth()) {
                val thresholdLabel = stringResource(R.string.item_image_condition_desc_threshold, uiState.threshold)
                SliderField(
                    title = stringResource(R.string.generic_condition_threshold_title),
                    value = uiState.threshold.toFloat(),
                    onValueChange = { onThresholdChanged(it.toInt()) },
                    valueRange = 0f..MAX_THRESHOLD,
                    valueLabel = { thresholdLabel },
                )
            }
        }
    }
}

@Composable
private fun ThumbnailCard(
    uiState: ImageConditionUiState,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    onShouldBeDetectedClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ContentCard(modifier = modifier.fillMaxWidth()) {
        ScreenConditionThumbnail(
            visualization = uiState.image,
            bitmapProvider = bitmapProvider,
            modifier = Modifier
                .fillMaxWidth()
                .height(ConditionImageHeight)
                .padding(bottom = KlickrTheme.spacing.l),
        )

        HorizontalFieldDivider()

        SwitchField(
            title = stringResource(R.string.field_condition_visibility_title),
            checked = uiState.shouldBeDetected,
            onCheckedChange = { onShouldBeDetectedClicked() },
            modifier = Modifier.tutorialMonitored(MonitoredViewType.SCREEN_CONDITION_DIALOG_FIELD_VISIBILITY),
            description = FieldDescription.Stable(
                texts = listOf(
                    stringResource(R.string.field_condition_visibility_desc_absent),
                    stringResource(R.string.field_condition_visibility_desc_present),
                ),
                selectedIndex = if (uiState.shouldBeDetected) 1 else 0,
            ),
        )
    }
}

@Composable
private fun DetectionTypeCard(
    @DetectionType detectionType: Int,
    detectionArea: Rect,
    onDetectionTypeSelected: (type: Int) -> Unit,
    onDetectionAreaClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedIndex = detectionTypes.indexOf(detectionType).takeIf { it != -1 }

    ContentCard(modifier = modifier.fillMaxWidth()) {
        SegmentedButtonsField(
            title = stringResource(R.string.field_detection_type_title),
            items = listOf(
                SegmentedButtonItem(icon = R.drawable.ic_detect_exact),
                SegmentedButtonItem(icon = R.drawable.ic_detect_whole_screen),
                SegmentedButtonItem(icon = R.drawable.ic_detect_in_area),
            ),
            selectedIndex = selectedIndex,
            onSelectionChange = { index -> index?.let { onDetectionTypeSelected(detectionTypes[it]) } },
            description = FieldDescription.Stable(
                texts = listOf(
                    stringResource(R.string.field_detection_type_desc_exact),
                    stringResource(R.string.field_detection_type_desc_screen),
                    stringResource(R.string.field_detection_type_desc_area),
                ),
                selectedIndex = selectedIndex ?: 0,
            ),
            itemModifier = { index ->
                if (detectionTypes[index] == IN_AREA) {
                    Modifier.tutorialMonitored(MonitoredViewType.SCREEN_CONDITION_DIALOG_FIELD_TYPE_ITEM_IN_AREA)
                } else Modifier
            },
        )

        HorizontalFieldDivider()

        SelectorField(
            title = stringResource(R.string.field_select_detection_area_title),
            onClick = onDetectionAreaClicked,
            modifier = Modifier.tutorialMonitored(MonitoredViewType.SCREEN_CONDITION_DIALOG_FIELD_AREA_SELECTOR),
            description = FieldDescription.Single(
                stringResource(
                    R.string.field_select_detection_area_desc,
                    detectionArea.left,
                    detectionArea.top,
                    detectionArea.right,
                    detectionArea.bottom,
                )
            ),
            enabled = detectionType == IN_AREA,
        )
    }
}

/** The detection types, in the order of their buttons. */
private val detectionTypes = listOf(EXACT, WHOLE_SCREEN, IN_AREA)

private val ConditionImageHeight = 160.dp

private const val TAG = "ImageConditionDialog"

@ScreenPreviews
@Composable
private fun ImageConditionDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ProvideDialogSizeClass {
            ImageConditionDialog(
                uiState = ImageConditionUiState(
                    canBeSaved = true,
                    name = "Reward button",
                    nameError = false,
                    image = ScreenConditionVisualization.Image(previewImageCondition()),
                    shouldBeDetected = true,
                    detectionType = IN_AREA,
                    detectionArea = Rect(0, 100, 500, 800),
                    threshold = 4,
                ),
                bitmapProvider = { null },
                onSaveClicked = {},
                onDeleteClicked = {},
                onDismissClicked = {},
                onNameChanged = {},
                onShouldBeDetectedClicked = {},
                onDetectionTypeSelected = {},
                onDetectionAreaClicked = {},
                onThresholdChanged = {},
            )
        }
    }
}
