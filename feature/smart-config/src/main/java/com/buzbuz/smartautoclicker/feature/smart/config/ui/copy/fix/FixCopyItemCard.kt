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
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.smart.config.R
import com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.copy.model.MissingCopyReference

/**
 * An item being copied, with the references it is missing in the edited event. The item can be copied once all of
 * them are replaced.
 *
 * @param itemTypeColor the color of the border, telling the type of the item (action, condition...).
 * @param onMissingReferenceClicked called when the user selects a missing reference to replace it.
 */
@Composable
internal fun FixCopyItemCard(
    @DrawableRes icon: Int,
    name: String,
    missingReferences: List<MissingCopyReference>,
    itemTypeColor: Color,
    onMissingReferenceClicked: (MissingCopyReference) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isValidForCopy = missingReferences.isEmpty()

    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(),
        border = BorderStroke(FixCardBorderWidth, itemTypeColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = KlickrTheme.dimensions.itemHeightBig)
                .padding(horizontal = KlickrTheme.spacing.l),
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = if (isValidForCopy) LocalContentColor.current else MaterialTheme.colorScheme.error,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = KlickrTheme.spacing.s),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xxs),
            ) {
                Text(
                    text = name,
                    style = KlickrTheme.typography.listItemTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(
                        if (isValidForCopy) R.string.item_copy_fix_description_ok
                        else R.string.item_copy_fix_description_missing
                    ),
                    style = KlickrTheme.typography.listItemDescription,
                    color =
                        if (isValidForCopy) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.error,
                )
            }

            Icon(
                painter = painterResource(if (isValidForCopy) R.drawable.ic_confirm else R.drawable.ic_warning),
                contentDescription = null,
                tint = if (isValidForCopy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
        }

        missingReferences.forEach { reference ->
            HorizontalDivider()
            MissingReferenceItem(reference = reference, onClick = { onMissingReferenceClicked(reference) })
        }
    }
}

@Composable
private fun MissingReferenceItem(
    reference: MissingCopyReference,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = KlickrTheme.dimensions.itemHeight)
            .clickable(onClick = onClick)
            .padding(horizontal = KlickrTheme.spacing.l),
        horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(reference.iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
        )
        Text(
            text = reference.name,
            modifier = Modifier.weight(1f),
            style = KlickrTheme.typography.listItemDescription,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@get:DrawableRes
private val MissingCopyReference.iconRes: Int
    get() = when (this) {
        is MissingCopyReference.EventToggleReference -> R.drawable.ic_toggle_event
        is MissingCopyReference.ScreenConditionReference -> R.drawable.ic_image_condition
        is MissingCopyReference.CounterReference -> R.drawable.ic_change_counter
    }

private val FixCardBorderWidth = 2.dp

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun FixCopyItemCardPreview() {
    KlickrTheme(dynamicColor = false) {
        FixCopyItemCard(
            icon = R.drawable.ic_toggle_event,
            name = "Toggle the events",
            missingReferences = listOf(
                MissingCopyReference.EventToggleReference(name = "Popup event"),
                MissingCopyReference.ScreenConditionReference(name = "Button image", conditionId = Identifier(id = 10L)),
            ),
            itemTypeColor = colorResource(R.color.event_actions_color),
            onMissingReferenceClicked = {},
        )
    }
}
