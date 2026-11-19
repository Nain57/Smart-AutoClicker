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
package com.buzbuz.smartautoclicker.core.database.serialization.compat

import com.buzbuz.smartautoclicker.core.base.extensions.getInt
import com.buzbuz.smartautoclicker.core.base.extensions.getJsonArray
import com.buzbuz.smartautoclicker.core.base.extensions.getJsonObject
import com.buzbuz.smartautoclicker.core.base.extensions.getLong
import com.buzbuz.smartautoclicker.core.database.entity.CompleteScenario
import com.buzbuz.smartautoclicker.core.database.serialization.Deserializer

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject

/**
 * Deserializer for the JSON object version 26, with the event groups but before the condition expressions.
 *
 * The scenario has the current structure, beside the event `conditionOperator` replaced by the condition expressions.
 * It is decoded ignoring that field, and the operators are then read from the JSON to convert the events like the
 * database migration does. See [withLegacyConditionOperators].
 */
internal class CompatV26Deserializer : Deserializer() {

    private val json = Json { ignoreUnknownKeys = true }

    override fun deserialize(jsonCompleteScenario: JsonObject): CompleteScenario =
        json.decodeFromJsonElement<CompleteScenario>(jsonCompleteScenario)
            .withLegacyConditionOperators(jsonCompleteScenario.getLegacyConditionOperators())

    private fun JsonObject.getLegacyConditionOperators(): Map<Long, Int> = buildMap {
        getJsonArray("eventGroups")?.forEach { jsonCompleteGroup ->
            jsonCompleteGroup.jsonObject.getJsonArray("events")?.forEach { jsonCompleteEvent ->
                val jsonEvent = jsonCompleteEvent.jsonObject.getJsonObject("event") ?: return@forEach
                val eventId = jsonEvent.getLong("id") ?: return@forEach
                jsonEvent.getInt("conditionOperator")?.let { operator -> put(eventId, operator) }
            }
        }
    }
}
