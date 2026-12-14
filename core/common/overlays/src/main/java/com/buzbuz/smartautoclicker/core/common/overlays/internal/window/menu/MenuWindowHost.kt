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
package com.buzbuz.smartautoclicker.core.common.overlays.internal.window.menu

import android.content.Context
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Point
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.WindowManager

import androidx.annotation.VisibleForTesting
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize

import com.buzbuz.smartautoclicker.core.base.addDumpTabulationLvl
import com.buzbuz.smartautoclicker.core.common.overlays.OverlayMenuWindow
import com.buzbuz.smartautoclicker.core.common.overlays.internal.backstack.OverlayBackStackImpl
import com.buzbuz.smartautoclicker.core.common.overlays.internal.backstack.OverlayEntry
import com.buzbuz.smartautoclicker.core.common.overlays.internal.window.OVERLAY_WINDOW_TYPE
import com.buzbuz.smartautoclicker.core.common.overlays.internal.window.OverlayContentProvider
import com.buzbuz.smartautoclicker.core.common.overlays.internal.window.OverlayWindowHost
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.MenuDestination
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager

import kotlinx.coroutines.flow.StateFlow

import java.io.PrintWriter

import kotlin.math.max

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
 * The window is kept inside the display. Each menu has its own position per orientation, see
 * [MenuDestination.menuPositionKey]: it is saved when the menu is dismissed, and restored when it is displayed again.
 * While switching between two menus, the window keeps the position of the previous one until it has faded out, then
 * moves to the one of the new menu. Until the user moves a menu, it is at its [MenuDestination.defaultMenuPosition],
 * kept out of the display cutout and the system bars.
 * While the position is locked, the window is moved to the locked position and can't be moved.
 *
 * A [ScreenOverlayWindow] is added just before this window, so it is always below it. The menus display content in
 * it with [ScreenOverlay].
 */
