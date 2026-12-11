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
package com.buzbuz.smartautoclicker.core.display.internal.recorder

import android.app.Activity.RESULT_OK
import android.content.Intent
import androidx.activity.ComponentActivity

import com.buzbuz.smartautoclicker.core.display.recorder.MediaProjectionRequest
import com.buzbuz.smartautoclicker.core.display.recorder.ScreenCaptureRequest


internal class MediaProjectionRequestImpl : MediaProjectionRequest {

    private lateinit var screenCaptureRequest: ScreenCaptureRequest

    private var successListener: ((resultCode: Int, data: Intent) -> Unit)? = null
    private var failureListener: (() -> Unit)? = null

    override fun registerForActivityResult(activity: ComponentActivity) {
        screenCaptureRequest = ScreenCaptureRequest(activity, ::onResult)
    }

    override fun showMediaProjectionWarning(
        forceEntireScreen: Boolean,
        onSuccess: (resultCode: Int, data: Intent) -> Unit,
        onFailure: () -> Unit,
        onError: () -> Unit,
    ) {
        successListener = onSuccess
        failureListener = onFailure
        if (screenCaptureRequest.launch(forceEntireScreen)) return

        successListener = null
        failureListener = null
        onError()
    }

    private fun onResult(resultCode: Int, data: Intent?) {
        if (resultCode == RESULT_OK && data != null) {
            successListener?.invoke(resultCode, data)
        } else {
            failureListener?.invoke()
        }

        successListener = null
        failureListener = null
    }
}
