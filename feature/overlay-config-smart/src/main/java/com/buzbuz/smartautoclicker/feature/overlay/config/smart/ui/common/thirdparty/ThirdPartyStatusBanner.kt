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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyAppStatus
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.PermissionTaskerRunTasks
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

import android.content.Intent as AndroidIntent

/** Tells what prevents a third party app from being used, with the button to fix it. Nothing when it is ready. */
@Composable
internal fun ThirdPartyStatusBanner(
    status: ThirdPartyAppStatus,
    appName: String,
    onFixClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val title: String
    val description: String
    val buttonText: String
    when (status) {
        ThirdPartyAppStatus.Ready -> return

        is ThirdPartyAppStatus.NotInstalled -> {
            title = stringResource(R.string.third_party_status_not_installed_title, appName)
            description = stringResource(R.string.third_party_status_not_installed_desc)
            buttonText = stringResource(R.string.third_party_status_not_installed_button)
        }

        is ThirdPartyAppStatus.MissingPermission -> {
            title = stringResource(R.string.third_party_status_permission_title)
            description = stringResource(R.string.third_party_status_permission_desc, appName)
            buttonText = stringResource(R.string.third_party_status_permission_button)
        }

        is ThirdPartyAppStatus.ExternalAccessDisabled -> {
            title = stringResource(R.string.third_party_status_external_access_title, appName)
            description = stringResource(R.string.third_party_status_external_access_desc, appName)
            buttonText = stringResource(R.string.third_party_status_external_access_button, appName)
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = KlickrTheme.colors.warningContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier.padding(
                start = KlickrTheme.spacing.l,
                end = KlickrTheme.spacing.m,
                top = KlickrTheme.spacing.l,
                bottom = KlickrTheme.spacing.s,
            ),
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_warning),
                contentDescription = null,
                tint = KlickrTheme.colors.warning,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs),
            ) {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Text(text = description, style = MaterialTheme.typography.bodyMedium)
                Button(
                    onClick = onFixClicked,
                    modifier = Modifier.align(Alignment.End),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KlickrTheme.colors.warning,
                        contentColor = KlickrTheme.colors.warningContainer,
                    ),
                ) {
                    Text(text = buttonText)
                }
            }
        }
    }
}

@ComponentPreviews
@Composable
private fun ThirdPartyStatusBannerPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            ) {
                listOf(
                    ThirdPartyAppStatus.NotInstalled("com.example.app"),
                    ThirdPartyAppStatus.MissingPermission(PermissionTaskerRunTasks()),
                    ThirdPartyAppStatus.ExternalAccessDisabled(AndroidIntent()),
                    ThirdPartyAppStatus.Ready,
                ).forEach { status ->
                    ThirdPartyStatusBanner(status = status, appName = "Tasker", onFixClicked = {})
                }
            }
        }
    }
}
