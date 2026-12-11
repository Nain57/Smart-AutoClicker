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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ProGraceReminderUiState

/** Never displayed: this flavour has no billing, so there is no grace period. */
@Suppress("UNUSED_PARAMETER")
@Composable
internal fun ProGraceBanner(
    reminder: ProGraceReminderUiState,
    onSettingsClick: () -> Unit,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier,
) = Unit
