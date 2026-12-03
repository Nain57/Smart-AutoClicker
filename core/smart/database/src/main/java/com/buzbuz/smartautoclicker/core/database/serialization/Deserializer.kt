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
package com.buzbuz.smartautoclicker.core.database.serialization

import android.content.Context
import android.os.Build
import android.util.Log

import com.buzbuz.smartautoclicker.core.database.DATABASE_VERSION
import com.buzbuz.smartautoclicker.core.database.R
import com.buzbuz.smartautoclicker.core.database.entity.CompleteScenario
import com.buzbuz.smartautoclicker.core.database.serialization.compat.CompatDeserializer
import com.buzbuz.smartautoclicker.core.database.serialization.compat.CompatV11Deserializer
import com.buzbuz.smartautoclicker.core.database.serialization.compat.CompatV13Deserializer
import com.buzbuz.smartautoclicker.core.database.serialization.compat.CompatV20Deserializer
import com.buzbuz.smartautoclicker.core.database.serialization.compat.CompatV24Deserializer
import com.buzbuz.smartautoclicker.core.database.serialization.compat.CompatV26Deserializer
import com.buzbuz.smartautoclicker.core.database.serialization.compat.CompatV27Deserializer
import com.buzbuz.smartautoclicker.core.database.serialization.compat.CompatV28Deserializer
import com.buzbuz.smartautoclicker.core.database.serialization.compat.LegacyEventGroupNames
import com.buzbuz.smartautoclicker.core.database.serialization.unsupported.filterUnsupportedFeatures

import kotlinx.serialization.json.JsonObject


internal object DeserializerFactory {

    /**
     * @param context the Android context, used to get the localized names of the event groups created when
     *                deserializing a scenario from before the event groups.
     * @param databaseVersion the database version of the scenario json object.
     */
    fun create(context: Context, databaseVersion: Int): Deserializer? {
        if (databaseVersion < VERSION_MINIMUM) {
            Log.w(TAG, "Json object version not supported, minimum=$VERSION_MINIMUM, actual=$databaseVersion")
            return null
        }
        if (databaseVersion > VERSION_UP_TO_DATE) {
            Log.w(TAG, "Json object version not supported, maximum=$VERSION_UP_TO_DATE, actual=$databaseVersion")
            return null
        }
        if (databaseVersion == VERSION_UP_TO_DATE) return KotlinDeserializer()
        if (databaseVersion >= VERSION_INTENT_TARGETS_UPDATE) return CompatV28Deserializer()
        if (databaseVersion >= VERSION_CONDITION_EXPRESSIONS_UPDATE) return CompatV27Deserializer()
        if (databaseVersion >= VERSION_EVENT_GROUPS_UPDATE) return CompatV26Deserializer()

        val legacyEventGroupNames = LegacyEventGroupNames(
            trigger = context.getString(R.string.migration_event_group_name_trigger),
            screen = context.getString(R.string.migration_event_group_name_screen),
        )

        return when {
            databaseVersion < VERSION_DETECTION_QUALITY_UPDATE -> CompatV11Deserializer(legacyEventGroupNames)
            databaseVersion < VERSION_ADVANCED_AUTOMATION_UPDATE -> CompatV13Deserializer(legacyEventGroupNames)
            databaseVersion < VERSION_COUNTER_TYPE_UPDATE -> CompatV20Deserializer(legacyEventGroupNames)
            databaseVersion < VERSION_GESTURE_UPDATE -> CompatV24Deserializer(legacyEventGroupNames)
            else -> CompatDeserializer(legacyEventGroupNames)
        }
    }

    /** Maximum json object version supported. */
    private const val VERSION_UP_TO_DATE = DATABASE_VERSION
    /** Intent targets and broadcast sources version, the last one before the event execution flow. */
    private const val VERSION_INTENT_TARGETS_UPDATE = 28
    /** Condition expressions version, the last one before the intent targets and the broadcast sources. */
    private const val VERSION_CONDITION_EXPRESSIONS_UPDATE = 27
    /** Event groups version, the last one before the condition expressions. */
    private const val VERSION_EVENT_GROUPS_UPDATE = 26
    /** Multitouch gesture version. */
    private const val VERSION_GESTURE_UPDATE = 24
    /** Number & Text detection update. */
    private const val VERSION_COUNTER_TYPE_UPDATE = 20
    /** Trigger events update version. */
    private const val VERSION_ADVANCED_AUTOMATION_UPDATE = 13
    /** Scenario detection quality revision update version. */
    private const val VERSION_DETECTION_QUALITY_UPDATE = 11
    /** Minimal supported json object version. */
    private const val VERSION_MINIMUM = 8

    /** Tag for logs. */
    private const val TAG = "ScenarioDeserializerFactory"
}

internal abstract class Deserializer {

    /** Deserialize a complete scenario, and remove from it everything the device can't execute. */
    fun deserializeCompleteScenario(jsonCompleteScenario: JsonObject): CompleteScenario =
        deserialize(jsonCompleteScenario).filterUnsupportedFeatures()


    /** Deserialize a complete scenario from a json of the versions handled by this deserializer. */
    protected abstract fun deserialize(jsonCompleteScenario: JsonObject): CompleteScenario

    private companion object {
        /** Tag for logs. */
        const val TAG = "Deserializer"
    }
}