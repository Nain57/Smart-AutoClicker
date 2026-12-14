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
package com.buzbuz.smartautoclicker.core.common.overlays.internal.window

import android.content.Context
import android.content.res.Configuration
import android.graphics.Point
import android.os.Build

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.buzbuz.smartautoclicker.core.common.overlays.internal.window.menu.OverlayMenuPositionDataSource

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Test the [OverlayMenuPositionDataSource] class. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class OverlayMenuPositionDataSourceTests {

    private lateinit var context: Context
    private lateinit var dataSource: OverlayMenuPositionDataSource

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(OverlayMenuPositionDataSource.PREFERENCE_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()

        dataSource = OverlayMenuPositionDataSource(context)
    }

    @Test
    fun loadLandscapePosition_withZeroX_returnsSavedPosition() {
        mockSavedPosition(MENU_KEY, Configuration.ORIENTATION_LANDSCAPE, x = 0, y = 42)

        val position = dataSource.loadMenuPosition(MENU_KEY, Configuration.ORIENTATION_LANDSCAPE)

        assertEquals(Point(0, 42), position)
    }

    @Test
    fun loadLandscapePosition_withZeroY_returnsSavedPosition() {
        mockSavedPosition(MENU_KEY, Configuration.ORIENTATION_LANDSCAPE, x = 84, y = 0)

        val position = dataSource.loadMenuPosition(MENU_KEY, Configuration.ORIENTATION_LANDSCAPE)

        assertEquals(Point(84, 0), position)
    }

    @Test
    fun loadLandscapePosition_withZeroXAndY_returnsSavedPosition() {
        mockSavedPosition(MENU_KEY, Configuration.ORIENTATION_LANDSCAPE, x = 0, y = 0)

        val position = dataSource.loadMenuPosition(MENU_KEY, Configuration.ORIENTATION_LANDSCAPE)

        assertEquals(Point(0, 0), position)
    }

    @Test
    fun loadLandscapePosition_withMissingKeys_returnsNull() {
        assertNull(dataSource.loadMenuPosition(MENU_KEY, Configuration.ORIENTATION_LANDSCAPE))
    }

    @Test
    fun savedPositions_arePerMenuAndOrientation() {
        dataSource.saveMenuPosition(MENU_KEY, Point(1, 2), Configuration.ORIENTATION_PORTRAIT)
        dataSource.saveMenuPosition(MENU_KEY, Point(3, 4), Configuration.ORIENTATION_LANDSCAPE)
        dataSource.saveMenuPosition(OTHER_MENU_KEY, Point(5, 6), Configuration.ORIENTATION_PORTRAIT)

        assertEquals(Point(1, 2), dataSource.loadMenuPosition(MENU_KEY, Configuration.ORIENTATION_PORTRAIT))
        assertEquals(Point(3, 4), dataSource.loadMenuPosition(MENU_KEY, Configuration.ORIENTATION_LANDSCAPE))
        assertEquals(Point(5, 6), dataSource.loadMenuPosition(OTHER_MENU_KEY, Configuration.ORIENTATION_PORTRAIT))
        assertNull(dataSource.loadMenuPosition(OTHER_MENU_KEY, Configuration.ORIENTATION_LANDSCAPE))
    }

    @Test
    fun legacyPosition_isOnlyUsedWithFallback() {
        mockSavedLegacyPosition(Configuration.ORIENTATION_LANDSCAPE, x = 7, y = 8)

        assertNull(dataSource.loadMenuPosition(MENU_KEY, Configuration.ORIENTATION_LANDSCAPE))
        assertEquals(
            Point(7, 8),
            dataSource.loadMenuPosition(MENU_KEY, Configuration.ORIENTATION_LANDSCAPE, useLegacyFallback = true),
        )
        assertNull(dataSource.loadMenuPosition(MENU_KEY, Configuration.ORIENTATION_PORTRAIT, useLegacyFallback = true))
    }

    @Test
    fun menuPosition_replacesLegacyPosition() {
        mockSavedLegacyPosition(Configuration.ORIENTATION_PORTRAIT, x = 7, y = 8)

        dataSource.saveMenuPosition(MENU_KEY, Point(9, 10), Configuration.ORIENTATION_PORTRAIT)

        assertEquals(
            Point(9, 10),
            dataSource.loadMenuPosition(MENU_KEY, Configuration.ORIENTATION_PORTRAIT, useLegacyFallback = true),
        )
        assertEquals(
            "The legacy position is kept for the other menus using it",
            Point(7, 8),
            dataSource.loadMenuPosition(OTHER_MENU_KEY, Configuration.ORIENTATION_PORTRAIT, useLegacyFallback = true),
        )
    }

    @Test
    fun lockedPosition_isLoadedAndNotSaved() {
        dataSource.saveMenuPosition(MENU_KEY, Point(1, 2), Configuration.ORIENTATION_PORTRAIT)

        dataSource.lockPosition(Point(50, 60))
        dataSource.saveMenuPosition(MENU_KEY, Point(3, 4), Configuration.ORIENTATION_PORTRAIT)
        assertEquals(Point(50, 60), dataSource.loadMenuPosition(OTHER_MENU_KEY, Configuration.ORIENTATION_PORTRAIT))

        dataSource.unlockPosition()
        assertEquals(Point(1, 2), dataSource.loadMenuPosition(MENU_KEY, Configuration.ORIENTATION_PORTRAIT))
    }

    private fun mockSavedPosition(menuKey: String, orientation: Int, x: Int, y: Int) {
        context.getSharedPreferences(OverlayMenuPositionDataSource.PREFERENCE_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(OverlayMenuPositionDataSource.menuXPreferenceKey(menuKey, orientation), x)
            .putInt(OverlayMenuPositionDataSource.menuYPreferenceKey(menuKey, orientation), y)
            .commit()
    }

    private fun mockSavedLegacyPosition(orientation: Int, x: Int, y: Int) {
        val isLandscape = orientation == Configuration.ORIENTATION_LANDSCAPE
        context.getSharedPreferences(OverlayMenuPositionDataSource.PREFERENCE_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(
                if (isLandscape) OverlayMenuPositionDataSource.PREFERENCE_LEGACY_MENU_X_LANDSCAPE_KEY
                else OverlayMenuPositionDataSource.PREFERENCE_LEGACY_MENU_X_PORTRAIT_KEY,
                x,
            )
            .putInt(
                if (isLandscape) OverlayMenuPositionDataSource.PREFERENCE_LEGACY_MENU_Y_LANDSCAPE_KEY
                else OverlayMenuPositionDataSource.PREFERENCE_LEGACY_MENU_Y_PORTRAIT_KEY,
                y,
            )
            .commit()
    }
}

private const val MENU_KEY = "TestMenu"
private const val OTHER_MENU_KEY = "OtherTestMenu"