internal class MenuWindowHost(
    context: Context,
    backStack: OverlayBackStackImpl,
    content: OverlayContentProvider,
    private val displayConfigManager: DisplayConfigManager,
    private val positionDataSource: OverlayMenuPositionDataSource,
    displayOrientation: StateFlow<Int>,
) : OverlayWindowHost(context, backStack, content, displayOrientation), OverlayMenuWindow {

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
    /** The menu entries in the composition, two of them while switching between menus. */
    private val composedEntries: MutableList<OverlayEntry> = mutableListOf()
    /** The menu the current position belongs to, it is saved for it. Null until a menu is composed. */
    private var positionMenu: MenuDestination? = null
    /** The orientation the current position belongs to, it is saved for it. */
    private var positionOrientation: Int = Configuration.ORIENTATION_UNDEFINED
    /**
     * The position of the window, before being kept inside the display: the window size changes, the saved position
     * must be kept. Null for the default position of the menu, computed each time the size of the window changes.
     */
    private var requestedPosition: Point? = null

    private val lockedPositionListener: (Point?) -> Unit = ::onLockedPositionChanged
    override var isPositionLocked: Boolean by mutableStateOf(false)
        private set

    override fun moveBy(dx: Int, dy: Int) {
        if (positionDataSource.isPositionLocked() || positionMenu == null) return

        requestedPosition = Point(layoutParams.x + dx, layoutParams.y + dy).coercedInDisplay()
        applyPosition()
    }

    /** Called by [MenuEntries] once the content of a menu entry is composed. */
    internal fun onMenuEntryComposed(entry: OverlayEntry) {
        composedEntries.add(entry)
        onComposedEntriesChanged()
    }

    /** Called by [MenuEntries] once the content of a menu entry has left the composition, at the end of its exit. */
    internal fun onMenuEntryDisposed(entry: OverlayEntry) {
        composedEntries.remove(entry)
        onComposedEntriesChanged()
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
        composedEntries.clear()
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
                .append("menu=${positionMenu?.menuPositionKey}; ")
                .append("requested=$requestedPosition; ")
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
            append(contentPrefix)
                .append("- composedEntries=${composedEntries.map(OverlayEntry::id)}")
                .println()
        }
        screenOverlayWindow.dump(writer, contentPrefix)
    }

    private fun onOrientationChanged() {
        Log.d(TAG, "Orientation changed: $positionOrientation -> ${displayConfigManager.displayConfig.orientation}")
        savePosition()
        loadPosition()
    }

    /**
     * While switching between two menus, both are composed: the window keeps the position of the previous one until it
     * has faded out. Once only one menu is composed, the window moves to its position.
     */
    private fun onComposedEntriesChanged() {
        val menu = composedEntries.singleOrNull()?.destination as? MenuDestination ?: return
        if (menu.menuPositionKey == positionMenu?.menuPositionKey) {
            positionMenu = menu
            return
        }

        Log.d(TAG, "Menu changed: ${positionMenu?.menuPositionKey} -> ${menu.menuPositionKey}")
        savePosition()
        positionMenu = menu
        loadPosition()
    }

    /**
     * The data source notifies before locking and after unlocking: the user position can still be saved before being
     * replaced by the locked one, and is the one loaded back once unlocked.
     */
    private fun onLockedPositionChanged(lockedPosition: Point?) {
        Log.d(TAG, "Locked position changed: $lockedPosition")
        isPositionLocked = lockedPosition != null

        if (lockedPosition != null) {
            savePosition()
            requestedPosition = Point(lockedPosition)
            applyPosition()
        } else {
            loadPosition()
        }
    }

    private fun loadPosition() {
        val menu = positionMenu ?: return
        positionOrientation = displayConfigManager.displayConfig.orientation

        val savedPosition = positionDataSource.loadMenuPosition(
            menuKey = menu.menuPositionKey,
            orientation = positionOrientation,
            useLegacyFallback = menu.usesLegacyMenuPosition,
        )
        Log.d(TAG, "Load position of ${menu.menuPositionKey} for orientation $positionOrientation: $savedPosition")

        // The previous versions saved (0, 0) as no position
        requestedPosition = savedPosition?.takeIf { it.x != 0 || it.y != 0 }
        applyPosition()
    }

    /** The default position is not saved: a menu never moved by the user follows its default position. */
    private fun savePosition() {
        val menu = positionMenu ?: return
        val position = requestedPosition ?: return
        positionDataSource.saveMenuPosition(menu.menuPositionKey, position, positionOrientation)
    }

    /**
     * Move the window to its [requestedPosition], or to the default position of its menu, kept inside the display. The
     * default position requires the size of the window: it is applied once known.
     */
    private fun applyPosition() {
        val menu = positionMenu ?: return

        val newPosition = requestedPosition?.coercedInDisplay()
            ?: if (windowSize == IntSize.Zero) return else menu.getDefaultPosition()
        if (newPosition.x == layoutParams.x && newPosition.y == layoutParams.y) return

        updateLayoutParams {
            this.x = newPosition.x
            this.y = newPosition.y
        }
    }

    /** Kept in the safe area. If the menu is bigger, it goes over the insets, but stays inside the display. */
    private fun MenuDestination.getDefaultPosition(): Point {
        val displayConfig = displayConfigManager.displayConfig
        val insets = displayConfig.safeInsetsPx
        val safeArea = IntRect(
            left = insets.left,
            top = insets.top,
            right = displayConfig.sizePx.x - insets.right,
            bottom = displayConfig.sizePx.y - insets.bottom,
        )

        val position: IntOffset = defaultMenuPosition.getPosition(safeArea, windowSize, displayConfig.orientation)
        return Point(
            position.x.coerceIn(safeArea.left, max(safeArea.left, safeArea.right - windowSize.width)),
            position.y.coerceIn(safeArea.top, max(safeArea.top, safeArea.bottom - windowSize.height)),
        ).coercedInDisplay()
    }

    private fun Point.coercedInDisplay(): Point {
        val displaySize = displayConfigManager.displayConfig.sizePx
        return Point(
            x.coerceIn(0, max(0, displaySize.x - windowSize.width)),
            y.coerceIn(0, max(0, displaySize.y - windowSize.height)),
        )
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
            onEntryComposed = ::onMenuEntryComposed,
            onEntryDisposed = ::onMenuEntryDisposed,
            entryContent = entryContent,
        )
    }

    @VisibleForTesting
    internal fun onContentMeasured(size: IntSize, isLookahead: Boolean) {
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

        // A bigger window can go out of the display, and the default position depends on the size
        applyPosition()
    }
}

private const val TAG = "MenuWindowHost"
