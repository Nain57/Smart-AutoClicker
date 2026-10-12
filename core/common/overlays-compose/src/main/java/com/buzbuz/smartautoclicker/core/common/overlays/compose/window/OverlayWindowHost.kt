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
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.setViewTreeOnBackPressedDispatcherOwner
import androidx.annotation.MainThread
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner

import com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack.OverlayEntry

import kotlinx.coroutines.flow.filter

/**
 * A WindowManager window hosting a Compose hierarchy, outside of any Activity.
 *
 * Provides the view tree owners an Activity would normally provide (lifecycle, saved state, back dispatcher). The
 * ViewModelStoreOwner and the LifecycleOwner of the content are provided per entry, by [OverlayEntryContent].
 *
 * The [onBackPressedDispatcher] is always provided, as BackHandler requires one, but it only receives the back events
 * a subclass dispatches to it.
 *
 * Hiding and destroying are animated: the window is kept visible, touchable and RESUMED until the exit animation is
 * completed. Below STARTED, the frame clock of the composition is paused and the animation would never complete.
 *
 * Single use: once destroyed, a new instance must be created.
 *
 * @param context must serve the WindowManager of the accessibility service, see core:common:overlays OverlayContext.
 * @param onBackFallback called when no BackHandler in the composition consumed the back event.
 */
