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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.color

import android.util.Log

import androidx.activity.compose.BackHandler
import androidx.annotation.ColorInt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.VerticalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SliderField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SwitchField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.confirmation.pushCloseWithoutSavingAlert
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.confirmation.pushDeleteConditionWithAssociatedActionsAlert
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.color.capture.ColorCaptureDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.image.MAX_THRESHOLD

/**
 * The configuration of the edited color condition. The condition edition must be started before pushing it, and this
 * dialog ends it: the condition is either saved, deleted or discarded once closed.
 */
internal data object ColorConditionDestination : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.COLOR_CONDITION
}

@Composable
internal fun ColorConditionScreen(
    backStack: OverlayBackStack,
    viewModel: ColorConditionViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: (onClosed: () -> Unit) -> Unit = { onClosed ->
        backStack.popUpTo(inclusive = true) { it === ColorConditionDestination }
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

            Log.e(TAG, "Closing ColorConditionDialog because there is no condition edited")
            backStack.popUpTo(inclusive = true) { it === ColorConditionDestination }
        }
    }

    ColorConditionDialog(
        uiState = uiState,
        onSaveClicked = dropUnlessResumed { close(viewModel::saveCondition) },
        onDeleteClicked = dropUnlessResumed(block = onDelete),
        onDismissClicked = dropUnlessResumed(block = onDismiss),
        onNameChanged = viewModel::setName,
        onColorClicked = dropUnlessResumed {
            backStack.push(ColorCaptureDestination(onColorSelected = viewModel::setCapturedPixel))
        },
        onColorChannelChanged = viewModel::setColorChannel,
        onShouldBeDetectedClicked = viewModel::toggleShouldBeDetected,
        onThresholdChanged = viewModel::setThreshold,
    )
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun ColorConditionDialog(
    uiState: ColorConditionUiState?,
    onSaveClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    onNameChanged: (String) -> Unit,
    onColorClicked: () -> Unit,
    onColorChannelChanged: (channel: ColorChannel, value: Int) -> Unit,
    onShouldBeDetectedClicked: () -> Unit,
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

            ContentCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ColorIndicator(
                        color = uiState.color,
                        colorText = uiState.colorText,
                        onClick = onColorClicked,
                    )

                    VerticalFieldDivider()

                    Column(modifier = Modifier.weight(1f)) {
                        ColorChannel.entries.forEach { channel ->
                            ColorChannelSlider(
                                channel = channel,
                                red = uiState.red,
                                green = uiState.green,
                                blue = uiState.blue,
                                onValueChange = { value -> onColorChannelChanged(channel, value) },
                            )
                        }
                    }
                }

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

/** The color to detect, picking a new one on the screen when clicked. */
@Composable
private fun ColorIndicator(
    @ColorInt color: Int,
    colorText: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .padding(KlickrTheme.spacing.s),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
    ) {
        Box(
            modifier = Modifier
                .size(ColorIndicatorSize)
                .border(ColorIndicatorBorderWidth, MaterialTheme.colorScheme.onSurfaceVariant, CircleShape)
                .padding(ColorIndicatorBorderWidth)
                .background(Color(color), CircleShape),
        )

        Text(
            text = colorText,
            style = KlickrTheme.typography.fieldTitle,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private val ColorIndicatorSize = 56.dp
private val ColorIndicatorBorderWidth = 3.dp

private const val TAG = "ColorConditionDialog"

@ScreenPreviews
@Composable
private fun ColorConditionDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ColorConditionDialog(
            uiState = ColorConditionUiState(
                canBeSaved = true,
                name = "Red button",
                nameError = false,
                color = 0xFFC83228.toInt(),
                colorText = "#C83228FF",
                red = 0xC8,
                green = 0x32,
                blue = 0x28,
                shouldBeDetected = true,
                threshold = 4,
            ),
            onSaveClicked = {},
            onDeleteClicked = {},
            onDismissClicked = {},
            onNameChanged = {},
            onColorClicked = {},
            onColorChannelChanged = { _, _ -> },
            onShouldBeDetectedClicked = {},
            onThresholdChanged = {},
        )
    }
}
