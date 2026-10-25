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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.menu

import android.content.Context
import android.graphics.PixelFormat
import android.util.Log
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager

import androidx.annotation.MainThread
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionContext
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner

import com.buzbuz.smartautoclicker.core.base.Dumpable
import com.buzbuz.smartautoclicker.core.base.addDumpTabulationLvl
import com.buzbuz.smartautoclicker.core.base.extensions.safeAddView
import com.buzbuz.smartautoclicker.core.base.extensions.safeRemoveViewImmediate
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.OVERLAY_WINDOW_TYPE
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.OverlayRootLayout
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.OverlayWindowHost
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.ProvideDisplayOrientation
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.setLayoutInScreenOrigin
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.splash.OverlayTouchTarget
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.splash.dispatchScreenTouchEvent
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.splash.isUnder

import java.io.PrintWriter

/**
 * Fullscreen window displayed below the menu window, for the menus covering the screen (item briefs, position
 * selectors, captures...).
 *
 * Paired with a [MenuWindowHost], which adds it before its own window: windows of the same type are stacked in their
 * add order, so it is always below the menu. It is kept attached with the menu window, but hidden and not touchable
 * while no menu displays something in it.
 *
 * Its content is declared by the menus with [ScreenOverlay]: each call site is a layer, a ComposeView child of the
 * composition of the menu. Layers are stacked in their add order.
 *
 * The window is placed at the origin of the display, cutout and system bars included: positions in it are screen
 * positions.
 */
internal class ScreenOverlayWindow(
    private val context: Context,
    private val menuHost: OverlayWindowHost,
) : OverlayTouchTarget, Dumpable {

    private val windowManager: WindowManager = context.getSystemService(WindowManager::class.java)

    private val layoutParams: WindowManager.LayoutParams = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.MATCH_PARENT,
        OVERLAY_WINDOW_TYPE,
        SCREEN_OVERLAY_HIDDEN_FLAGS,
        PixelFormat.TRANSLUCENT,
    ).apply {
        setLayoutInScreenOrigin()
    }

    private var rootView: OverlayRootLayout? = null
    private val layers: MutableList<ScreenOverlayLayer> = mutableListOf()

    /** @return false if the window can't be added, as when the accessibility service is unbound or being torn down. */
    @MainThread
    fun attach(): Boolean {
        if (rootView != null) return true

        // Its content is part of the menu: it follows its input state, and drops the touches during its animations
        val root = OverlayRootLayout(context, menuHost::isInputEnabled).apply {
            visibility = View.GONE
            setViewTreeLifecycleOwner(menuHost)
            setViewTreeSavedStateRegistryOwner(menuHost)
        }
        if (!windowManager.safeAddView(root, layoutParams)) {
            Log.w(TAG, "Window can't be added")
            return false
        }

        Log.d(TAG, "Window added")
        rootView = root
        return true
    }

    @MainThread
    fun detach() {
        val root = rootView ?: return

        Log.d(TAG, "Window removed, disposing ${layers.size} layers")
        layers.forEach { it.composeView.disposeComposition() }
        layers.clear()
        windowManager.safeRemoveViewImmediate(root)
        rootView = null
    }

    /**
     * @param parent the composition context of the call site, providing its state and composition locals.
     * @return the new layer, hidden. Null if the window is not attached.
     */
    @MainThread
    fun addLayer(parent: CompositionContext, content: @Composable () -> Unit): ScreenOverlayLayer? {
        val root = rootView ?: return null

        val composeView = ComposeView(context).apply {
            visibility = View.GONE
            setParentCompositionContext(parent)
            setContent { ProvideDisplayOrientation(menuHost.displayOrientation, content) }
        }
        root.addView(composeView, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)

        return ScreenOverlayLayer(composeView, ::updateWindowVisibility).also(layers::add)
    }

    @MainThread
    fun removeLayer(layer: ScreenOverlayLayer) {
        if (!layers.remove(layer)) return

        layer.composeView.disposeComposition()
        rootView?.removeView(layer.composeView)
        updateWindowVisibility()
    }

    override fun isUnder(x: Int, y: Int): Boolean =
        rootView?.let { it.visibility == View.VISIBLE && it.isUnder(x, y) } == true

    override fun dispatchScreenTouchEvent(screenEvent: MotionEvent) {
        rootView?.dispatchScreenTouchEvent(screenEvent)
    }

    /** Touches go through the window while it displays nothing. */
    private fun updateWindowVisibility() {
        val root = rootView ?: return

        val shown = layers.any(ScreenOverlayLayer::isVisible)
        val flags = if (shown) SCREEN_OVERLAY_SHOWN_FLAGS else SCREEN_OVERLAY_HIDDEN_FLAGS
        root.visibility = if (shown) View.VISIBLE else View.GONE

        if (layoutParams.flags == flags) return
        Log.d(TAG, "Window ${if (shown) "shown" else "hidden"}")
        layoutParams.flags = flags
        windowManager.updateViewLayout(root, layoutParams)
    }

    /** Called from a binder thread: [layers] is not iterated, it can be modified meanwhile. */
    override fun dump(writer: PrintWriter, prefix: CharSequence) {
        val contentPrefix = prefix.addDumpTabulationLvl()
        val root = rootView

        writer.apply {
            append(prefix).println("* ScreenOverlayWindow:")
            append(contentPrefix)
                .append("- isAttached=${root != null}; ")
                .append("isShown=${root?.visibility == View.VISIBLE}; ")
                .append("layers=${layers.size}; ")
                .println()
        }
    }
}

internal class ScreenOverlayLayer(
    val composeView: ComposeView,
    private val onVisibilityChanged: () -> Unit,
) {

    var isVisible: Boolean = false
        private set

    /** Not animated: once hidden, the touches must immediately reach the application below. */
    @MainThread
    fun setVisible(visible: Boolean) {
        if (isVisible == visible) return

        isVisible = visible
        composeView.visibility = if (visible) View.VISIBLE else View.GONE
        onVisibilityChanged()
    }
}

private const val SCREEN_OVERLAY_SHOWN_FLAGS: Int =
    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS

private const val SCREEN_OVERLAY_HIDDEN_FLAGS: Int =
    SCREEN_OVERLAY_SHOWN_FLAGS or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE

private const val TAG = "ScreenOverlayWindow"
