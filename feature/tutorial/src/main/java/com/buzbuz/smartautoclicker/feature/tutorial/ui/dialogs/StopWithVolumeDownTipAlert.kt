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
package com.buzbuz.smartautoclicker.feature.tutorial.ui.dialogs

import android.content.res.Configuration

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.AlertDestination
import com.buzbuz.smartautoclicker.feature.tutorial.R

/**
 * Tells the user that the detection can be stopped with the volume down key.
 *
 * The overlay windows are not restored after a process death, holding [onDismissed] in the destination is safe.
 */
internal class StopWithVolumeDownTipDestination(val onDismissed: () -> Unit) : AlertDestination

/**
 * @param onDismissed called when the tip is closed, with the button or with back. Only called while RESUMED: the tip
 *                    is the top of the back stack.
 */
@Composable
internal fun StopWithVolumeDownTipScreen(onDismissed: (dontShowAgain: Boolean) -> Unit) {
    var dontShowAgain by rememberSaveable { mutableStateOf(false) }

    BackHandler { onDismissed(dontShowAgain) }

    StopWithVolumeDownTipAlert(
        dontShowAgain = dontShowAgain,
        onDontShowAgainChanged = { dontShowAgain = it },
        onUnderstoodClicked = dropUnlessResumed { onDismissed(dontShowAgain) },
    )
}

/** Same layout as the View based dialog: the alert container only clips it, it draws its own background. */
@Composable
internal fun StopWithVolumeDownTipAlert(
    dontShowAgain: Boolean,
    onDontShowAgainChanged: (Boolean) -> Unit,
    onUnderstoodClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest)) {
        Text(
            text = stringResource(R.string.dialog_title_tutorial),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = KlickrTheme.spacing.l, horizontal = KlickrTheme.spacing.l),
            style = KlickrTheme.typography.topBarTitle,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )

        HorizontalDivider(modifier = Modifier.padding(bottom = KlickrTheme.spacing.m))

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_volume_down),
                contentDescription = null,
                modifier = Modifier.size(ICON_SIZE),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(
                text = stringResource(R.string.message_tutorial_volume_down_stop),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = KlickrTheme.spacing.m, horizontal = KlickrTheme.spacing.l),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = KlickrTheme.spacing.s))

            Row(
                modifier = Modifier
                    .padding(top = KlickrTheme.spacing.xs, start = KlickrTheme.spacing.l, end = KlickrTheme.spacing.l)
                    .toggleable(
                        value = dontShowAgain,
                        role = Role.Checkbox,
                        onValueChange = onDontShowAgainChanged,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // The row handles the toggle: the checkbox only keeps the touch target size of the View one
                Checkbox(
                    checked = dontShowAgain,
                    onCheckedChange = null,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                )
                Text(
                    text = stringResource(R.string.message_dont_show_again),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Button(
                onClick = onUnderstoodClicked,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = KlickrTheme.spacing.xxl,
                        end = KlickrTheme.spacing.xxl,
                        top = KlickrTheme.spacing.xs,
                        bottom = KlickrTheme.spacing.s,
                    ),
            ) {
                Text(text = stringResource(R.string.button_understood))
            }
        }
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun StopWithVolumeDownTipAlertPreview() {
    KlickrTheme(dynamicColor = false) {
        StopWithVolumeDownTipAlert(
            dontShowAgain = false,
            onDontShowAgainChanged = {},
            onUnderstoodClicked = {},
            modifier = Modifier.width(360.dp),
        )
    }
}

/** Size of the View based dialog icon. */
private val ICON_SIZE = 50.dp
