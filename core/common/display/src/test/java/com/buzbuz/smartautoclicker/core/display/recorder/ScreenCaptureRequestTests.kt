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

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.test.ext.junit.runners.AndroidJUnit4

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowActivity

/** Test the [ScreenCaptureRequest] class. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.UPSIDE_DOWN_CAKE])
class ScreenCaptureRequestTests {

    private lateinit var controller: ActivityController<ComponentActivity>
    private lateinit var shadowActivity: ShadowActivity
    private lateinit var screenCaptureRequest: ScreenCaptureRequest

    private val results: MutableList<Pair<Int, Intent?>> = mutableListOf()

    @Before
    fun setUp() {
        controller = Robolectric.buildActivity(ComponentActivity::class.java).create()
        shadowActivity = shadowOf(controller.get())
        screenCaptureRequest = ScreenCaptureRequest(controller.get()) { resultCode, data ->
            results.add(resultCode to data)
        }
        controller.start().resume()
    }

    @Test
    fun `result is given when the activity was not stopped`() {
        val request = launchAndGetPermissionScreenIntent()
        val data = Intent()

        shadowActivity.receiveResult(request, Activity.RESULT_OK, data)

        assertEquals(listOf(Activity.RESULT_OK to data), results)
    }

    @Test
    fun `permission screen is kept when the activity is restarted and resumed`() {
        launchAndGetPermissionScreenIntent()

        controller.pause().stop().restart().resume()
        idleMainLooper()

        assertNull(takeStartedActivity())
    }

    @Test
    fun `permission screen is closed when the activity is restarted but not resumed`() {
        launchAndGetPermissionScreenIntent()

        stopAndRestartWithoutResume()

        val closeIntent = takeStartedActivity()!!
        assertEquals(ComponentActivity::class.java.name, closeIntent.component?.className)
        val expectedFlags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        assertEquals(expectedFlags, closeIntent.flags and expectedFlags)
    }

    @Test
    fun `closed permission screen is shown again once resumed, without giving its result`() {
        val request = launchAndGetPermissionScreenIntent()
        stopAndRestartWithoutResume()
        takeStartedActivity()

        shadowActivity.receiveResult(request, Activity.RESULT_CANCELED, null)
        assertNull(takeStartedActivity())

        controller.resume()

        assertTrue(results.isEmpty())
        val requestAgain = takePermissionScreenIntent()
        assertNotNull(requestAgain)
        assertTrue(request.filterEquals(requestAgain))
    }

    @Test
    fun `result of the permission screen shown again is given`() {
        val request = launchAndGetPermissionScreenIntent()
        stopAndRestartWithoutResume()
        takeStartedActivity()
        shadowActivity.receiveResult(request, Activity.RESULT_CANCELED, null)
        controller.resume()
        val requestAgain = takePermissionScreenIntent()!!
        val data = Intent()

        shadowActivity.receiveResult(requestAgain, Activity.RESULT_OK, data)

        assertEquals(listOf(Activity.RESULT_OK to data), results)
    }

    @Test
    fun `granted result is given while closing the permission screen`() {
        val request = launchAndGetPermissionScreenIntent()
        stopAndRestartWithoutResume()
        takeStartedActivity()
        val data = Intent()

        shadowActivity.receiveResult(request, Activity.RESULT_OK, data)
        controller.resume()

        assertEquals(listOf(Activity.RESULT_OK to data), results)
        assertNull(takePermissionScreenIntent())
    }

    @Test
    fun `permission screen is closed only once per launch`() {
        val request = launchAndGetPermissionScreenIntent()
        stopAndRestartWithoutResume()
        takeStartedActivity()
        shadowActivity.receiveResult(request, Activity.RESULT_CANCELED, null)
        controller.resume()
        val requestAgain = takePermissionScreenIntent()!!

        stopAndRestartWithoutResume()
        assertNull(takeStartedActivity())

        shadowActivity.receiveResult(requestAgain, Activity.RESULT_CANCELED, null)
        assertEquals(listOf<Pair<Int, Intent?>>(Activity.RESULT_CANCELED to null), results)
    }

    private fun launchAndGetPermissionScreenIntent(): Intent {
        assertTrue(screenCaptureRequest.launch(forceEntireScreen = false))
        return takePermissionScreenIntent()!!
    }

    /** Robolectric records each started activity in both started activities lists, with or without result. */
    private fun takePermissionScreenIntent(): Intent? {
        val intentForResult = shadowActivity.nextStartedActivityForResult ?: return null
        assertTrue(intentForResult.requestCode >= 0)
        assertTrue(intentForResult.intent.filterEquals(shadowActivity.nextStartedActivity))
        return intentForResult.intent
    }

    private fun takeStartedActivity(): Intent? {
        val intent = shadowActivity.nextStartedActivity ?: return null
        assertTrue(intent.filterEquals(shadowActivity.nextStartedActivityForResult?.intent))
        return intent
    }

    private fun stopAndRestartWithoutResume() {
        controller.pause().stop().restart()
        idleMainLooper()
    }

    private fun idleMainLooper() {
        shadowOf(Looper.getMainLooper()).idle()
    }
}
