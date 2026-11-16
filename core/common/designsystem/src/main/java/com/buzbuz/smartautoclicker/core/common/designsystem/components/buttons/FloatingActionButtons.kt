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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource

import com.buzbuz.smartautoclicker.core.common.designsystem.R
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme


/** Floating button for the main action of a screen, such as creating a new item. */
@Composable
fun PrimaryFab(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FloatingActionButton(onClick = onClick, modifier = modifier) {
        Icon(painter = painterResource(icon), contentDescription = contentDescription)
    }
}

/** Floating button for the main action of a screen, with a [text] describing it, such as creating a new item. */
@Composable
fun PrimaryExtendedFab(
    @DrawableRes icon: Int,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        modifier = modifier,
        icon = { Icon(painter = painterResource(icon), contentDescription = null) },
        text = { Text(text = text) },
    )
}

/** Smaller floating button for an alternative to the main action, such as copying an existing item. */
@Composable
fun SecondaryFab(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SmallFloatingActionButton(
        onClick = onClick,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Icon(painter = painterResource(icon), contentDescription = contentDescription)
    }
}

/**
 * Floating button for an action with a [text] describing it, when another pane of the screen already holds the main
 * action.
 */
@Composable
fun SecondaryExtendedFab(
    @DrawableRes icon: Int,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        icon = { Icon(painter = painterResource(icon), contentDescription = null) },
        text = { Text(text = text) },
    )
}

/** Stacks a [SecondaryFab] above a [PrimaryFab] or a [PrimaryExtendedFab], centered by default. */
@Composable
fun FabColumn(
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.CenterHorizontally,
    secondary: (@Composable () -> Unit)? = null,
    primary: @Composable () -> Unit,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xl),
        horizontalAlignment = horizontalAlignment,
    ) {
        secondary?.invoke()
        primary()
    }
}

@ComponentPreviews
@Composable
private fun FloatingActionButtonsPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Row(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xl),
                verticalAlignment = Alignment.Bottom,
            ) {
                FabColumn {
                    PrimaryFab(icon = R.drawable.ds_ic_add, contentDescription = "Add", onClick = {})
                }
                FabColumn(
                    secondary = {
                        SecondaryFab(icon = R.drawable.ds_ic_finger, contentDescription = "Copy", onClick = {})
                    },
                ) {
                    PrimaryFab(icon = R.drawable.ds_ic_add, contentDescription = "Add", onClick = {})
                }
                FabColumn(
                    horizontalAlignment = Alignment.End,
                    secondary = {
                        SecondaryFab(icon = R.drawable.ds_ic_finger, contentDescription = "Copy", onClick = {})
                    },
                ) {
                    PrimaryExtendedFab(icon = R.drawable.ds_ic_add, text = "New item", onClick = {})
                }
                SecondaryExtendedFab(icon = R.drawable.ds_ic_add, text = "New item", onClick = {})
            }
        }
    }
}
