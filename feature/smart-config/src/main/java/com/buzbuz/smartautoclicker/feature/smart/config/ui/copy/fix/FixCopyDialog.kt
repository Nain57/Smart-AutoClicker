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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.copy.fix

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.smart.config.R
import com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.copy.model.MissingCopyReference

/**
 * Dialog listing the items being copied, for the user to fix their missing references before saving the copy.
 *
 * @param items the items being copied, null while they are loading.
 * @param canBeCopied true when all items are valid for copy, enabling the save button.
 * @param itemKey the stable key of an item in the list.
 * @param itemContent displays an item, usually with a [FixCopyItemCard].
 */
@Composable
internal fun <T : Any> FixCopyDialog(
    items: List<T>?,
    canBeCopied: Boolean,
    itemKey: (T) -> Any,
    onDismissClicked: () -> Unit,
    onSaveClicked: () -> Unit,
    modifier: Modifier = Modifier,
    itemContent: @Composable LazyItemScope.(T) -> Unit,
) {
    DialogScaffold(
        title = stringResource(R.string.dialog_title_copy_fix),
        onDismissClick = onDismissClicked,
        modifier = modifier,
        actions = {
            ActionIconButton(
                icon = R.drawable.ic_save_filled,
                contentDescription = null,
                onClick = onSaveClicked,
                style = IconButtonStyle.Filled,
                enabled = canBeCopied,
            )
        },
    ) {
        if (items == null) {
            Box(modifier = Modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
            return@DialogScaffold
        }

        LazyColumn(
            contentPadding = PaddingValues(KlickrTheme.spacing.l),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
        ) {
            item(key = HEADER_KEY) {
                Text(
                    text = stringResource(R.string.item_header_event_copy_fix),
                    style = KlickrTheme.typography.listItemDescription,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            items(items, key = itemKey, itemContent = itemContent)
        }
    }
}

private const val HEADER_KEY = "header"

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun FixCopyDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        FixCopyDialog(
            items = listOf(
                "Victory counter" to listOf(MissingCopyReference.CounterReference(name = "Victories")),
                "Popup" to emptyList(),
            ),
            canBeCopied = false,
            itemKey = { (name, _) -> name },
            onDismissClicked = {},
            onSaveClicked = {},
        ) { (name, missingReferences) ->
            FixCopyItemCard(
                icon = R.drawable.ic_change_counter,
                name = name,
                missingReferences = missingReferences,
                itemTypeColor = colorResource(R.color.event_conditions_color),
                onMissingReferenceClicked = {},
                modifier = Modifier.animateItem(),
            )
        }
    }
}
