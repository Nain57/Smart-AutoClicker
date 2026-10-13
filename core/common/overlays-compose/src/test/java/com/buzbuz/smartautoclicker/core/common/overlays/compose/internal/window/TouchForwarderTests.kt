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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window

import android.os.Build
import android.view.MotionEvent

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.splash.OverlayTouchTarget
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.splash.TouchForwarder
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.splash.TouchForwardingArea

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class TouchForwarderTests {

    private class FakeTarget(private val bounds: Rect, var isShown: Boolean = true) : OverlayTouchTarget {
        val received: MutableList<Pair<Int, Pair<Float, Float>>> = mutableListOf()

        override fun isUnder(x: Int, y: Int): Boolean =
            isShown && bounds.contains(Offset(x.toFloat(), y.toFloat()))

        override fun dispatchScreenTouchEvent(screenEvent: MotionEvent) {
            received.add(screenEvent.actionMasked to (screenEvent.x to screenEvent.y))
        }
    }

    private class FakeArea(override val bounds: Rect) : TouchForwardingArea {
        val gestureEnds: MutableList<Boolean> = mutableListOf()

        override fun onForwardedGestureEnd(isCompleted: Boolean) {
            gestureEnds.add(isCompleted)
        }
    }

    private val menu = FakeTarget(Rect(0f, 0f, 100f, 100f))
    private val screenOverlay = FakeTarget(Rect(0f, 0f, 1000f, 2000f))
    private lateinit var forwarder: TouchForwarder

    @Before
    fun setUp() {
        forwarder = TouchForwarder { listOf(menu, screenOverlay) }
    }

    private fun event(action: Int, x: Float, y: Float): MotionEvent =
        MotionEvent.obtain(0L, 0L, action, x, y, 0)

    private fun TouchForwarder.gesture(vararg events: Pair<Int, Pair<Float, Float>>): List<Boolean> =
        events.map { (action, position) -> onTouchEvent(event(action, position.first, position.second)) }

    @Test
    fun `gesture starting outside of the areas is not forwarded`() {
        forwarder.addArea(FakeArea(Rect(0f, 0f, 50f, 50f)))

        val consumed = forwarder.gesture(
            MotionEvent.ACTION_DOWN to (60f to 60f),
            MotionEvent.ACTION_MOVE to (10f to 10f),
            MotionEvent.ACTION_UP to (10f to 10f),
        )

        assertEquals(listOf(false, false, false), consumed)
        assertTrue(menu.received.isEmpty())
    }

    @Test
    fun `whole gesture starting in an area is forwarded to the top-most window under it`() {
        val area = FakeArea(Rect(0f, 0f, 50f, 50f))
        forwarder.addArea(area)

        val consumed = forwarder.gesture(
            MotionEvent.ACTION_DOWN to (10f to 10f),
            MotionEvent.ACTION_MOVE to (500f to 500f),
            MotionEvent.ACTION_UP to (500f to 500f),
        )

        assertEquals(listOf(true, true, true), consumed)
        assertEquals(
            listOf(
                MotionEvent.ACTION_DOWN to (10f to 10f),
                MotionEvent.ACTION_MOVE to (500f to 500f),
                MotionEvent.ACTION_UP to (500f to 500f),
            ),
            menu.received,
        )
        assertTrue(screenOverlay.received.isEmpty())
        assertEquals(listOf(true), area.gestureEnds)
    }

    @Test
    fun `hidden window is skipped`() {
        menu.isShown = false
        forwarder.addArea(FakeArea(Rect(0f, 0f, 50f, 50f)))

        forwarder.gesture(MotionEvent.ACTION_DOWN to (10f to 10f), MotionEvent.ACTION_UP to (10f to 10f))

        assertTrue(menu.received.isEmpty())
        assertEquals(2, screenOverlay.received.size)
    }

    @Test
    fun `gesture is not forwarded without window under it`() {
        val area = FakeArea(Rect(0f, 0f, 5000f, 5000f))
        forwarder.addArea(area)

        val consumed = forwarder.gesture(MotionEvent.ACTION_DOWN to (3000f to 3000f))

        assertEquals(listOf(false), consumed)
        assertTrue(area.gestureEnds.isEmpty())
    }

    @Test
    fun `cancelled gesture is reported as not completed`() {
        val area = FakeArea(Rect(0f, 0f, 50f, 50f))
        forwarder.addArea(area)

        forwarder.gesture(MotionEvent.ACTION_DOWN to (10f to 10f), MotionEvent.ACTION_CANCEL to (10f to 10f))

        assertEquals(listOf(false), area.gestureEnds)
    }

    @Test
    fun `last added area forwards the gesture`() {
        val first = FakeArea(Rect(0f, 0f, 50f, 50f))
        val last = FakeArea(Rect(0f, 0f, 50f, 50f))
        forwarder.addArea(first)
        forwarder.addArea(last)

        forwarder.gesture(MotionEvent.ACTION_DOWN to (10f to 10f), MotionEvent.ACTION_UP to (10f to 10f))

        assertTrue(first.gestureEnds.isEmpty())
        assertEquals(listOf(true), last.gestureEnds)
    }

    @Test
    fun `removed area no longer forwards`() {
        val area = FakeArea(Rect(0f, 0f, 50f, 50f))
        forwarder.addArea(area)
        forwarder.removeArea(area)

        assertFalse(forwarder.onTouchEvent(event(MotionEvent.ACTION_DOWN, 10f, 10f)))
    }

    @Test
    fun `gesture after a forwarded one is evaluated again`() {
        forwarder.addArea(FakeArea(Rect(0f, 0f, 50f, 50f)))
        forwarder.gesture(MotionEvent.ACTION_DOWN to (10f to 10f), MotionEvent.ACTION_UP to (10f to 10f))

        val consumed = forwarder.gesture(
            MotionEvent.ACTION_DOWN to (60f to 60f),
            MotionEvent.ACTION_UP to (60f to 60f),
        )

        assertEquals(listOf(false, false), consumed)
    }
}
