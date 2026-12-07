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

import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import androidx.core.content.ContextCompat

/**
 * Launch the system screen capture permission screen.
 *
 * @param forceEntireScreen true to prevent the user from selecting a single app to share, when supported.
 * @return false if the projection permission screen can't be displayed. There is no way to use the app then.
 */
fun ActivityResultLauncher<Intent>.launchScreenCapture(context: Context, forceEntireScreen: Boolean): Boolean {
    val projectionManager = ContextCompat.getSystemService(context, MediaProjectionManager::class.java) ?: return false

    // The component name defined in com.android.internal.R.string.config_mediaProjectionPermissionDialogComponent
    // specifying the dialog to start to request the permission is invalid on some devices (Chinese Honor6X Android 10).
    return try {
        Log.i(TAG, "Requesting MediaProjection")
        launch(projectionManager.createScreenCaptureIntentCompat(forceEntireScreen))
        true
    } catch (ex: Exception) {
        Log.e(TAG, "Can't start projection permission screen", ex)
        false
    }
}

/** @param forceEntireScreen true to prevent the user from selecting a single app to share, when supported. */
fun MediaProjectionManager.createScreenCaptureIntentCompat(forceEntireScreen: Boolean): Intent =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM && forceEntireScreen)
        createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
    else createScreenCaptureIntent()

private const val TAG = "ScreenCaptureLauncher"
