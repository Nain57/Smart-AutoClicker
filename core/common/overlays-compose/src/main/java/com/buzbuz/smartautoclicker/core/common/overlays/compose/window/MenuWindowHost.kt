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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.window

import android.content.Context
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.IntSize

import com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack.OverlayEntry

/** Gives the menus control over the window they are displayed in. */
interface OverlayMenuWindow {
    /** Move the window. Must be done on the window, as it wraps its content: an offset modifier would be clipped. */
    fun moveBy(dx: Int, dy: Int)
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
 * A [ScreenOverlayWindow] is added just before this window, so it is always below it. The menus display content in
 * it with [ScreenOverlay].
 */
internal class MenuWindowHost(
    context: Context,
    backStack: OverlayBackStack,
    content: OverlayContentProvider,
) : OverlayWindowHost(context, backStack, content, onBackFallback = {}), OverlayMenuWindow {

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
    private val screenOverlayWindow: ScreenOverlayWindow = ScreenOverlayWindow(context, this, this)

    private val mainHandler: Handler = Handler(Looper.getMainLooper())

    private var targetContentSize: IntSize = IntSize.Zero
    private var currentContentSize: IntSize = IntSize.Zero
    private var windowSize: IntSize = IntSize.Zero
    private var isWindowResizePosted: Boolean = false

    // TODO: clamp to the display bounds and persist with OverlayMenuPositionDataSource
    override fun moveBy(dx: Int, dy: Int) {
        updateLayoutParams {
            x += dx
            y += dy
        }
    }

    override fun onBeforeWindowAdded() {
        screenOverlayWindow.attach()
    }

    override fun onAfterWindowRemoved() {
        screenOverlayWindow.detach()
    }

    @Composable
    override fun AnimatedVisibilityScope.WindowEntries(
        entries: List<OverlayEntry>,
        entryContent: @Composable (OverlayEntry) -> Unit,
    ) {
        val windowAnimation = remember(transition) {
            MenuVisibilityAnimation(
                transition = transition,
                enterSpec = tween(WINDOW_SHOW_DURATION_MS),
                exitSpec = tween(WINDOW_HIDE_DURATION_MS),
            )
        }

        CompositionLocalProvider(
            LocalOverlayMenuWindow provides this@MenuWindowHost,
            LocalScreenOverlayWindow provides screenOverlayWindow,
        ) {
            LookaheadScope {
                Box(
                    modifier = Modifier
                        // The window size lags behind the content one: never let it constrain the content
                        .wrapContentSize(Alignment.TopStart, unbounded = true)
                        .reportContentSize(::onContentMeasured),
                ) {
                    // Only one menu at a time: fade through between them
                    AnimatedContent(
                        targetState = entries.last(),
                        transitionSpec = {
                            fadeIn(tween(ENTRY_ENTER_DURATION_MS, delayMillis = ENTRY_EXIT_DURATION_MS)) togetherWith
                                    fadeOut(tween(ENTRY_EXIT_DURATION_MS))
                        },
                        contentKey = OverlayEntry::id,
                        label = "MenuEntryTransition",
                    ) { entry ->
                        val animations = remember(transition) {
                            listOf(
                                windowAnimation,
                                MenuVisibilityAnimation(
                                    transition = transition,
                                    enterSpec = tween(ENTRY_ENTER_DURATION_MS, delayMillis = ENTRY_EXIT_DURATION_MS),
                                    exitSpec = tween(ENTRY_EXIT_DURATION_MS),
                                ),
                            )
                        }

                        CompositionLocalProvider(LocalMenuVisibilityAnimations provides animations) {
                            entryContent(entry)
                        }
                    }
                }
            }
        }
    }

    private fun onContentMeasured(size: IntSize, isLookahead: Boolean) {
        // The content is removed at the end of the window exit animation, keep the last size for the next show.
        if (size.width == 0 || size.height == 0) return

        if (isLookahead) targetContentSize = size
        else currentContentSize = size

        // Measure is called during the layout pass of the window: resize it once this pass is completed.
        if (isWindowResizePosted) return
        isWindowResizePosted = true
        mainHandler.post {
            isWindowResizePosted = false
            fitWindowToContent()
        }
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
    }
}

private fun Modifier.reportContentSize(onMeasured: (size: IntSize, isLookahead: Boolean) -> Unit): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        onMeasured(IntSize(placeable.width, placeable.height), isLookingAhead)

        layout(placeable.width, placeable.height) {
            placeable.place(0, 0)
        }
    }

/** Fade through between two menus. */
private const val ENTRY_ENTER_DURATION_MS = 210
private const val ENTRY_EXIT_DURATION_MS = 90
