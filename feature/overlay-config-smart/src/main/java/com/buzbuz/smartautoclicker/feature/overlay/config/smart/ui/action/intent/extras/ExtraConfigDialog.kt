/*
 * Copyright (C) 2023 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.extras

import android.util.Log

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.DropdownField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

/**
 * The configuration of the edited intent extra. Push it over the intent dialog, after starting the extra edition. This
 * dialog ends it: the extra is either saved, deleted or discarded once closed.
 */
internal data object ExtraConfigDestination : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.EXTRA_CONFIG
}

@Composable
internal fun ExtraConfigScreen(
    backStack: OverlayBackStack,
    viewModel: ExtraConfigViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: (onClosed: () -> Unit) -> Unit = { onClosed ->
        backStack.popUpTo(inclusive = true) { it === ExtraConfigDestination }
        onClosed()
    }

    BackHandler { close(viewModel::discardExtra) }

    LaunchedEffect(viewModel) {
        viewModel.isEditingExtra.collect { isEditingExtra ->
            if (isEditingExtra) return@collect

            Log.e(TAG, "Closing ExtraConfigDialog because there is no intent extra edited")
            backStack.popUpTo(inclusive = true) { it === ExtraConfigDestination }
        }
    }

    ExtraConfigDialog(
        uiState = uiState,
        onSaveClicked = dropUnlessResumed { close(viewModel::saveExtra) },
        onDeleteClicked = dropUnlessResumed { close(viewModel::deleteExtra) },
        onDismissClicked = dropUnlessResumed { close(viewModel::discardExtra) },
        onKeyChanged = viewModel::setKey,
        onTypeSelected = viewModel::setType,
        onValueChanged = viewModel::setValue,
        onBooleanValueSelected = viewModel::setBooleanValue,
    )
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun ExtraConfigDialog(
    uiState: ExtraConfigUiState?,
    onSaveClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    onKeyChanged: (String) -> Unit,
    onTypeSelected: (ExtraTypeDropdownItem) -> Unit,
    onValueChanged: (String) -> Unit,
    onBooleanValueSelected: (ExtraBooleanDropdownItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.dialog_intent_extra_title),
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
                value = uiState.key,
                onValueChange = onKeyChanged,
                label = stringResource(R.string.field_intent_extra_key_label),
                isError = uiState.keyError,
            )

            ContentCard(modifier = Modifier.fillMaxWidth()) {
                DropdownField(
                    items = extraTypeDropdownItems,
                    selectedItem = uiState.type,
                    onItemSelected = onTypeSelected,
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(R.string.dropdown_intent_extra_type_title),
                )

                ExtraValueField(
                    value = uiState.value,
                    isError = uiState.valueError,
                    onValueChanged = onValueChanged,
                    onBooleanValueSelected = onBooleanValueSelected,
                    modifier = Modifier.padding(top = KlickrTheme.spacing.m),
                )
            }
        }
    }
}

@Composable
private fun ExtraValueField(
    value: ExtraValueUiState,
    isError: Boolean,
    onValueChanged: (String) -> Unit,
    onBooleanValueSelected: (ExtraBooleanDropdownItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (value) {
        is ExtraValueUiState.BooleanSelection -> DropdownField(
            items = extraBooleanDropdownItems,
            selectedItem = value.selected,
            onItemSelected = onBooleanValueSelected,
            modifier = modifier.fillMaxWidth(),
            label = stringResource(R.string.field_intent_extra_value_title),
        )

        // The text typed for the previous type must not be kept: recreate the field with the default value of the new one.
        is ExtraValueUiState.TextInput -> key(value.type) {
            TextInputField(
                value = value.value,
                onValueChange = onValueChanged,
                label = stringResource(R.string.field_intent_extra_value_title),
                modifier = modifier,
                isError = isError,
                inputTransformation = ExtraValueInputTransformation(value.type),
            )
        }
    }
}

private data class ExtraValueInputTransformation(private val type: ExtraValueType) : InputTransformation {

    override val keyboardOptions: KeyboardOptions =
        KeyboardOptions(
            keyboardType = when (type) {
                ExtraValueType.BYTE, ExtraValueType.SHORT, ExtraValueType.INT -> KeyboardType.Number
                ExtraValueType.FLOAT, ExtraValueType.DOUBLE -> KeyboardType.Decimal
                ExtraValueType.BOOLEAN, ExtraValueType.CHAR, ExtraValueType.STRING -> KeyboardType.Text
            },
        )

    override fun TextFieldBuffer.transformInput() {
        if (!type.isValidInput(asCharSequence())) revertAllChanges()
    }
}

private const val TAG = "ExtraConfigDialog"

@ScreenPreviews
@Composable
private fun ExtraConfigDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ExtraConfigDialog(
            uiState = ExtraConfigUiState(
                canBeSaved = true,
                key = "android.intent.extra.TEXT",
                keyError = false,
                type = ExtraTypeDropdownItem(ExtraValueType.STRING),
                value = ExtraValueUiState.TextInput(type = ExtraValueType.STRING, value = "Hello"),
                valueError = false,
            ),
            onSaveClicked = {},
            onDeleteClicked = {},
            onDismissClicked = {},
            onKeyChanged = {},
            onTypeSelected = {},
            onValueChanged = {},
            onBooleanValueSelected = {},
        )
    }
}
