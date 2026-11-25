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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.TitleIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SelectorField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentExtra
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

/** @param description what the extras become once sent, null if they are kept as they are. */
@Composable
internal fun IntentExtrasCard(
    extras: List<IntentExtraItem>,
    onExtraClicked: (IntentExtra<out Any>) -> Unit,
    onAddExtraClicked: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
) {
    ContentCard(
        modifier = modifier.fillMaxWidth(),
        title = stringResource(R.string.field_intent_extra_title),
        titleAction = {
            TitleIconButton(
                icon = R.drawable.ds_ic_add,
                contentDescription = stringResource(R.string.content_desc_add_button),
                onClick = onAddExtraClicked,
            )
        },
    ) {
        if (description != null) ExtrasText(description)
        if (extras.isEmpty()) ExtrasText(stringResource(R.string.field_intent_extras_desc_empty))

        extras.forEachIndexed { index, item ->
            if (index != 0) HorizontalFieldDivider()

            SelectorField(
                title = item.key,
                onClick = { onExtraClicked(item.extra) },
                description = FieldDescription.Single(
                    if (item.nameInApp == null) item.value
                    else stringResource(R.string.field_intent_extra_desc_with_name, item.nameInApp, item.value)
                ),
            )
        }
    }
}

@Composable
private fun ExtrasText(text: String) {
    Text(
        text = text,
        style = KlickrTheme.typography.fieldDescription,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@ComponentPreviews
@Composable
private fun IntentExtrasCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            IntentExtrasCard(
                extras = listOf(previewIntentExtraItem.copy(nameInApp = "%extra_text")),
                onExtraClicked = {},
                onAddExtraClicked = {},
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                description = "Sent as task variables",
            )
        }
    }
}

internal val previewIntentExtraItem = IntentExtraItem(
    extra = IntentExtra(id = Identifier(id = 1L), actionId = Identifier(id = 2L), key = "EXTRA_TEXT", value = "Hello"),
    key = "EXTRA_TEXT",
    value = "Hello",
    nameInApp = null,
)
