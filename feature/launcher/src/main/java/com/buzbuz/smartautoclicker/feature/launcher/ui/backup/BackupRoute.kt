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
package com.buzbuz.smartautoclicker.feature.launcher.ui.backup

import kotlinx.serialization.Serializable

/**
 * Navigation route of the [BackupScreen].
 *
 * @param isImport true for an import, false for an export.
 * @param smartScenarioIds the smart scenarios to export. Ignored for an import.
 * @param dumbScenarioIds the dumb scenarios to export. Ignored for an import.
 */
@Serializable
data class BackupRoute(
    val isImport: Boolean,
    val smartScenarioIds: List<Long> = emptyList(),
    val dumbScenarioIds: List<Long> = emptyList(),
)
