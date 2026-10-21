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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.action.intent

import android.content.res.Configuration

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.DropdownField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SelectorField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputWithButtonField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.digits
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentExtra
import com.buzbuz.smartautoclicker.feature.smart.config.R

/** The [IntentPage.ADVANCED] page of the [IntentDialog], configuring each field of the intent. */
@Composable
internal fun AdvancedIntentContent(
    uiState: IntentUiState,
    onNameChanged: (String) -> Unit,
    onSendingTypeSelected: (IntentSendingTypeDropdownItem) -> Unit,
    onIntentActionChanged: (String) -> Unit,
    onIntentActionSearchClicked: () -> Unit,
    onFlagsChanged: (String) -> Unit,
    onFlagsSearchClicked: () -> Unit,
    onComponentNameChanged: (String) -> Unit,
    onComponentNameSearchClicked: () -> Unit,
    onExtraClicked: (IntentExtra<out Any>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isActivity = !uiState.sendingType.isBroadcast

    Column(
        modifier = modifier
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

        DropdownField(
            items = intentSendingTypeDropdownItems,
            selectedItem = uiState.sendingType,
            onItemSelected = onSendingTypeSelected,
            label = stringResource(R.string.dropdown_intent_sending_type_label),
        )

        TextInputWithButtonField(
            value = uiState.intentAction,
            onValueChange = onIntentActionChanged,
            label = stringResource(R.string.field_intent_action_label),
            buttonIcon = R.drawable.ic_search,
            onButtonClick = onIntentActionSearchClicked,
            showButton = isActivity,
            isError = uiState.intentActionError,
        )

        TextInputWithButtonField(
            value = uiState.flags,
            onValueChange = onFlagsChanged,
            label = stringResource(R.string.field_intent_flags_label),
            buttonIcon = R.drawable.ic_search,
            onButtonClick = onFlagsSearchClicked,
            inputTransformation = InputTransformation.digits(),
        )

        TextInputWithButtonField(
            value = uiState.componentName,
            onValueChange = onComponentNameChanged,
            label = stringResource(R.string.field_intent_component_name_label),
            buttonIcon = R.drawable.ic_search,
            onButtonClick = onComponentNameSearchClicked,
            showButton = isActivity,
            isError = uiState.componentNameError,
        )

        IntentExtrasCard(
            extras = uiState.extras,
            onExtraClicked = onExtraClicked,
        )
    }
}

@Composable
private fun IntentExtrasCard(
    extras: List<IntentExtraItem>,
    onExtraClicked: (IntentExtra<out Any>) -> Unit,
) {
    ContentCard(
        modifier = Modifier.fillMaxWidth(),
        title = stringResource(R.string.field_intent_extra_title),
    ) {
        if (extras.isEmpty()) {
            Text(
                text = stringResource(R.string.field_intent_extras_desc_empty),
                style = KlickrTheme.typography.fieldDescription,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@ContentCard
        }

        extras.forEachIndexed { index, item ->
            if (index != 0) HorizontalFieldDivider()

            SelectorField(
                title = item.key,
                onClick = { onExtraClicked(item.extra) },
                description = FieldDescription.Single(item.value),
            )
        }
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AdvancedIntentContentPreview() {
    val extra = IntentExtra(id = Identifier(id = 1L), actionId = Identifier(id = 2L), key = "EXTRA_TEXT", value = "Hello")

    KlickrTheme(dynamicColor = false) {
        Surface {
            AdvancedIntentContent(
                uiState = previewIntentUiState.copy(
                    isAdvanced = true,
                    sendingType = IntentSendingTypeDropdownItem(isBroadcast = true),
                    intentAction = "com.example.ACTION",
                    componentNameError = false,
                    extras = listOf(IntentExtraItem(extra = extra, key = "EXTRA_TEXT", value = "Hello")),
                ),
                onNameChanged = {},
                onSendingTypeSelected = {},
                onIntentActionChanged = {},
                onIntentActionSearchClicked = {},
                onFlagsChanged = {},
                onFlagsSearchClicked = {},
                onComponentNameChanged = {},
                onComponentNameSearchClicked = {},
                onExtraClicked = {},
            )
        }
    }
}
