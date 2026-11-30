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
package com.buzbuz.smartautoclicker.core.database.backup

import android.content.Context
import android.util.Log

import com.buzbuz.smartautoclicker.core.base.extensions.getInt
import com.buzbuz.smartautoclicker.core.base.extensions.getJsonObject
import com.buzbuz.smartautoclicker.core.base.extensions.getString
import com.buzbuz.smartautoclicker.core.database.ClickDatabase
import com.buzbuz.smartautoclicker.core.database.DATABASE_VERSION
import com.buzbuz.smartautoclicker.core.database.serialization.DeserializerFactory
import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartBackupScenario
import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartScenarioBackup
import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartScenarioBackupDecodeResult
import com.buzbuz.smartautoclicker.core.domain.SmartScenarioBackupCodec

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.encodeToStream
import kotlinx.serialization.json.jsonObject

import java.io.InputStream
import java.io.OutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Serializer/Deserializer for database scenarios (json).
 * It (tries to) handles the compatibility by deserializing manually if the version isn't the same.
 */
@OptIn(ExperimentalSerializationApi::class)
@Singleton
internal class RoomSmartScenarioBackupCodec @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: ClickDatabase,
) : SmartScenarioBackupCodec {

    private val json = Json { ignoreUnknownKeys = true }

    override val version: Int = DATABASE_VERSION

    override suspend fun getBackupScenario(scenarioId: Long): SmartBackupScenario? =
        database.scenarioDao().getCompleteScenario(scenarioId)?.let(::EntitySmartBackupScenario)

    override fun encode(backup: SmartScenarioBackup, outputStream: OutputStream) {
        val scenario = backup.scenario as? EntitySmartBackupScenario
            ?: throw IllegalArgumentException("Scenario must be provided by this codec: ${backup.scenario}")

        Json.encodeToStream(
            ScenarioBackupJson(
                version = backup.version,
                screenWidth = backup.screenWidth,
                screenHeight = backup.screenHeight,
                scenario = scenario.entity,
            ),
            outputStream,
        )
    }

    override fun decode(inputStream: InputStream): SmartScenarioBackupDecodeResult {
        Log.d(TAG, "Deserializing smart scenario")

        val jsonBackup = try {
            json.parseToJsonElement(inputStream.readBytes().toString(Charsets.UTF_8)).jsonObject
        } catch (ex: IllegalArgumentException) {
            Log.w(TAG, "Can't parse scenario json.", ex)
            return SmartScenarioBackupDecodeResult.Unreadable(scenarioName = null)
        }

        val version = jsonBackup.getInt("version", true) ?: -1
        val jsonScenario = jsonBackup.getJsonObject("scenario", true)
        val scenarioName = jsonScenario?.getJsonObject("scenario")?.getString("name")

        if (version > DATABASE_VERSION) {
            Log.w(TAG, "Can't deserialize scenario, version $version is newer than $DATABASE_VERSION.")
            return SmartScenarioBackupDecodeResult.NewerVersion(version, scenarioName)
        }

        val backupScenario = try {
            jsonScenario
                ?.let { DeserializerFactory.create(context, version)?.deserializeCompleteScenario(it) }
                ?.let(::EntitySmartBackupScenario)
                ?.also { it.content }
        } catch (ex: RuntimeException) {
            Log.w(TAG, "Can't deserialize scenario.", ex)
            null
        }

        if (backupScenario == null) {
            Log.w(TAG, "Can't deserialize scenario.")
            return SmartScenarioBackupDecodeResult.Unreadable(scenarioName)
        }

        return SmartScenarioBackupDecodeResult.Decoded(
            SmartScenarioBackup(
                version = version,
                screenWidth = jsonBackup.getInt("screenWidth") ?: 0,
                screenHeight = jsonBackup.getInt("screenHeight") ?: 0,
                scenario = backupScenario,
            )
        )
    }
}

/** Tag for logs. */
private const val TAG = "SmartScenarioBackupCodec"
