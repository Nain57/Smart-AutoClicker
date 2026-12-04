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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.core.content.ContextCompat

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyApp
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyAppStatus
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentTarget
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.intent.ThirdPartyAppState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.applications.ApplicationIcon

/** Selects the target of an intent action or the source of a broadcast condition. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T> TargetDropdownField(
    items: List<TargetUiItem<T>>,
    selectedValue: T,
    onValueSelected: (T) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedItem = items.find { it.value == selectedValue }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = selectedItem?.let { stringResource(it.titleRes) } ?: "",
            onValueChange = {},
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
            readOnly = true,
            singleLine = true,
            label = { Text(text = label) },
            leadingIcon = selectedItem?.let { item -> { TargetIcon(item.icon) } },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            items.forEachIndexed { index, item ->
                val previousItem = items.getOrNull(index - 1)
                val isInPreviousGroup = previousItem == null || (item.isThirdPartyApp && previousItem.isThirdPartyApp)

                if (!isInPreviousGroup) HorizontalDivider()
                if (item.isThirdPartyApp && previousItem?.isThirdPartyApp != true) ThirdPartyAppsHeader()

                TargetMenuItem(
                    item = item,
                    isSelected = item.value == selectedValue,
                    onClick = {
                        expanded = false
                        onValueSelected(item.value)
                    },
                )
            }
        }
    }
}

@Composable
private fun ThirdPartyAppsHeader() {
    Text(
        text = stringResource(R.string.dropdown_target_header_third_party_apps),
        modifier = Modifier
            .padding(start = KlickrTheme.spacing.l, end = KlickrTheme.spacing.l, top = KlickrTheme.spacing.m)
            .semantics { heading() },
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun <T> TargetMenuItem(
    item: TargetUiItem<T>,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Column {
                Text(text = stringResource(item.titleRes))
                Text(
                    text = stringResource(item.descriptionRes),
                    style = MaterialTheme.typography.bodySmall,
                    color =
                        if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        onClick = onClick,
        modifier =
            if (isSelected) Modifier.background(MaterialTheme.colorScheme.secondaryContainer)
            else Modifier,
        leadingIcon = { TargetIcon(item.icon) },
        colors =
            if (isSelected) MenuDefaults.itemColors(
                textColor = MaterialTheme.colorScheme.onSecondaryContainer,
                leadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) else MenuDefaults.itemColors(),
        contentPadding = PaddingValues(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.s),
    )
}

@Composable
private fun TargetIcon(icon: TargetIcon) {
    Box(
        modifier = Modifier.size(KlickrTheme.dimensions.dialogChoiceIconSize),
        contentAlignment = Alignment.Center,
    ) {
        when (icon) {
            is TargetIcon.Application -> ApplicationIcon(icon.icon)
            is TargetIcon.Resource -> Icon(
                painter = painterResource(icon.iconRes),
                contentDescription = null,
                modifier = Modifier.size(KlickrTheme.dimensions.dropdownIconSize),
            )
        }
    }
}

@ComponentPreviews
@Composable
private fun TargetDropdownFieldPreview() {
    val appIcon = checkNotNull(ContextCompat.getDrawable(LocalContext.current, R.drawable.ds_ic_settings))
    val items = getIntentTargetItems(
        appsState = mapOf(ThirdPartyApp.TASKER to ThirdPartyAppState(ThirdPartyAppStatus.Ready, appIcon)),
        keptTargets = emptySet(),
    )

    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(modifier = Modifier.padding(KlickrTheme.spacing.l)) {
                TargetDropdownField(
                    items = items,
                    selectedValue = IntentTarget.TASKER,
                    onValueSelected = {},
                    label = "Target",
                )
                items.forEach { item ->
                    TargetMenuItem(item = item, isSelected = item.value == IntentTarget.TASKER, onClick = {})
                }
            }
        }
    }
}
