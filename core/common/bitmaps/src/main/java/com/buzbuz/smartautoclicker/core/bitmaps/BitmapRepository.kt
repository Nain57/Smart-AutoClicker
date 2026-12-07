/*
 * Copyright (C) 2025 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.core.bitmaps

import android.graphics.Bitmap
import com.buzbuz.smartautoclicker.core.base.Dumpable
import com.buzbuz.smartautoclicker.core.base.FILE_EXTENSION_PNG

/**
 * Manages the bitmaps for the application.
 *
 * Image condition bitmaps are stored as PNG files in the application files directory, and referenced by their path
 * relative to it. Loaded bitmaps are kept in a memory cache, shared with the display recorder bitmaps.
 */
interface BitmapRepository : Dumpable {

    /**
     * Save the provided bitmap into the persistent memory.
     * The file name is derived from the bitmap content: if an identical bitmap is already saved, does nothing.
     *
     * @param bitmap the bitmap to be saved on the persistent memory.
     * @param prefix the prefix of the file name, usually [CONDITION_FILE_PREFIX].
     *
     * @return the path of the bitmap.
     */
    suspend fun saveImageConditionBitmap(bitmap: Bitmap, prefix: String) : String

    /**
     * Load a bitmap.
     * If it was already loaded, returns immediately with the value from the cache. If not, load it from the persistent
     * memory, downsampled as close as possible to the requested size without being smaller.
     *
     * @param path the path of the bitmap.
     * @param width the width of the bitmap.
     * @param height the height of the bitmap.
     *
     * @return the loaded bitmap, or null if the path is invalid
     */
    suspend fun getImageConditionBitmap(path: String, width: Int, height: Int) : Bitmap?

    /**
     * Get the bitmap for the display recorder.
     * The same bitmap instance is returned for a given size while it stays in the cache, allowing to reuse it for
     * each captured frame.
     *
     * @param width the width of the bitmap.
     * @param height the height of the bitmap.
     *
     * @return the bitmap for the display recorder.
     * @throws IllegalStateException if the bitmap can't be created.
     */
    fun getDisplayRecorderBitmap(width: Int, height: Int): Bitmap

    /**
     * Delete the specified bitmaps from the persistent memory.
     *
     * @param paths the paths of the bitmaps to be deleted.
     */
    suspend fun deleteImageConditionBitmaps(paths: List<String>)

    /**
     * Migrate the provided legacy bitmap (raw pixel data, pre 3.4.0) into the PNG format.
     * The legacy file is deleted once loaded.
     *
     * @param path the path of the bitmap to be migrated.
     * @param width the width of the bitmap.
     * @param height the height of the bitmap.
     *
     * @return the path of the migrated bitmap, or null if the legacy bitmap can't be loaded.
     */
    suspend fun migrateImageConditionBitmap(path: String, width: Int, height: Int): String?

    /** Clear the cache of bitmaps. */
    fun clearCache()

    /**
     * Resize the cache to hold the bitmaps used during a detection session.
     * The final size is bounded to keep the memory footprint reasonable.
     *
     * @param requiredBytes the total size of the bitmaps accessed on each detection loop.
     */
    fun resizeCacheForDetection(requiredBytes: Long)

    /** Restore the default cache size, used when no detection is running. */
    fun resetCacheSize()
}

/** The prefix appended to all bitmap file names. */
const val CONDITION_FILE_PREFIX = "Condition_"
/** File extension for all image conditions */
const val CONDITION_FILE_EXTENSION = FILE_EXTENSION_PNG
