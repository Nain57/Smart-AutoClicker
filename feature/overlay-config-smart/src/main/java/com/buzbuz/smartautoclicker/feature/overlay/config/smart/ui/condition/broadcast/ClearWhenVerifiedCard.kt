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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.broadcast

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight

import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SwitchField
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

/** Tells if a broadcast received is consumed once the condition is verified, with the meaning of both states. */
@Composable
internal fun ClearWhenVerifiedCard(
    clearWhenVerified: Boolean,
    onClearWhenVerifiedChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    ContentCard(modifier = modifier.fillMaxWidth()) {
        SwitchField(
            title = stringResource(R.string.field_clear_when_verified_title),
            checked = clearWhenVerified,
            onCheckedChange = onClearWhenVerifiedChanged,
        )

        Column(
            modifier = Modifier.padding(vertical = KlickrTheme.spacing.s),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
        ) {
            StateDescription(
                state = stringResource(R.string.field_clear_when_verified_on),
                description = stringResource(R.string.field_clear_when_verified_on_desc),
            )
            StateDescription(
                state = stringResource(R.string.field_clear_when_verified_off),
                description = stringResource(R.string.field_clear_when_verified_off_desc),
            )
        }
    }
}

@Composable
private fun StateDescription(state: String, description: String) {
    Column {
        Text(
            text = state,
            style = KlickrTheme.typography.fieldDescription,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = description,
            style = KlickrTheme.typography.fieldDescription,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@ComponentPreviews
@Composable
private fun ClearWhenVerifiedCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            ClearWhenVerifiedCard(
                clearWhenVerified = true,
                onClearWhenVerifiedChanged = {},
                modifier = Modifier.padding(KlickrTheme.spacing.l),
            )
        }
    }
}
