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

import com.buzbuz.smartautoclicker.core.common.backup.internal.dumb.DumbScenarioBackup
import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartScenarioBackup

/** An importable scenario decoded from a backup. */
internal sealed interface DecodedScenario {

    /** True if the scenario has been created on a device with a different screen size. */
    val screenSizeMismatch: Boolean

    /**
     * @param imageEntries the zip entry names of the condition images of the scenario, mapped to their file name in the
     *   application data directory.
     */
    data class Smart(
        val backup: SmartScenarioBackup,
        val imageEntries: Map<String, String>,
        override val screenSizeMismatch: Boolean,
    ) : DecodedScenario

    data class Dumb(
        val backup: DumbScenarioBackup,
        override val screenSizeMismatch: Boolean,
    ) : DecodedScenario
}
