/*
 * Copyright (C) 2024 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.core.common.permissions.domain.model

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log

import androidx.activity.result.ActivityResultLauncher
import androidx.core.content.edit

sealed class Permission(internal val isOptional: Boolean) {

    internal fun hasBeenRequestedBefore(context: Context): Boolean =
        context.getPermissionSharedPrefs().getBoolean(javaClass.simpleName, false)

    internal fun isOptionalAndRequestedBefore(context: Context): Boolean =
        isOptional && hasBeenRequestedBefore(context)

    /** Tells if the [Permission] is granted. */
    fun checkIfGranted(context: Context): Boolean {
        return !isRequiredForAndroidSdkVersion() || isGranted(context)
    }

    /**
     * Start the request ui flow for the permission, if required.
     * @param launcher the launcher of the Android permission dialog, used by the [Dangerous] permissions.
     */
    internal fun startRequestFlowIfNeeded(context: Context, launcher: ActivityResultLauncher<String>): Boolean {
        if (!isRequiredForAndroidSdkVersion()) return true

        val result = onStartRequestFlow(context, launcher)

        context.getPermissionSharedPrefs()
            .edit { putBoolean(this@Permission.javaClass.simpleName, true) }

        return result
    }

    protected abstract fun isGranted(context: Context): Boolean
    protected abstract fun onStartRequestFlow(context: Context, launcher: ActivityResultLauncher<String>): Boolean

    /** The permission isn't using the standard Android system, such as overlay, accessibility service ... */
    sealed class Special(isOptional: Boolean) : Permission(isOptional)

    /** The permission requires the standard Android permission dialog display. */
    sealed class Dangerous(isOptional: Boolean) : Permission(isOptional) {

        /** The Android permission string value. */
        protected abstract val permissionString: String

        /** Starts the settings allowing to grant the permission, once the Android dialog can't be displayed any more. */
        protected open fun getFallbackSettingsIntent(context: Context): Intent? = null

        override fun onStartRequestFlow(context: Context, launcher: ActivityResultLauncher<String>): Boolean {
            if (!hasBeenRequestedBefore(context)) {
                return try {
                    launcher.launch(permissionString)
                    true
                } catch (isEx: IllegalStateException) {
                    Log.e("PermissionDangerous", "Can't start permission request", isEx)
                    false
                }
            }

            getFallbackSettingsIntent(context)?.let { intent ->
                try {
                    context.startActivity(intent)
                    return true
                } catch (ex: Exception) {
                    Log.e("PermissionDangerous", "Can't start permission settings", ex)
                }
            }

            return false
        }
    }

    /** Declares a permission that should be requested only for a certain Android SDK. */
    internal interface ForApiRange {
        /** The starting API lvl, included in range. */
        val fromApiLvl: Int
            get() = ANDROID_API_LVL_MIN
        /** The ending API lvl, excluded in range. */
        val toApiLvl: Int
            get() = ANDROID_API_LVL_MAX
    }

    protected companion object {
        const val TAG = "Permission"

        private const val ANDROID_API_LVL_MIN = 0
        private const val ANDROID_API_LVL_MAX = Int.MAX_VALUE
    }

    /** Tells if the [Permission] should be requested given the current Android SDK version*/
    @SuppressLint("ObsoleteSdkInt")
    private fun isRequiredForAndroidSdkVersion(): Boolean =
        this !is ForApiRange || Build.VERSION.SDK_INT in fromApiLvl..<toApiLvl
}

/** Get the shared preferences file for the permissions. */
private fun Context.getPermissionSharedPrefs() =
    getSharedPreferences("permissions", Context.MODE_PRIVATE)
