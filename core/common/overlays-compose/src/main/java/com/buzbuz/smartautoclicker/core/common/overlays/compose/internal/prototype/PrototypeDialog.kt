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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.prototype

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState

import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.DialogDestination

/** Empty dialog, to evaluate the dialog window and the navigation between dialogs. */
internal data class PrototypeDialogDestination(
    val depth: Int,
    /** Only displayed: the dialog window reads it from the entry, chosen when pushing it. */
    val isDisplayedOverPrevious: Boolean = false,
) : DialogDestination

@Composable
internal fun PrototypeDialog(
    destination: PrototypeDialogDestination,
    viewModelInfo: String,
    clickCount: Int,
    onCounterClicked: () -> Unit,
    onCloseClicked: () -> Unit,
    onOpenNestedClicked: (isDisplayedOverPrevious: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()

    DialogScaffold(
        title = "Prototype dialog #${destination.depth}",
        onDismissClick = onCloseClicked,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(KlickrTheme.spacing.l),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
        ) {
            ContentCard(
                modifier = Modifier.fillMaxWidth(),
                title = "Navigation",
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        // Decreasing height, to see the sheets below the ones displayed over them
                        .height(contentHeight(destination.depth)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    Text(
                        text = "Lifecycle: $lifecycleState" +
                                if (destination.isDisplayedOverPrevious) " - over previous" else "",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    PrototypeLink(text = "Open a dialog hiding this one") { onOpenNestedClicked(false) }
                    PrototypeLink(text = "Open a dialog over this one") { onOpenNestedClicked(true) }
                }
            }

            ContentCard(
                modifier = Modifier.fillMaxWidth(),
                title = "ViewModel",
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(text = viewModelInfo, style = MaterialTheme.typography.bodyMedium)
                    PrototypeLink(text = "Clicked $clickCount times", onClick = onCounterClicked)
                }
            }
        }
    }
}

@Composable
internal fun PrototypeLink(text: String, onClick: () -> Unit) {
    BasicText(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.primary),
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(KlickrTheme.spacing.m),
    )
}

private val CONTENT_MAX_HEIGHT = 320.dp
private val CONTENT_MIN_HEIGHT = 160.dp
private val CONTENT_HEIGHT_STEP = 40.dp

private fun contentHeight(depth: Int): Dp =
    (CONTENT_MAX_HEIGHT - CONTENT_HEIGHT_STEP * (depth - 1)).coerceAtLeast(CONTENT_MIN_HEIGHT)
