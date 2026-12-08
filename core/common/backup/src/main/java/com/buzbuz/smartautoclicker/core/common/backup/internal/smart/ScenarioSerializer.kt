/*
 * Copyright (C) 2024 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.core.common.backup.internal.smart

import com.buzbuz.smartautoclicker.core.common.backup.internal.base.ScenarioBackupSerializer
import com.buzbuz.smartautoclicker.core.common.backup.internal.base.ScenarioDecodeResult
import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartScenarioBackup
import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartScenarioBackupDecodeResult
import com.buzbuz.smartautoclicker.core.domain.SmartScenarioBackupCodec

import java.io.InputStream
import java.io.OutputStream

/** Serializer/Deserializer for smart scenarios, delegating the backup format to the [SmartScenarioBackupCodec]. */
internal class ScenarioSerializer(
    private val codec: SmartScenarioBackupCodec,
) : ScenarioBackupSerializer<SmartScenarioBackup> {

    override fun serialize(scenarioBackup: SmartScenarioBackup, outputStream: OutputStream) =
        codec.encode(scenarioBackup, outputStream)

    override fun decode(jsonStream: InputStream): ScenarioDecodeResult<SmartScenarioBackup> =
        when (val result = codec.decode(jsonStream)) {
            is SmartScenarioBackupDecodeResult.Decoded -> ScenarioDecodeResult.Decoded(result.backup)
            is SmartScenarioBackupDecodeResult.NewerVersion ->
                ScenarioDecodeResult.NewerVersion(result.version, result.scenarioName)
            is SmartScenarioBackupDecodeResult.Unreadable -> ScenarioDecodeResult.Damaged(result.scenarioName)
        }
}
