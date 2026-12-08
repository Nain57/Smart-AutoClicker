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
package com.buzbuz.smartautoclicker.core.common.backup.internal.model

import com.buzbuz.smartautoclicker.core.common.backup.model.BackupContent
import com.buzbuz.smartautoclicker.core.common.backup.model.BackupFileInfo
import com.buzbuz.smartautoclicker.core.common.backup.model.BackupItem
import com.buzbuz.smartautoclicker.core.common.backup.model.ScenarioKey

/**
 * @param decodedScenarios the importable scenarios, so the import only has to extract the images and insert them.
 */
internal class BackupContentImpl(
    override val file: BackupFileInfo,
    override val items: List<BackupItem>,
    val decodedScenarios: Map<ScenarioKey, DecodedScenario>,
) : BackupContent {
    override fun toString(): String = "BackupContent(file=$file, items=$items)"
}
