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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.counter.reference

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack

/** The actions and conditions of the edited scenario reading or writing a counter. */
internal enum class CounterReferencesType {
    READ,
    WRITE,
}

/**
 * The references to the counter [counterName] in the edited scenario. The scenario edition must be started before
 * pushing it.
 */
internal class CounterReferenceDestination(
    val counterName: String,
    val type: CounterReferencesType,
) : DialogDestination

@Composable
internal fun CounterReferenceScreen(
    backStack: OverlayBackStack,
    destination: CounterReferenceDestination,
    viewModel: CounterReferenceViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    BackHandler(onBack = close)

    CounterReferenceDialog(
        counterName = destination.counterName,
        uiState = uiState,
        onDismissClicked = dropUnlessResumed(block = close),
    )
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun CounterReferenceDialog(
    counterName: String,
    uiState: CounterReferenceUiState?,
    onDismissClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = counterName,
        onDismissClick = onDismissClicked,
        modifier = modifier,
    ) {
        if (uiState == null) {
            Box(modifier = Modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
            ) {
                items(uiState.references) { item ->
                    CounterReferenceListItem(item = item)
                }
            }
        }
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CounterReferenceDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        CounterReferenceDialog(
            counterName = "Score",
            uiState = CounterReferenceUiState(
                references = listOf(
                    previewCounterReferenceItem(eventName = "First event", elementName = "Increment score"),
                    previewCounterReferenceItem(eventName = "Second event", elementName = "Reset score"),
                ),
            ),
            onDismissClicked = {},
        )
    }
}
