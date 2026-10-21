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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.action.intent.component

import android.content.ComponentName
import android.content.res.Configuration

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.android.application.AndroidApplicationInfo
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.ChoiceListItem
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.feature.smart.config.R
import com.buzbuz.smartautoclicker.feature.smart.config.ui.action.intent.ApplicationIcon

/**
 * Selects an activity visible on the Android launcher. Push it over the current dialog, as the user goes back to it
 * right after the selection.
 *
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param onComponentSelected called with the component name of the selected activity, before closing the dialog.
 */
internal class ComponentSelectionDestination(
    val onComponentSelected: (ComponentName) -> Unit,
) : DialogDestination

@Composable
internal fun ComponentSelectionScreen(
    backStack: OverlayBackStack,
    destination: ComponentSelectionDestination,
    viewModel: ComponentSelectionViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    BackHandler(onBack = close)

    ComponentSelectionDialog(
        uiState = uiState,
        onDismissClicked = dropUnlessResumed(block = close),
        onApplicationClicked = { componentName ->
            destination.onComponentSelected(componentName)
            close()
        },
    )
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun ComponentSelectionDialog(
    uiState: ComponentSelectionUiState?,
    onDismissClicked: () -> Unit,
    onApplicationClicked: (ComponentName) -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.dialog_title_intent_component_name),
        onDismissClick = onDismissClicked,
        modifier = modifier,
    ) {
        if (uiState == null) {
            Box(modifier = Modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
            return@DialogScaffold
        }

        LazyColumn {
            itemsIndexed(
                items = uiState.applications,
                key = { _, application -> application.componentName.flattenToString() },
            ) { index, application ->
                Column {
                    if (index > 0) HorizontalDivider()
                    ApplicationListItem(
                        application = application,
                        onClick = dropUnlessResumed { onApplicationClicked(application.componentName) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ApplicationListItem(application: AndroidApplicationInfo, onClick: () -> Unit) {
    ChoiceListItem(
        title = application.name,
        description = application.componentName.packageName,
        onClick = onClick,
        icon = { ApplicationIcon(application.icon) },
    )
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ComponentSelectionDialogPreview() {
    val icon = checkNotNull(ContextCompat.getDrawable(LocalContext.current, R.drawable.ic_settings))

    KlickrTheme(dynamicColor = false) {
        ComponentSelectionDialog(
            uiState = ComponentSelectionUiState(
                applications = listOf(
                    AndroidApplicationInfo(
                        componentName = ComponentName("com.example.calendar", "com.example.calendar.Main"),
                        name = "Calendar",
                        icon = icon,
                    ),
                    AndroidApplicationInfo(
                        componentName = ComponentName("com.buzbuz.smartautoclicker", "com.buzbuz.Main"),
                        name = "Klick'r",
                        icon = icon,
                    ),
                    AndroidApplicationInfo(
                        componentName = ComponentName("com.example.very.long.package.name.app", "Main"),
                        name = "Application with a very long name",
                        icon = icon,
                    ),
                ),
            ),
            onDismissClicked = {},
            onApplicationClicked = {},
        )
    }
}
