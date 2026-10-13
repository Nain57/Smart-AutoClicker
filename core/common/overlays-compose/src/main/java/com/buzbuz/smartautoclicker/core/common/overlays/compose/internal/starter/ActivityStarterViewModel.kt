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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.starter

import android.content.Context
import android.util.Log

import androidx.annotation.MainThread
import androidx.lifecycle.ViewModel

import com.buzbuz.smartautoclicker.core.base.extensions.safeStartActivity
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.ActivityStarterDestination

/**
 * Scoped to the entry of the [ActivityStarterDestination]: the entry can leave the composition and come back while
 * being in the back stack, the Activity must not be started again then.
 */
internal class ActivityStarterViewModel : ViewModel() {

    private var isStartRequested: Boolean = false

    @MainThread
    fun startActivityOnce(context: Context, destination: ActivityStarterDestination) {
        if (isStartRequested) return
        isStartRequested = true

        if (context.safeStartActivity(destination.intent)) return

        val fallback = destination.fallbackIntent
        if (fallback != null && context.safeStartActivity(fallback)) return

        Log.e(TAG, "Can't start any of the activities")
    }
}

private const val TAG = "ActivityStarterViewModel"
