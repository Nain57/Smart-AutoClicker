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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.reference

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogDismissIcon
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.LocalDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.ProvideDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.isTwoPanes
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.FastScroller
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.rememberFastScrollerState
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.ListBottomPaddingWithFab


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
) : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.COUNTER_REFERENCE
}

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
        dismissIcon = DialogDismissIcon.Back,
        onDismissClick = onDismissClicked,
        modifier = modifier,
    ) {
        if (uiState == null) {
            Box(modifier = Modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        } else {
            Box(propagateMinConstraints = true) {
                val gridState = rememberLazyGridState()
                LazyVerticalGrid(
                    columns = GridCells.Fixed(if (LocalDialogSizeClass.current.isTwoPanes) 2 else 1),
                    state = gridState,
                    contentPadding = PaddingValues(
                        start = KlickrTheme.spacing.l,
                        end = KlickrTheme.spacing.l,
                        top = KlickrTheme.spacing.l,
                        bottom = ListBottomPaddingWithFab,
                    ),
                    verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
                    horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
                ) {
                    items(uiState.references) { item ->
                        CounterReferenceListItem(item = item)
                    }
                }

                FastScroller(
                    state = rememberFastScrollerState(gridState),
                    modifier = Modifier.matchParentSize(),
                    label = { index -> uiState.references.getOrNull(index)?.elementName },
                )
            }
        }
    }
}

@ScreenPreviews
@Composable
private fun CounterReferenceDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ProvideDialogSizeClass {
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
}
