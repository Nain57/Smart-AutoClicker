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

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View

import androidx.test.core.app.ApplicationProvider

import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.dialog.BackGestureRootWindowLayout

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
class OverlayRootLayoutTests {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private var isInputEnabled: Boolean = true
    private var backCount: Int = 0

    /** The actions of the touch events received by the content of the root layout. */
    private val contentEvents: MutableList<Int> = mutableListOf()

    private lateinit var root: OverlayRootLayout

    @Before
    fun setUp() {
        root = BackGestureRootWindowLayout(context, { isInputEnabled }, { backCount++ }).apply {
            addView(RecordingView(context))
            measure(
                View.MeasureSpec.makeMeasureSpec(100, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(100, View.MeasureSpec.EXACTLY),
            )
            layout(0, 0, 100, 100)
        }
    }

    @SuppressLint("ViewConstructor")
    private inner class RecordingView(context: Context) : View(context) {
        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(event: MotionEvent): Boolean {
            contentEvents.add(event.actionMasked)
            return true
        }
    }

    private fun touch(action: Int): Boolean {
        val event = MotionEvent.obtain(0L, SystemClock.uptimeMillis(), action, 50f, 50f, 0)
        return root.dispatchTouchEvent(event).also { event.recycle() }
    }

    private fun key(action: Int, keyCode: Int = KeyEvent.KEYCODE_BACK): Boolean =
        root.dispatchKeyEvent(KeyEvent(action, keyCode))

    @Test
    fun `gesture is given to the content while input is enabled`() {
        touch(MotionEvent.ACTION_DOWN)
        touch(MotionEvent.ACTION_MOVE)
        touch(MotionEvent.ACTION_UP)

        assertEquals(listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE, MotionEvent.ACTION_UP), contentEvents)
    }

    @Test
    fun `gesture starting while input is disabled is dropped and consumed`() {
        isInputEnabled = false

        assertTrue(touch(MotionEvent.ACTION_DOWN))
        isInputEnabled = true
        assertTrue(touch(MotionEvent.ACTION_MOVE))
        assertTrue(touch(MotionEvent.ACTION_UP))

        assertEquals(emptyList<Int>(), contentEvents)
    }

    @Test
    fun `gesture in progress when input is disabled is cancelled for the content`() {
        touch(MotionEvent.ACTION_DOWN)
        isInputEnabled = false
        touch(MotionEvent.ACTION_MOVE)
        isInputEnabled = true
        touch(MotionEvent.ACTION_UP)

        assertEquals(listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_CANCEL), contentEvents)
    }

    @Test
    fun `next gesture is accepted again once input is enabled`() {
        isInputEnabled = false
        touch(MotionEvent.ACTION_DOWN)
        touch(MotionEvent.ACTION_UP)
        isInputEnabled = true

        touch(MotionEvent.ACTION_DOWN)

        assertEquals(listOf(MotionEvent.ACTION_DOWN), contentEvents)
    }

    @Test
    fun `back key synthesized by the gesture goes back on up`() {
        assertTrue(key(KeyEvent.ACTION_DOWN))
        assertEquals(0, backCount)

        assertTrue(key(KeyEvent.ACTION_UP))
        assertEquals(1, backCount)
    }

    @Test
    fun `cancelled back key does not go back`() {
        val cancelledUp = KeyEvent.changeFlags(
            KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK),
            KeyEvent.FLAG_CANCELED,
        )

        assertTrue(root.dispatchKeyEvent(cancelledUp))
        assertEquals(0, backCount)
    }

    @Test
    fun `other keys are not consumed`() {
        assertFalse(key(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_A))
        assertFalse(key(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_A))
        assertEquals(0, backCount)
    }
}
