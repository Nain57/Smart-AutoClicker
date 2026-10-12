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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.window.splash

import android.view.MotionEvent
import android.view.View

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf

/**
 * Forwards the gestures starting in the bounds of this element to the overlay window below the fullscreen one, at the
 * position of the gesture: the dialog window, the menu window, or the window of its ScreenOverlay. The whole gesture
 * is forwarded, as real touch events: the content below handles it as any other touch (ripple, long press, drag...).
 *
 * A gesture starting where no overlay window is displayed below is not forwarded, and is handled by the fullscreen
 * window. Touches can't be forwarded to other applications.
 *
 * Only usable in the content of a FullscreenDestination. If several elements are under the gesture, the last attached
 * one forwards it.
 *
 * @param onGestureEnd called at the end of each forwarded gesture, with true if it was completed (the last pointer was
 * released), false if it was cancelled.
 */
fun Modifier.forwardTouchesToWindowsBelow(onGestureEnd: (isCompleted: Boolean) -> Unit = {}): Modifier =
    this then ForwardTouchesElement(onGestureEnd)

/** The windows the touches can be forwarded to. */
internal interface OverlayTouchTarget {

    /** @return true if the window is shown, and the screen position ([x], [y]) is in its bounds. */
    fun isUnder(x: Int, y: Int): Boolean

    /** @param screenEvent the event to dispatch to the window, in screen coordinates. */
    fun dispatchScreenTouchEvent(screenEvent: MotionEvent)
}

/** The window displaying the [forwardTouchesToWindowsBelow] elements. */
internal interface TouchForwardingWindow {
    fun addArea(area: TouchForwardingArea)
    fun removeArea(area: TouchForwardingArea)
}

internal interface TouchForwardingArea {
    /** In the coordinates of the window. */
    val bounds: Rect
    fun onForwardedGestureEnd(isCompleted: Boolean)
}

internal val LocalTouchForwardingWindow = staticCompositionLocalOf<TouchForwardingWindow> {
    error("No TouchForwardingWindow provided: forwardTouchesToWindowsBelow is only usable in a fullscreen destination")
}

/**
 * Forwards the gestures starting in a [TouchForwardingArea] to the [OverlayTouchTarget] under them. Given all the touch
 * events of the window, before its content.
 *
 * @param targetsBelow the windows below, from the top-most to the bottom-most one.
 */
internal class TouchForwarder(
    private val targetsBelow: () -> List<OverlayTouchTarget>,
) : TouchForwardingWindow {

    private val areas: MutableList<TouchForwardingArea> = mutableListOf()
    private var gesture: ForwardedGesture? = null

    override fun addArea(area: TouchForwardingArea) {
        areas.add(area)
    }

    override fun removeArea(area: TouchForwardingArea) {
        areas.remove(area)
    }

    /** @return true if the event was forwarded, and must not be dispatched to the window content. */
    fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) gesture = startGesture(event)
        val current = gesture ?: return false

        val screenEvent = event.toScreenEvent()
        current.target.dispatchScreenTouchEvent(screenEvent)
        screenEvent.recycle()

        when (event.actionMasked) {
            MotionEvent.ACTION_UP -> endGesture(current, isCompleted = true)
            MotionEvent.ACTION_CANCEL -> endGesture(current, isCompleted = false)
        }
        return true
    }

    private fun startGesture(down: MotionEvent): ForwardedGesture? {
        val position = Offset(down.x, down.y)
        val area = areas.lastOrNull { it.bounds.contains(position) } ?: return null
        val target = targetsBelow().firstOrNull { it.isUnder(down.rawX.toInt(), down.rawY.toInt()) } ?: return null

        return ForwardedGesture(area, target)
    }

    private fun endGesture(ended: ForwardedGesture, isCompleted: Boolean) {
        gesture = null
        ended.area.onForwardedGestureEnd(isCompleted)
    }

    private class ForwardedGesture(val area: TouchForwardingArea, val target: OverlayTouchTarget)
}

internal fun View.isUnder(x: Int, y: Int): Boolean {
    val location = IntArray(2).also(::getLocationOnScreen)
    return x >= location[0] && x < location[0] + width && y >= location[1] && y < location[1] + height
}

internal fun View.dispatchScreenTouchEvent(screenEvent: MotionEvent) {
    val location = IntArray(2).also(::getLocationOnScreen)
    val localEvent = MotionEvent.obtain(screenEvent).apply {
        offsetLocation(-location[0].toFloat(), -location[1].toFloat())
    }

    dispatchTouchEvent(localEvent)
    localEvent.recycle()
}

/** The raw positions are kept, and are in screen coordinates. */
private fun MotionEvent.toScreenEvent(): MotionEvent {
    val dx = rawX - x
    val dy = rawY - y
    return MotionEvent.obtain(this).apply { offsetLocation(dx, dy) }
}

private data class ForwardTouchesElement(
    val onGestureEnd: (isCompleted: Boolean) -> Unit,
) : ModifierNodeElement<ForwardTouchesNode>() {

    override fun create(): ForwardTouchesNode = ForwardTouchesNode(onGestureEnd)

    override fun update(node: ForwardTouchesNode) {
        node.onGestureEnd = onGestureEnd
    }
}

private class ForwardTouchesNode(
    var onGestureEnd: (isCompleted: Boolean) -> Unit,
) : Modifier.Node(), CompositionLocalConsumerModifierNode, GlobalPositionAwareModifierNode, TouchForwardingArea {

    private var window: TouchForwardingWindow? = null

    override var bounds: Rect = Rect.Zero
        private set

    override fun onAttach() {
        window = currentValueOf(LocalTouchForwardingWindow).also { it.addArea(this) }
    }

    override fun onDetach() {
        window?.removeArea(this)
        window = null
        bounds = Rect.Zero
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        bounds = coordinates.boundsInWindow()
    }

    override fun onForwardedGestureEnd(isCompleted: Boolean) {
        onGestureEnd(isCompleted)
    }
}
