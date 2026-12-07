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
package com.buzbuz.smartautoclicker.core.display.recorder

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Point
import android.media.projection.MediaProjectionManager

/**
 * Record the screen and provide [Bitmap] from it.
 *
 * Uses the MediaProjection API to create a VirtualDisplay not shown to the user and containing a copy of the user
 * device screen content. Every new frame displayed on the screen can then be retrieved as a [Bitmap].
 *
 * To start recording, call [startProjection] (see method documentation for permission management). This must be done
 * before any other action on this object. Once the recording isn't necessary anymore, you must stop it by calling
 * [stopProjection] in order to release all resources associated with this object.
 */
interface DisplayRecorder {

    /**
     * Start the media projection.
     *
     * Initialize all values required for screen recording. This method should be called before anything else in this
     * class. Once you are done with the screen recording, you should call [stopProjection] in order to release all
     * resources.
     *
     * Recording the screen requires the media projection permission code and its data intent, they both can be
     * retrieved using the results of the activity intent provided by [MediaProjectionManager.createScreenCaptureIntent]
     * (this Intent shows the dialog warning about screen recording privacy). Any attempt to call this method without
     * the correct screen capture intent result will leads to a crash.
     *
     * If the screen record was already started, this method will have no effect.
     *
     * @param resultCode the result code provided by the screen capture intent activity result callback.
     * @param data the data intent provided by the screen capture intent activity result callback.
     * @param stoppedListener listener called when the projection have been stopped unexpectedly.
     */
    suspend fun startProjection(resultCode: Int, data: Intent, stoppedListener: () -> Unit)

    /**
     * Start the screen record.
     * This method should not be called from the main thread, but the processing thread.
     *
     * @param displaySize the size of the display, in pixels.
     */
    suspend fun startScreenRecord(displaySize: Point)

    /** Resize the recorded display, if the screen record is started. */
    suspend fun resizeDisplay(displaySize: Point)

    /** @return false if the device can't provide frames from the screen capture, true if it can. */
    suspend fun validateScreenCapture(): Boolean

    /** @return the last image of the screen, or null if they have been processed. */
    suspend fun acquireLatestBitmap(): Bitmap?

    /** @return the last image of the screen, waiting for one to be available. Null if none were received in time. */
    suspend fun takeScreenshot(): Bitmap?

    /**
     * Stop the screen recording.
     * This method should not be called from the main thread, but the processing thread.
     */
    suspend fun stopScreenRecord()

    /**
     * Stop the media projection previously started with [startProjection].
     *
     * This method will free/close any resources related to screen recording. If the screen record wasn't started,
     * this method will have no effect.
     */
    suspend fun stopProjection()
}
