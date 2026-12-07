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
package com.buzbuz.smartautoclicker.core.common.navigation

import kotlinx.serialization.Serializable

/** Route of the backup home screen, contributed by feature:backup through [ScreenEntries]. */
@Serializable
data object BackupRoute

/**
 * Route of the sheet binding a scenario to a Quick Settings tile slot, contributed by feature:quick-settings-tile
 * through [ScreenEntries].
 *
 * @param scenarioName the name of the scenario to bind to a tile.
 */
@Serializable
data class ScenarioTileRoute(val scenarioId: Long, val isSmart: Boolean, val scenarioName: String)

/** Route of the tutorials, opened on their root category. Contributed by feature:tutorial through [ScreenEntries]. */
@Serializable
data object TutorialRoute
