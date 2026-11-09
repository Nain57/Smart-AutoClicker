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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.copy

import android.content.Context
import android.graphics.Point
import android.os.Build

import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.R
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbClick
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbGesture
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbGestureFinger
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbMove
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbPause

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class DumbActionDetailsTest {

    private lateinit var context: Context
    private lateinit var invalidText: String

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        invalidText = context.getString(R.string.item_error_action_invalid_generic)
    }

    @Test
    fun click_withPositions() {
        val click = testDumbClick().copy(position = Point(12, 34), pressDurationMs = 1_500)

        assertEquals(
            DumbActionDetails(
                icon = R.drawable.ic_action_click,
                name = "Click",
                detailsText = "During 1s 500ms at [12, 34]",
                repeatCountText = "Repeat 1 times",
                haveError = false,
                action = click,
            ),
            click.toDumbActionDetails(context),
        )
    }

    @Test
    fun click_withoutPositions_durationOnly() {
        assertEquals("During 50ms", testDumbClick().toDumbActionDetails(context, withPositions = false).detailsText)
    }

    @Test
    fun click_repeatCount() {
        val click = testDumbClick().copy(repeatCount = 7)

        assertEquals("Repeat 7 times", click.toDumbActionDetails(context).repeatCountText)
    }

    @Test
    fun click_infiniteRepeat() {
        val click = testDumbClick().copy(isRepeatInfinite = true)

        assertEquals("Infinite repeat", click.toDumbActionDetails(context).repeatCountText)
    }

    @Test
    fun click_invalid_inError() {
        val details = testDumbClick(name = "").toDumbActionDetails(context)

        assertEquals(invalidText, details.detailsText)
        assertTrue(details.haveError)
    }

    @Test
    fun click_valid_forcedInError() {
        val details = testDumbClick().toDumbActionDetails(context, inError = true)

        assertEquals(invalidText, details.detailsText)
        assertTrue(details.haveError)
    }

    @Test
    fun pause_withPositions() {
        val pause = testDumbPause()

        assertEquals(
            DumbActionDetails(
                icon = R.drawable.ic_action_pause,
                name = "Pause",
                detailsText = "During 1s",
                repeatCountText = null,
                haveError = false,
                action = pause,
            ),
            pause.toDumbActionDetails(context),
        )
    }

    @Test
    fun pause_withoutPositions() {
        assertEquals("During 1s", testDumbPause().toDumbActionDetails(context, withPositions = false).detailsText)
    }

    @Test
    fun pause_invalid_inErrorWithoutRepeat() {
        val details = testDumbPause(name = "").toDumbActionDetails(context)

        assertEquals(invalidText, details.detailsText)
        assertTrue(details.haveError)
        assertNull(details.repeatCountText)
    }

    @Test
    fun gesture_totalDuration() {
        val gesture = testDumbGesture(
            testDumbGestureFinger(id = 1L, testDumbMove(id = 11L, durationMs = 300)),
            testDumbGestureFinger(id = 2L, testDumbMove(id = 21L, durationMs = 200), startTimeMs = 250),
        )

        assertEquals(
            DumbActionDetails(
                icon = R.drawable.ic_action_gesture,
                name = "Gesture",
                detailsText = "During 450ms",
                repeatCountText = "Repeat 1 times",
                haveError = false,
                action = gesture,
            ),
            gesture.toDumbActionDetails(context),
        )
    }

    @Test
    fun gesture_withPositions_sameAsWithout() {
        val gesture = testDumbGesture(testDumbGestureFinger(id = 1L, testDumbMove(id = 11L)))

        assertEquals(
            gesture.toDumbActionDetails(context, withPositions = false),
            gesture.toDumbActionDetails(context, withPositions = true),
        )
    }

    @Test
    fun gesture_invalid_inError() {
        val details = testDumbGesture(name = "").toDumbActionDetails(context)

        assertEquals(invalidText, details.detailsText)
        assertTrue(details.haveError)
    }
}
