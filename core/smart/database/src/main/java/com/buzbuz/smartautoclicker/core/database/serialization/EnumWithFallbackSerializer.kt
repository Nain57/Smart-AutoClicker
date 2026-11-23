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
package com.buzbuz.smartautoclicker.core.database.serialization

import android.util.Log

import com.buzbuz.smartautoclicker.core.database.entity.BroadcastSourceType
import com.buzbuz.smartautoclicker.core.database.entity.IntentTargetType

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/** Adding a target doesn't change the database version, so a backup can contain one unknown to this version. */
internal object IntentTargetTypeSerializer : EnumWithFallbackSerializer<IntentTargetType>(
    serialName = "IntentTargetType",
    values = IntentTargetType.entries,
    fallback = IntentTargetType.RAW,
)

/** Adding a source doesn't change the database version, so a backup can contain one unknown to this version. */
internal object BroadcastSourceTypeSerializer : EnumWithFallbackSerializer<BroadcastSourceType>(
    serialName = "BroadcastSourceType",
    values = BroadcastSourceType.entries,
    fallback = BroadcastSourceType.RAW,
)

/** Serializes an enum by its name, reading the unknown names as [fallback] instead of failing the deserialization. */
internal sealed class EnumWithFallbackSerializer<T : Enum<T>>(
    serialName: String,
    private val values: List<T>,
    private val fallback: T,
) : KSerializer<T> {

    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor(serialName, PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: T) =
        encoder.encodeString(value.name)

    override fun deserialize(decoder: Decoder): T {
        val name = decoder.decodeString()
        return values.find { it.name == name } ?: let {
            Log.w(TAG, "Unknown ${descriptor.serialName} $name, using $fallback")
            fallback
        }
    }
}

private const val TAG = "EnumWithFallbackSerializer"
