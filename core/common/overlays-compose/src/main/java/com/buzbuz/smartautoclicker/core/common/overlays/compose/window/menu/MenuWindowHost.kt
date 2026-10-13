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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.window.menu

import android.content.Context
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Point
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.unit.IntSize

import com.buzbuz.smartautoclicker.core.base.addDumpTabulationLvl
import com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack.OverlayEntry
import com.buzbuz.smartautoclicker.core.common.overlays.compose.window.OVERLAY_WINDOW_TYPE
import com.buzbuz.smartautoclicker.core.common.overlays.compose.window.OverlayContentProvider
import com.buzbuz.smartautoclicker.core.common.overlays.compose.window.OverlayWindowHost
import com.buzbuz.smartautoclicker.core.common.overlays.menu.implementation.common.OverlayMenuPositionDataSource
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager

import java.io.PrintWriter

import kotlin.math.max

/** Gives the menus control over the window they are displayed in. */
interface OverlayMenuWindow {
    /** Move the window. Must be done on the window, as it wraps its content: an offset modifier would be clipped. */
    fun moveBy(dx: Int, dy: Int)

    /** True while the position is locked by OverlayManager.lockMenuPosition: the window can't be moved. */
    val isPositionLocked: Boolean
}

val LocalOverlayMenuWindow = staticCompositionLocalOf<OverlayMenuWindow> {
    error("No OverlayMenuWindow provided: the composable is not displayed in a menu window")
}

/**
 * Floating window sized to its content. It never takes the focus, and touches outside of it reach the application
 * below.
 *
 * Back is never handled, neither the key nor the gesture: as the application below is visible, back goes to it.
 *
 * Resizing a window on each frame of a size animation is janky, so the content is measured in a [LookaheadScope]: the
 * lookahead pass gives the size at the end of the animations, the approach pass the currently animated one. While
 * they differ, the window takes the biggest size it had and will have, and the content animates inside it. Once
 * they are equal, the window is fitted to the content.
 *
 * Only lookahead aware animations (AnimatedVisibility, AnimatedContent, animateBounds...) are known in advance. The
 * others still work, but the window is resized on each of their frames when they grow the menu.
 *
 * As for the View based menus, the transparent area of the window intercepts the touches during a resize animation.
 *
 * The window is kept inside the display, and its position is saved per orientation in the same preferences as the
 * View based menus. While the position is locked, the window is moved to the locked position and can't be moved.
 *
 * A [ScreenOverlayWindow] is added just before this window, so it is always below it. The menus display content in
 * it with [ScreenOverlay].
 */
