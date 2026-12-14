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
package com.buzbuz.smartautoclicker.core.common.overlays.internal.window.menu

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Point
import android.util.Log

import androidx.annotation.VisibleForTesting
import androidx.core.content.edit
import com.buzbuz.smartautoclicker.core.base.Dumpable
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.PrintWriter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class OverlayMenuPositionDataSource @Inject constructor(
    @ApplicationContext context: Context,
): Dumpable {

    internal companion object {
        /** Name of the preference file. */
        @VisibleForTesting const val PREFERENCE_NAME = "OverlayMenuController"

        /** Preference key referring to the landscape X position shared by all menus in the previous versions. */
        @VisibleForTesting const val PREFERENCE_LEGACY_MENU_X_LANDSCAPE_KEY = "Menu_X_Landscape_Position"
        /** Preference key referring to the landscape Y position shared by all menus in the previous versions. */
        @VisibleForTesting const val PREFERENCE_LEGACY_MENU_Y_LANDSCAPE_KEY = "Menu_Y_Landscape_Position"
        /** Preference key referring to the portrait X position shared by all menus in the previous versions. */
        @VisibleForTesting const val PREFERENCE_LEGACY_MENU_X_PORTRAIT_KEY = "Menu_X_Portrait_Position"
        /** Preference key referring to the portrait Y position shared by all menus in the previous versions. */
        @VisibleForTesting const val PREFERENCE_LEGACY_MENU_Y_PORTRAIT_KEY = "Menu_Y_Portrait_Position"

        /** @return the preference key of the X position of the menu identified by [menuKey]. */
        @VisibleForTesting
        fun menuXPreferenceKey(menuKey: String, orientation: Int): String =
            "MenuPosition_${menuKey}_${orientation.toOrientationName()}_X"

        /** @return the preference key of the Y position of the menu identified by [menuKey]. */
        @VisibleForTesting
        fun menuYPreferenceKey(menuKey: String, orientation: Int): String =
            "MenuPosition_${menuKey}_${orientation.toOrientationName()}_Y"

        private fun Int.toOrientationName(): String =
            if (this == Configuration.ORIENTATION_LANDSCAPE) "Landscape" else "Portrait"
    }

    /** The shared preference storing the position of the menus in order to save/restore the last user positions. */
    private val sharedPreferences: SharedPreferences =
        context.getSharedPreferences(PREFERENCE_NAME, Context.MODE_PRIVATE)

    private val onLockPositionChangedListeners: MutableSet<(Point?) -> Unit> = mutableSetOf()

    /**
     * Tells if the position have been locked by [lockPosition].
     * If not null, the position will not change until [unlockPosition] is called.
     */
    private var lockedMenuPosition: Point? = null

    private var lastLoadedMenuKey: String? = null
    private var lastLoadedOrientation: Int? = null
    private var lastLoadedPosition: Point? = null

    /**
     * Load the last user position of a menu for an orientation, if any. While locked, the locked position.
     *
     * @param menuKey identifies the menu, see MenuDestination.menuPositionKey.
     * @param orientation the orientation to load the position for.
     * @param useLegacyFallback true to load the position shared by all menus in the previous versions, if this menu
     *                          has none for this orientation.
     */
    fun loadMenuPosition(menuKey: String, orientation: Int, useLegacyFallback: Boolean = false): Point? {
        lockedMenuPosition?.let { lockedPosition ->
            return lockedPosition
        }
        if (!orientation.isSupported()) return null

        lastLoadedMenuKey = menuKey
        lastLoadedOrientation = orientation
        lastLoadedPosition = loadPosition(
            xKey = menuXPreferenceKey(menuKey, orientation),
            yKey = menuYPreferenceKey(menuKey, orientation),
        ) ?: if (useLegacyFallback) loadLegacyPosition(orientation) else null

        Log.d(TAG, "loadMenuPosition for $menuKey in orientation $orientation = $lastLoadedPosition")
        return lastLoadedPosition
    }

    /**
     * Save the last user position of a menu for an orientation. Ignored while the position is locked.
     *
     * @param menuKey identifies the menu, see MenuDestination.menuPositionKey.
     * @param orientation the orientation to save the position for.
     */
    fun saveMenuPosition(menuKey: String, position: Point, orientation: Int) {
        if (isPositionLocked() || !orientation.isSupported()) return

        Log.d(TAG, "saveMenuPosition for $menuKey in orientation $orientation = $position")
        sharedPreferences.edit {
            putInt(menuXPreferenceKey(menuKey, orientation), position.x)
            putInt(menuYPreferenceKey(menuKey, orientation), position.y)
        }
    }

    fun addOnLockedPositionChangedListener(listener: (Point?) -> Unit) {
        onLockPositionChangedListeners.add(listener)
    }

    fun removeOnLockedPositionChangedListener(listener: (Point?) -> Unit) {
        onLockPositionChangedListeners.remove(listener)
    }

    fun lockPosition(position: Point) {
        if (isPositionLocked()) return

        notifyOnLockedPositionChanged(position)
        lockedMenuPosition = position
    }

    fun unlockPosition() {
        if (!isPositionLocked()) return

        lockedMenuPosition = null
        notifyOnLockedPositionChanged(null)
    }

    private fun notifyOnLockedPositionChanged(position: Point?) {
        onLockPositionChangedListeners.forEach { it(position) }
    }

    fun isPositionLocked(): Boolean =
        lockedMenuPosition != null

    private fun loadLegacyPosition(orientation: Int): Point? =
        if (orientation == Configuration.ORIENTATION_LANDSCAPE) loadPosition(
            xKey = PREFERENCE_LEGACY_MENU_X_LANDSCAPE_KEY,
            yKey = PREFERENCE_LEGACY_MENU_Y_LANDSCAPE_KEY,
        ) else loadPosition(
            xKey = PREFERENCE_LEGACY_MENU_X_PORTRAIT_KEY,
            yKey = PREFERENCE_LEGACY_MENU_Y_PORTRAIT_KEY,
        )

    private fun Int.isSupported(): Boolean =
        this == Configuration.ORIENTATION_LANDSCAPE || this == Configuration.ORIENTATION_PORTRAIT

    private fun loadPosition(xKey: String, yKey: String): Point? {
        if (!sharedPreferences.contains(xKey) || !sharedPreferences.contains(yKey)) return null

        return Point(
            sharedPreferences.getInt(xKey, 0),
            sharedPreferences.getInt(yKey, 0),
        )
    }

    override fun dump(writer: PrintWriter, prefix: CharSequence) {
        writer.append(prefix)
            .append("lastLoadedMenuKey=$lastLoadedMenuKey; ")
            .append("lastLoadedOrientation=$lastLoadedOrientation; ")
            .append("lastLoadedPosition=$lastLoadedPosition; ")
            .append("lockedMenuPosition=$lockedMenuPosition; ")
            .println()
    }
}

private const val TAG = "OverlayMenuPositionDataSource"
