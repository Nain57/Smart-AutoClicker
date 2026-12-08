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

import com.buzbuz.smartautoclicker.core.common.backup.internal.base.ScenarioBackupSerializer
import com.buzbuz.smartautoclicker.core.common.backup.internal.base.ScenarioDecodeResult

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Writes a zip file containing the provided entries, in the map order. A null content creates a directory entry.
 * @param entryTimeMs the modification time of all entries, the current time if null.
 */
internal fun File.writeZip(entries: Map<String, ByteArray?>, entryTimeMs: Long? = null) {
    ZipOutputStream(outputStream()).use { zipStream ->
        entries.forEach { (name, content) ->
            zipStream.putNextEntry(ZipEntry(name).apply { entryTimeMs?.let { time = it } })
            content?.let(zipStream::write)
        }
    }
}

/** Reads all entries of this zip file, mapped to their content. Directory entries are mapped to an empty array. */
internal fun File.readZipEntries(): Map<String, ByteArray> =
    ZipInputStream(inputStream()).use { it.readEntries() }

/** Reads the entry names of this zip file, in the zip order. */
internal fun File.readZipEntryNames(): List<String> =
    ZipInputStream(inputStream()).use { zipStream -> generateSequence { zipStream.nextEntry }.map { it.name }.toList() }

internal fun ByteArray.readZipEntries(): Map<String, ByteArray> =
    ZipInputStream(ByteArrayInputStream(this)).use { it.readEntries() }

private fun ZipInputStream.readEntries(): Map<String, ByteArray> = buildMap {
    generateSequence { nextEntry }.forEach { entry ->
        put(entry.name, readBytes())
    }
}

/** Executes [block] on a zip stream writing into memory, and returns the zip content. */
internal fun zipInMemory(block: (ZipOutputStream) -> Unit): ByteArray {
    val outputStream = ByteArrayOutputStream()
    ZipOutputStream(outputStream).use(block)
    return outputStream.toByteArray()
}

/** Creates a zip stream containing a single entry with the provided content, positioned on that entry. */
internal fun zipStreamOnEntry(name: String, content: ByteArray): ZipInputStream {
    val zipContent = zipInMemory { zipStream ->
        zipStream.putNextEntry(ZipEntry(name))
        zipStream.write(content)
    }

    return ZipInputStream(ByteArrayInputStream(zipContent)).apply { nextEntry }
}

/** Decodes a scenario, or returns null if it isn't [ScenarioDecodeResult.Decoded]. */
internal fun <T> ScenarioBackupSerializer<T>.deserialize(jsonStream: InputStream): T? =
    (decode(jsonStream) as? ScenarioDecodeResult.Decoded)?.backup