internal abstract class OverlayWindowHost(
    protected val context: Context,
    private val backStack: OverlayBackStack,
    private val content: OverlayContentProvider,
    onBackFallback: () -> Unit,
) : LifecycleOwner, SavedStateRegistryOwner, OnBackPressedDispatcherOwner {

    private val lifecycleRegistry: LifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController: SavedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateController.savedStateRegistry
    override val onBackPressedDispatcher: OnBackPressedDispatcher = OnBackPressedDispatcher(onBackFallback)

    protected val windowManager: WindowManager = context.getSystemService(WindowManager::class.java)

    protected abstract val layoutParams: WindowManager.LayoutParams
    private var shownFlags: Int = 0

    protected open val windowEnterTransition: EnterTransition =
        fadeIn(tween(WINDOW_SHOW_DURATION_MS))
    protected open val windowExitTransition: ExitTransition =
        fadeOut(tween(WINDOW_HIDE_DURATION_MS))

    private var rootView: View? = null
    private var composeView: ComposeView? = null

    /** Kept after the entries are removed from the back stack, to be displayed during the window exit animation. */
    private val displayedEntries = mutableStateOf<List<OverlayEntry>>(emptyList())
    private val contentVisibility = MutableTransitionState(false)
    private var isWindowShown: Boolean = false
    private var isDestroyRequested: Boolean = false

    /** True if the window is, or is animating to, shown. */
    val isShown: Boolean
        get() = contentVisibility.targetState && !isDestroyRequested

    /** Add the window, hidden. */
    @MainThread
    fun create() {
        check(lifecycleRegistry.currentState == Lifecycle.State.INITIALIZED) { "OverlayWindowHost is single use" }

        savedStateController.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED

        val compose = ComposeView(context).apply { setContent { WindowContent() } }
        val root = createRootView().apply {
            addView(compose)
            setViewTreeLifecycleOwner(this@OverlayWindowHost)
            setViewTreeSavedStateRegistryOwner(this@OverlayWindowHost)
            setViewTreeOnBackPressedDispatcherOwner(this@OverlayWindowHost)
        }

        shownFlags = layoutParams.flags
        applyWindowVisibility(root, shown = false)
        onBeforeWindowAdded()
        windowManager.addView(root, layoutParams)

        rootView = root
        composeView = compose
    }

    /** @param entries the entries to display, from the bottom-most to the top-most one. Must not be empty. */
    @MainThread
    fun setEntries(entries: List<OverlayEntry>) {
        displayedEntries.value = entries
    }

    @MainThread
    fun setShown(shown: Boolean) {
        if (rootView == null || isDestroyRequested) return

        if (shown) {
            setWindowShown(true)
            contentVisibility.targetState = true
        } else {
            contentVisibility.targetState = false
            if (contentVisibility.isExited()) onContentExited()
        }
    }

    /** @param animate false to remove the window immediately, skipping the exit animation. */
    @MainThread
    fun destroy(animate: Boolean = true) {
        if (rootView == null) return

        isDestroyRequested = true
        contentVisibility.targetState = false
        if (!animate || !isWindowShown || contentVisibility.isExited()) removeWindow()
    }

    /** Apply a change to the [layoutParams] of the window, if it is attached. */
    @MainThread
    protected fun updateLayoutParams(update: WindowManager.LayoutParams.() -> Unit) {
        layoutParams.update()
        rootView?.let { windowManager.updateViewLayout(it, layoutParams) }
    }

    /** The root view of the window, containing the ComposeView. */
    protected open fun createRootView(): FrameLayout = FrameLayout(context)

    /** Windows of the same type are stacked in the order they are added: a window added here is below this one. */
    protected open fun onBeforeWindowAdded(): Unit = Unit

    /** Called once the window is removed, after its composition is disposed. */
    protected open fun onAfterWindowRemoved(): Unit = Unit

    /**
     * Displays the entries of the window, inside the window show/hide animation. Parts of the content can have their
     * own show/hide animation with [AnimatedVisibilityScope.animateEnterExit], the window waits for them to complete.
     *
     * @param entries the entries to display, from the bottom-most to the top-most one. Never empty.
     * @param entryContent the content of an entry, with its saved state, ViewModels and lifecycle.
     */
    @Composable
    protected abstract fun AnimatedVisibilityScope.WindowEntries(
        entries: List<OverlayEntry>,
        entryContent: @Composable (OverlayEntry) -> Unit,
    )

    @Composable
    private fun WindowContent() {
        val stateHolder = rememberSaveableStateHolder()
        val savedEntryIds = remember { mutableSetOf<Long>() }
        val backStackEntries by backStack.entries.collectAsState()

        SideEffect {
            val aliveIds = backStackEntries.mapTo(mutableSetOf(), OverlayEntry::id)
            val removedIds = savedEntryIds.filterNot(aliveIds::contains)
            removedIds.forEach(stateHolder::removeState)
            savedEntryIds.removeAll(removedIds.toSet())
        }

        LaunchedEffect(Unit) {
            snapshotFlow { contentVisibility.isExited() }
                .filter { it }
                .collect { onContentExited() }
        }

        AnimatedVisibility(
            visibleState = contentVisibility,
            enter = windowEnterTransition,
            exit = windowExitTransition,
        ) {
            val entries = displayedEntries.value
            if (entries.isEmpty()) return@AnimatedVisibility

            WindowEntries(entries) { entry ->
                SideEffect { savedEntryIds.add(entry.id) }
                stateHolder.SaveableStateProvider(entry.id) {
                    OverlayEntryContent(entry, backStack, content)
                }
            }
        }
    }

    private fun onContentExited() {
        if (contentVisibility.targetState) return

        // Called from the composition: removing the window from there would dispose it while it is running.
        if (isDestroyRequested) rootView?.post(::removeWindow)
        else setWindowShown(false)
    }

    private fun setWindowShown(shown: Boolean) {
        val root = rootView ?: return
        if (isWindowShown == shown) return

        applyWindowVisibility(root, shown)
        windowManager.updateViewLayout(root, layoutParams)
        lifecycleRegistry.currentState = if (shown) Lifecycle.State.RESUMED else Lifecycle.State.CREATED
    }

    /** A hidden window is kept attached to keep its saved states, so it must stop intercepting touches and focus. */
    private fun applyWindowVisibility(root: View, shown: Boolean) {
        isWindowShown = shown
        root.visibility = if (shown) View.VISIBLE else View.GONE
        layoutParams.flags = if (shown) shownFlags else shownFlags or HIDDEN_FLAGS
    }

    private fun removeWindow() {
        val root = rootView ?: return

        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        composeView?.disposeComposition()
        windowManager.removeViewImmediate(root)

        rootView = null
        composeView = null
        onAfterWindowRemoved()
    }
}

internal fun MutableTransitionState<Boolean>.isExited(): Boolean =
    isIdle && !currentState && !targetState

private const val HIDDEN_FLAGS: Int =
    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE

/** Same durations as the View based overlay menus. */
internal const val WINDOW_SHOW_DURATION_MS = 250
internal const val WINDOW_HIDE_DURATION_MS = 150

/** The type of window used for the overlays. */
internal const val OVERLAY_WINDOW_TYPE: Int = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
