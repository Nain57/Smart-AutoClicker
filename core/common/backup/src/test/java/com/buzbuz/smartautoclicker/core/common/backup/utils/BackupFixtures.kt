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
package com.buzbuz.smartautoclicker.core.common.backup.utils

import android.content.ContentResolver
import android.graphics.Point
import android.net.Uri

import com.buzbuz.smartautoclicker.core.common.backup.internal.dumb.DumbScenarioBackup
import com.buzbuz.smartautoclicker.core.common.backup.internal.dumb.DumbScenarioSerializer
import com.buzbuz.smartautoclicker.core.common.backup.internal.file.BackupFileInfoReader
import com.buzbuz.smartautoclicker.core.common.backup.internal.model.BackupContentImpl
import com.buzbuz.smartautoclicker.core.common.backup.internal.reader.BackupReader
import com.buzbuz.smartautoclicker.core.common.backup.internal.smart.ScenarioSerializer
import com.buzbuz.smartautoclicker.core.common.backup.model.BackupReadResult
import com.buzbuz.smartautoclicker.core.common.backup.model.ScenarioKey
import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartBackupScenario
import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartScenarioBackup
import com.buzbuz.smartautoclicker.core.dumb.data.database.DUMB_DATABASE_VERSION
import com.buzbuz.smartautoclicker.core.dumb.data.database.DumbScenarioWithActions

import io.mockk.every

import java.io.ByteArrayOutputStream

internal val TEST_SCREEN_SIZE = Point(1080, 2400)
internal val TEST_CONDITION_CONTENT = byteArrayOf(1, 2, 3, 4)

internal fun smartKey(id: Long): ScenarioKey = ScenarioKey(ScenarioKey.Type.SMART, id)
internal fun dumbKey(id: Long): ScenarioKey = ScenarioKey(ScenarioKey.Type.DUMB, id)

/** Zip entry name of a smart scenario json, in the folder of the scenario. */
internal fun smartJsonEntry(id: Long): String = "$id/$id.json"
/** Zip entry name of a dumb scenario json, in the folder of the scenario. */
internal fun dumbJsonEntry(id: Long): String = "dumb-$id/$id.json"
/** Zip entry name of a condition image, in the folder of the smart scenario. */
internal fun conditionEntry(scenarioId: Long, conditionId: Long): String = "$scenarioId/${conditionFileName(conditionId)}"

internal fun FakeSmartScenarioBackupCodec.jsonOf(
    scenario: SmartBackupScenario,
    screenSize: Point = TEST_SCREEN_SIZE,
): ByteArray =
    encodeToBytes(SmartScenarioBackup(version, screenSize.x, screenSize.y, scenario))

internal fun DumbScenarioWithActions.toJson(screenSize: Point = TEST_SCREEN_SIZE): ByteArray =
    ByteArrayOutputStream().use { output ->
        DumbScenarioSerializer().serialize(
            DumbScenarioBackup(DUMB_DATABASE_VERSION, screenSize.x, screenSize.y, this),
            output,
        )
        output.toByteArray()
    }

/** No file information from the provider: name and location come from the uri only. */
internal fun ContentResolver.mockNoFileInfo() {
    every { query(any(), any(), any(), any(), any()) } returns null
}

internal fun createBackupReader(contentResolver: ContentResolver, codec: FakeSmartScenarioBackupCodec): BackupReader =
    BackupReader(
        contentResolver = contentResolver,
        fileInfoReader = BackupFileInfoReader(contentResolver),
        smartSerializer = ScenarioSerializer(codec),
        dumbSerializer = DumbScenarioSerializer(),
    )

internal suspend fun BackupReader.readContent(uri: Uri, screenSize: Point = TEST_SCREEN_SIZE): BackupContentImpl =
    (read(uri, screenSize) as BackupReadResult.Success).content as BackupContentImpl
