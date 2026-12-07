/*
 * Copyright (C) 2023 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.core.display.internal.recorder

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Point
import android.hardware.display.VirtualDisplay
import android.util.Log
import androidx.annotation.MainThread

import com.buzbuz.smartautoclicker.core.display.recorder.DisplayRecorder

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds

@MainThread
@Singleton
internal class DisplayRecorderImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val mediaProjectionProxy: MediaProjectionProxy,
    private val imageReaderProxy: ImageReaderProxy,
) : DisplayRecorder {

    /** Synchronization mutex. */
    private val mutex = Mutex()

    /** Virtual display capturing the content of the screen. */
    private var virtualDisplay: VirtualDisplay? = null
    /** Listener to notify upon projection ends. */
    private var stopListener: (() -> Unit)? = null

    override suspend fun startProjection(resultCode: Int, data: Intent, stoppedListener: () -> Unit): Unit = mutex.withLock {
        if (mediaProjectionProxy.isMediaProjectionStarted()) {
            Log.w(TAG, "Attempting to start media projection while already started.")
            return@withLock
        }

        Log.d(TAG, "Start media projection")

        if (!mediaProjectionProxy.startMediaProjection(context, resultCode, data, stoppedListener)) {
            Log.e(TAG, "Failed to start media projection")
            stoppedListener()
        }
    }

    override suspend fun startScreenRecord(displaySize: Point): Unit = mutex.withLock {
        if (!mediaProjectionProxy.isMediaProjectionStarted() || virtualDisplay != null) {
            Log.w(TAG, "Attempting to start screen record while already started.")
            return
        }

        Log.i(TAG, "Start screen record with display size $displaySize")

        imageReaderProxy.resize(displaySize)
        virtualDisplay = mediaProjectionProxy.createVirtualDisplay(
            displaySize = displaySize,
            densityDpi = context.resources.configuration.densityDpi,
            surface = imageReaderProxy.surface,
        )
    }

    override suspend fun resizeDisplay(displaySize: Point): Unit = mutex.withLock {
        val vDisplay = virtualDisplay ?: return

        Log.i(TAG, "Resizing virtual display to $displaySize")

        imageReaderProxy.resize(displaySize)
        vDisplay.surface = imageReaderProxy.surface
        vDisplay.resize(
            displaySize.x,
            displaySize.y,
            context.resources.configuration.densityDpi,
        )
    }

    override suspend fun validateScreenCapture(): Boolean {
        val startTimeMs = System.currentTimeMillis()
        while (System.currentTimeMillis() < startTimeMs + SCREEN_CAPTURE_VALIDATION_TIMEOUT_MS) {
            try {
                if (acquireLatestBitmap() != null) return true
                delay(SCREEN_CAPTURE_VALIDATION_RETRY_DELAY_MS.milliseconds)
            } catch (captureEx: ScreenCaptureException) {
                Log.e(TAG, "Screen capture is not supported on this device", captureEx)
                return false
            }
        }

        return true
    }

    override suspend fun acquireLatestBitmap(): Bitmap? = mutex.withLock {
        imageReaderProxy.getLastFrame()
    }

    override suspend fun takeScreenshot(): Bitmap? {
        var result: Bitmap?
        val startTimeMs: Long = System.currentTimeMillis()

        do {
            result = imageReaderProxy.getLastFrame()
            if (result == null) delay(40.milliseconds)

        } while (result == null && System.currentTimeMillis() < (startTimeMs + SCREEN_CAPTURE_SCREENSHOT_TIMEOUT_MS))

        return result
    }

    override suspend fun stopScreenRecord(): Unit = mutex.withLock {
        Log.d(TAG, "Stop screen record")

        virtualDisplay?.apply {
            release()
            virtualDisplay = null
        }
        imageReaderProxy.close()
    }

    override suspend fun stopProjection() {
        Log.d(TAG, "Stop media projection")

        stopScreenRecord()

        mutex.withLock {
            mediaProjectionProxy.stopMediaProjection()
        }
    }
}

/** How long to wait for the first valid frame when validating screen capture support, in milliseconds. */
private const val SCREEN_CAPTURE_SCREENSHOT_TIMEOUT_MS = 2000L
/** How long to wait for the first valid frame when validating screen capture support, in milliseconds. */
private const val SCREEN_CAPTURE_VALIDATION_TIMEOUT_MS = 2000L
/** Polling interval between frame acquisition attempts during screen capture validation, in milliseconds. */
private const val SCREEN_CAPTURE_VALIDATION_RETRY_DELAY_MS = 20L

/** Tag for logs. */
private const val TAG = "DisplayRecorder"