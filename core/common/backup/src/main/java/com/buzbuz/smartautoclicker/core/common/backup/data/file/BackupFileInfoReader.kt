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
package com.buzbuz.smartautoclicker.core.common.backup.data.file

import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.util.Log

import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupFileInfo

/** Reads the information of a backup file from its provider. Every value is best effort. */
internal class BackupFileInfoReader(private val contentResolver: ContentResolver) {

    /**
     * @param uri the uri of the file.
     * @param createdAtMs the creation time of the backup, if known. The last modification time of the document is
     *   used if null.
     */
    fun read(uri: Uri, createdAtMs: Long? = null): BackupFileInfo {
        var name: String? = null
        var size: Long? = null
        query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)) { cursor ->
            name = cursor.getStringOrNull(OpenableColumns.DISPLAY_NAME)
            size = cursor.getLongOrNull(OpenableColumns.SIZE)
        }

        var lastModified: Long? = null
        if (createdAtMs == null) {
            query(uri, arrayOf(DocumentsContract.Document.COLUMN_LAST_MODIFIED)) { cursor ->
                lastModified = cursor.getLongOrNull(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                    ?.takeIf { it > 0 }
            }
        }

        return BackupFileInfo(
            uri = uri,
            name = name?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment?.substringAfterLast('/') ?: "",
            sizeBytes = size,
            createdAtMs = createdAtMs ?: lastModified,
            location = documentLocation(uri),
        )
    }

    private fun query(uri: Uri, projection: Array<String>, onRow: (Cursor) -> Unit) {
        try {
            contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) onRow(cursor)
            }
        } catch (ex: Exception) {
            // Providers are free to throw for an unknown column, or after a permission loss.
            Log.w(TAG, "Can't query ${projection.joinToString()} for $uri", ex)
        }
    }

    private fun Cursor.getStringOrNull(column: String): String? {
        val index = getColumnIndex(column)
        return if (index < 0 || isNull(index)) null else getString(index)
    }

    private fun Cursor.getLongOrNull(column: String): Long? {
        val index = getColumnIndex(column)
        return if (index < 0 || isNull(index)) null else getLong(index)
    }
}

/**
 * Get the folder of a document from its uri, for the providers whose document id contains the path.
 * @return the folder path relative to the storage volume, empty for the volume root, or null if unknown.
 */
internal fun documentLocation(uri: Uri): String? {
    val documentId = try {
        DocumentsContract.getDocumentId(uri)
    } catch (ex: IllegalArgumentException) {
        Log.d(TAG, "Not a document uri: $uri", ex)
        return null
    }

    val filePath = when (uri.authority) {
        // Document id is "volume:path/to/file"
        AUTHORITY_EXTERNAL_STORAGE ->
            documentId.substringAfter(':', missingDelimiterValue = "").takeIf { it.isNotEmpty() }

        // Document id is "raw:/absolute/path/to/file" for files created through the raw path, an opaque id otherwise
        AUTHORITY_DOWNLOADS ->
            documentId.takeIf { it.startsWith(RAW_DOCUMENT_ID_PREFIX) }
                ?.removePrefix(RAW_DOCUMENT_ID_PREFIX)
                ?.let(::relativeToStorageVolume)

        else -> null
    } ?: return null

    return filePath.trim('/').substringBeforeLast('/', missingDelimiterValue = "")
}

private fun relativeToStorageVolume(absolutePath: String): String? {
    val match = STORAGE_VOLUME_PATH_REGEX.find(absolutePath) ?: return null
    return absolutePath.substring(match.range.last + 1)
}

private const val AUTHORITY_EXTERNAL_STORAGE = "com.android.externalstorage.documents"
private const val AUTHORITY_DOWNLOADS = "com.android.providers.downloads.documents"
private const val RAW_DOCUMENT_ID_PREFIX = "raw:"
/** Matches "/storage/emulated/0/" or "/storage/XXXX-XXXX/" at the start of a path. */
private val STORAGE_VOLUME_PATH_REGEX = """^/storage/(emulated/[0-9]+|[^/]+)/""".toRegex()

private const val TAG = "BackupFileInfoReader"
