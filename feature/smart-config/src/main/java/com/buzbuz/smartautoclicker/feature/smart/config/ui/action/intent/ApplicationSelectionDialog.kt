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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.action.intent

import android.content.ComponentName
import android.content.res.Configuration

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.core.android.application.AndroidApplicationInfo
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.ChoiceListItem
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.smart.config.R

/**
 * Lists the activities visible on the Android launcher, for the activity and the component name selections.
 *
 * @param uiState the state of the dialog, null while it is loading.
 */
@Composable
internal fun ApplicationSelectionDialog(
    title: String,
    uiState: ApplicationSelectionUiState?,
    onDismissClicked: () -> Unit,
    onApplicationClicked: (ComponentName) -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = title,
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
private fun ApplicationSelectionDialogPreview() {
    val icon = checkNotNull(ContextCompat.getDrawable(LocalContext.current, R.drawable.ic_settings))

    KlickrTheme(dynamicColor = false) {
        ApplicationSelectionDialog(
            title = "Select an application",
            uiState = ApplicationSelectionUiState(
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
