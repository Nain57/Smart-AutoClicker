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

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.FrameLayout
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher

import androidx.annotation.MainThread
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack.OverlayEntry
import com.buzbuz.smartautoclicker.core.ui.R as UiR

/**
 * Fullscreen and focusable window, allowing text input. Every dialog of the back stack is displayed in this single
 * window: navigating between dialogs is only a recomposition.
 *
 * As the View based dialogs, the dialogs are displayed in expanded and non draggable bottom sheets. The scrims are
 * drawn by the composition instead of using FLAG_DIM_BEHIND, so they fade while the sheets slide.
 *
 * Back is handled for the key and the gesture, all going through [onBackPressed]:
 * - the key is filtered by the accessibility service, before reaching any window, and given by
 * OverlayWindowsController.
 * - the gesture is delivered to the focused window: as an OnBackInvokedCallback when predictive back is enabled
 * (Android 16+, targetSdk 36+), or as a back key event synthesized in the window otherwise.
 */
internal class DialogWindowHost(
    context: Context,
    backStack: OverlayBackStack,
    content: OverlayContentProvider,
    onBackFallback: () -> Unit,
) : OverlayWindowHost(context, backStack, content, onBackFallback) {

    override val layoutParams: WindowManager.LayoutParams = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.MATCH_PARENT,
        OVERLAY_WINDOW_TYPE,
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
    ).apply {
        softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
    }

    // The scrims and the sheets have their own animations, see WindowEntries
    override val windowEnterTransition: EnterTransition = EnterTransition.None
    override val windowExitTransition: ExitTransition = ExitTransition.None

    /**
     * The window keeps the focus during its exit animation: a back received meanwhile is for the window below, but
     * as it can't be forwarded, it is dropped.
     */
    @MainThread
    fun onBackPressed() {
        if (isShown) onBackPressedDispatcher.onBackPressed()
    }

    override fun createRootView(): FrameLayout =
        BackGestureRootLayout(context, ::onBackPressed)

    /**
     * Each dialog has its own sheet, as the View based dialogs have their own window: a dialog hiding the previous
     * one slides in while the previous one slides out, a dialog displayed over the previous one slides in over it,
     * with an additional scrim.
     *
     * The window exit waits for its scrim fade, and the sheets slide out with the same duration.
     */
    @Composable
    override fun AnimatedVisibilityScope.WindowEntries(
        entries: List<OverlayEntry>,
        entryContent: @Composable (OverlayEntry) -> Unit,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scrim(
                modifier = Modifier.animateEnterExit(
                    enter = fadeIn(tween(SHEET_SHOW_DURATION_MS)),
                    exit = fadeOut(tween(SHEET_HIDE_DURATION_MS)),
                ),
            )

            AnimatedEntryLayers(
                entries = entries,
                visible = transition.targetState == EnterExitState.Visible,
                modifier = Modifier.fillMaxSize(),
            ) { entry, isOverAnotherLayer ->
                Box(modifier = Modifier.fillMaxSize()) {
                    if (isOverAnotherLayer) {
                        Scrim(
                            modifier = Modifier.animateEnterExit(
                                enter = fadeIn(tween(SHEET_SHOW_DURATION_MS)),
                                exit = fadeOut(tween(SHEET_HIDE_DURATION_MS)),
                            ),
                        )
                    }

                    Sheet(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .animateEnterExit(
                                enter = slideInVertically(
                                    tween(SHEET_SHOW_DURATION_MS, easing = LinearOutSlowInEasing),
                                ) { it },
                                exit = slideOutVertically(
                                    tween(SHEET_HIDE_DURATION_MS, easing = FastOutLinearInEasing),
                                ) { it },
                            ),
                    ) {
                        entryContent(entry)
                    }
                }
            }
        }
    }
}

/** Blocks the touches to the sheets below it. As the View based dialogs, touching it doesn't dismiss the dialog. */
@Composable
private fun Scrim(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SCRIM_COLOR)
            .pointerInput(Unit) { },
    )
}

@Composable
private fun Sheet(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .widthIn(max = SHEET_MAX_WIDTH)
            .fillMaxWidth()
            .clip(SHEET_SHAPE)
            .background(sheetBackgroundColor())
            .pointerInput(Unit) { }
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        content()
    }
}

// TODO: use the overlay theme, with dynamic colors
@Composable
private fun sheetBackgroundColor(): Color =
    colorResource(
        if (isSystemInDarkTheme()) UiR.color.md_theme_dark_background
        else UiR.color.md_theme_light_background
    )

/**
 * Receives the back gesture delivered to the window. The back keys filtered by the accessibility service never reach
 * it, so there is no double handling.
 */
@SuppressLint("ViewConstructor") // Only created from code
private class BackGestureRootLayout(
    context: Context,
    private val onBack: () -> Unit,
) : FrameLayout(context) {

    private val onBackInvokedCallback: Any? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) OnBackInvokedCallback { onBack() }
        else null

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            findOnBackInvokedDispatcher()?.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                onBackInvokedCallback as OnBackInvokedCallback,
            )
        }
    }

    override fun onDetachedFromWindow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            findOnBackInvokedDispatcher()?.unregisterOnBackInvokedCallback(
                onBackInvokedCallback as OnBackInvokedCallback,
            )
        }
        super.onDetachedFromWindow()
    }

    /** Without predictive back, the gesture is synthesized as a back key event, dispatched to the focused window. */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (super.dispatchKeyEvent(event)) return true
        if (event.keyCode != KeyEvent.KEYCODE_BACK) return false

        if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) onBack()
        return true
    }
}

private val SCRIM_COLOR = Color.Black.copy(alpha = 0.5f)

/** Same values as Widget.Material3.BottomSheet.Modal. */
private val SHEET_SHAPE = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private val SHEET_MAX_WIDTH = 640.dp

private const val SHEET_SHOW_DURATION_MS = 250
private const val SHEET_HIDE_DURATION_MS = 150