internal class MenuWindowHost(
    context: Context,
    backStack: OverlayBackStack,
    content: OverlayContentProvider,
    private val displayConfigManager: DisplayConfigManager,
    private val positionDataSource: OverlayMenuPositionDataSource,
) : OverlayWindowHost(context, backStack, content), OverlayMenuWindow {

    override val layoutParams: WindowManager.LayoutParams = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        OVERLAY_WINDOW_TYPE,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.START
    }

    /** Paired with this window, for the menus covering the screen. */
    val screenOverlayWindow: ScreenOverlayWindow = ScreenOverlayWindow(context, this)

    private val mainHandler: Handler = Handler(Looper.getMainLooper())
    private val windowResizeRunnable: Runnable = Runnable {
        isWindowResizePosted = false
        fitWindowToContent()
    }

    private var targetContentSize: IntSize = IntSize.Zero
    private var currentContentSize: IntSize = IntSize.Zero
    private var windowSize: IntSize = IntSize.Zero
    private var isWindowResizePosted: Boolean = false

    private val orientationListener: (Context) -> Unit = { onOrientationChanged() }
    /** The orientation the current position belongs to, it is saved for it. */
    private var positionOrientation: Int = Configuration.ORIENTATION_UNDEFINED
    /** False until a position is applied: without a saved one, the default one requires the size of the content. */
    private var isPositionSet: Boolean = false

    private val lockedPositionListener: (Point?) -> Unit = ::onLockedPositionChanged
    override var isPositionLocked: Boolean by mutableStateOf(false)
        private set

    override fun moveBy(dx: Int, dy: Int) {
        if (positionDataSource.isPositionLocked()) return
        setPosition(layoutParams.x + dx, layoutParams.y + dy)
    }

    override fun onBeforeWindowAdded(): Boolean {
        displayConfigManager.addOrientationListener(orientationListener)
        positionDataSource.addOnLockedPositionChangedListener(lockedPositionListener)
        isPositionLocked = positionDataSource.isPositionLocked()
        loadPosition()
        return screenOverlayWindow.attach()
    }

    override fun onAfterWindowRemoved() {
        mainHandler.removeCallbacks(windowResizeRunnable)
        isWindowResizePosted = false
        displayConfigManager.removeOrientationListener(orientationListener)
        positionDataSource.removeOnLockedPositionChangedListener(lockedPositionListener)
        savePosition()
        screenOverlayWindow.detach()
    }

    override fun onWindowShownChanged(shown: Boolean) {
        if (!shown) savePosition()
    }

    override fun dump(writer: PrintWriter, prefix: CharSequence) {
        super.dump(writer, prefix)

        val contentPrefix = prefix.addDumpTabulationLvl()
        writer.apply {
            append(contentPrefix)
                .append("- position: ")
                .append("isSet=$isPositionSet; ")
                .append("isLocked=$isPositionLocked; ")
                .append("orientation=$positionOrientation; ")
                .println()
            append(contentPrefix)
                .append("- size: ")
                .append("window=$windowSize; ")
                .append("targetContent=$targetContentSize; ")
                .append("currentContent=$currentContentSize; ")
                .append("isResizePosted=$isWindowResizePosted; ")
                .println()
        }
        screenOverlayWindow.dump(writer, contentPrefix)
    }

    private fun onOrientationChanged() {
        savePosition()
        loadPosition()
    }

    /**
     * The data source notifies before locking and after unlocking: the user position can still be saved before being
     * replaced by the locked one, and is the one loaded back once unlocked.
     */
    private fun onLockedPositionChanged(lockedPosition: Point?) {
        isPositionLocked = lockedPosition != null

        if (lockedPosition != null) {
            savePosition()
            setPosition(lockedPosition.x, lockedPosition.y)
        } else {
            loadPosition()
        }
    }

    /** Positions are shared with the View based menus, saved per orientation. */
    private fun loadPosition() {
        positionOrientation = displayConfigManager.displayConfig.orientation

        val savedPosition = positionDataSource.loadMenuPosition(positionOrientation)
        if (savedPosition != null && (savedPosition.x != 0 || savedPosition.y != 0)) {
            setPosition(savedPosition.x, savedPosition.y)
        } else {
            isPositionSet = false
            if (windowSize != IntSize.Zero) setDefaultPosition()
        }
    }

    private fun savePosition() {
        if (!isPositionSet) return
        positionDataSource.saveMenuPosition(Point(layoutParams.x, layoutParams.y), positionOrientation)
    }

    /** Same as the View based menus: horizontally centered, right above the vertical center. */
    private fun setDefaultPosition() {
        val displaySize = displayConfigManager.displayConfig.sizePx
        setPosition(
            x = (displaySize.x - windowSize.width) / 2,
            y = displaySize.y / 2 - windowSize.height,
        )
    }

    /** The window is kept inside the display. */
    private fun setPosition(x: Int, y: Int) {
        isPositionSet = true

        val displaySize = displayConfigManager.displayConfig.sizePx
        val newX = x.coerceIn(0, max(0, displaySize.x - windowSize.width))
        val newY = y.coerceIn(0, max(0, displaySize.y - windowSize.height))
        if (newX == layoutParams.x && newY == layoutParams.y) return

        updateLayoutParams {
            this.x = newX
            this.y = newY
        }
    }

    @Composable
    override fun AnimatedVisibilityScope.WindowEntries(
        entries: List<OverlayEntry>,
        entryContent: @Composable AnimatedVisibilityScope.(OverlayEntry) -> Unit,
    ) {
        MenuEntries(
            entries = entries,
            menuWindow = this@MenuWindowHost,
            screenOverlayWindow = screenOverlayWindow,
            onContentMeasured = ::onContentMeasured,
            entryContent = entryContent,
        )
    }

    private fun onContentMeasured(size: IntSize, isLookahead: Boolean) {
        // The content is removed at the end of the window exit animation, keep the last size for the next show.
        if (size.width == 0 || size.height == 0) return

        if (isLookahead) targetContentSize = size
        else currentContentSize = size

        // Measure is called during the layout pass of the window: resize it once this pass is completed.
        if (isWindowResizePosted) return
        isWindowResizePosted = true
        mainHandler.post(windowResizeRunnable)
    }

    private fun fitWindowToContent() {
        val newWindowSize =
            if (targetContentSize == currentContentSize) targetContentSize
            else IntSize(
                width = maxOf(windowSize.width, targetContentSize.width, currentContentSize.width),
                height = maxOf(windowSize.height, targetContentSize.height, currentContentSize.height),
            )

        if (newWindowSize == windowSize) return
        windowSize = newWindowSize

        updateLayoutParams {
            width = newWindowSize.width
            height = newWindowSize.height
        }

        // A bigger window can go out of the display
        if (isPositionSet) setPosition(layoutParams.x, layoutParams.y)
        else setDefaultPosition()
    }
}
