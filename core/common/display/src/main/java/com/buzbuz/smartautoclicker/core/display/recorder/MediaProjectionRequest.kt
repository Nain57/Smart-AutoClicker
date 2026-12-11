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
import androidx.activity.ComponentActivity

import com.buzbuz.smartautoclicker.core.display.internal.recorder.MediaProjectionRequestImpl

/**
 * Handles the request for MediaProjection.
 * A wrapper over [ScreenCaptureRequest], with the result listeners defined for each request.
 *
 * - First [registerForActivityResult] should be called in the onCreate method of your activity.
 * - Then call [showMediaProjectionWarning] to display the projection dialog and define your request results callbacks.
 */
interface MediaProjectionRequest {

    /**
     * Register the activity result callback for the projection request.
     * Must be called before the [activity] is started, typically in its onCreate.
     *
     * @param activity the activity displaying the projection request.
     */
    fun registerForActivityResult(activity: ComponentActivity)

    /**
     * Show the system dialog warning the user about the screen capture, and asking for the projection permission.
     * [registerForActivityResult] must have been called before.
     *
     * @param forceEntireScreen true to prevent the user from selecting a single app to share, when supported.
     * @param onSuccess called when the user accepted the projection, with the result code and data intent to provide
     * to [DisplayRecorder.startProjection].
     * @param onFailure called when the user refused the projection.
     * @param onError called when the projection dialog can't be displayed on this device. There is no way to use the
     * screen capture then.
     */
    fun showMediaProjectionWarning(
        forceEntireScreen: Boolean,
        onSuccess: (resultCode: Int, data: Intent) -> Unit,
        onFailure: () -> Unit,
        onError: () -> Unit,
    )
}

/** Creates a new [MediaProjectionRequest], bound to the lifecycle of the activity it is registered on. */
fun MediaProjectionRequest(): MediaProjectionRequest = MediaProjectionRequestImpl()
