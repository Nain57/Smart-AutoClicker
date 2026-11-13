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
package com.buzbuz.smartautoclicker.core.common.overlays.internal.window

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager

import androidx.annotation.MainThread
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import androidx.core.view.OneShotPreDrawListener
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner

import com.buzbuz.smartautoclicker.core.base.Dumpable
import com.buzbuz.smartautoclicker.core.base.addDumpTabulationLvl
import com.buzbuz.smartautoclicker.core.base.extensions.safeAddView
import com.buzbuz.smartautoclicker.core.base.extensions.safeRemoveViewImmediate
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.internal.backstack.OverlayBackStackImpl
import com.buzbuz.smartautoclicker.core.common.overlays.internal.backstack.OverlayEntry
import com.buzbuz.smartautoclicker.core.common.overlays.internal.window.splash.OverlayTouchTarget
import com.buzbuz.smartautoclicker.core.common.overlays.internal.window.splash.dispatchScreenTouchEvent
import com.buzbuz.smartautoclicker.core.common.overlays.internal.window.splash.isUnder

import kotlinx.coroutines.flow.StateFlow

import java.io.PrintWriter

/**
 * A WindowManager window hosting a Compose hierarchy, outside of any Activity.
 *
 * Provides the view tree owners an Activity would normally provide (lifecycle, saved state). The ViewModelStoreOwner,
 * the LifecycleOwner and the OnBackPressedDispatcherOwner of the content are provided per entry, by
 * [OverlayEntryContent].
 *
 * Its lifecycle is RESUMED once shown and its show animation is completed, STARTED during its show and hide animations,
 * and CREATED while hidden. Below STARTED, the frame clock of the composition is paused and an animation would never
 * complete. Hiding and destroying are animated: the window is kept visible until the exit animation is completed.
 *
 * Touches are only given to the content while one of its entries is RESUMED: they are dropped during the show and hide
 * animations of the window and of its entries, see [OverlayRootLayout].
 *
 * Single use: once destroyed, a new instance must be created.
 *
 * @param context must serve the WindowManager of the accessibility service, see core:common:overlays OverlayContext.
 * @param displayOrientation the orientation of the display, replacing the one of the configuration of the content,
 *                           see [ProvideDisplayOrientation].
 */
internal abstract class OverlayWindowHost(
    protected val context: Context,
    protected val backStack: OverlayBackStackImpl,
    private val content: OverlayContentProvider,
    val displayOrientation: StateFlow<Int>,
) : LifecycleOwner, SavedStateRegistryOwner, OverlayTouchTarget, Dumpable {

    private val lifecycleRegistry: LifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController: SavedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateController.savedStateRegistry

    protected val windowManager: WindowManager = context.getSystemService(WindowManager::class.java)

    protected abstract val layoutParams: WindowManager.LayoutParams
    private var shownFlags: Int = 0

    protected open val windowEnterTransition: EnterTransition =
        fadeIn(tween(WINDOW_SHOW_DURATION_MS))
    protected open val windowExitTransition: ExitTransition =
        fadeOut(tween(WINDOW_HIDE_DURATION_MS))

    private var rootView: View? = null
    private var composeView: ComposeView? = null
    /** True while [rootView] is added to the WindowManager: it is created before, and updating it throws until then. */
    private var isWindowAdded: Boolean = false

    /** Kept after the entries are removed from the back stack, to be displayed during the window exit animation. */
    private val displayedEntries = mutableStateOf<List<OverlayEntry>>(emptyList())
    private val contentVisibility = MutableTransitionState(false)
    private var isWindowShown: Boolean = false
    private var isDestroyRequested: Boolean = false
    private var pendingGlobalLayout: OneShotPreDrawListener? = null

    /** True if the window is, or is animating to, shown. */
    val isShown: Boolean
        get() = contentVisibility.targetState && !isDestroyRequested

    /** True if the touches can be given to the content: one of its entries is shown, and not animating. */
    val isInputEnabled: Boolean
        get() = isWindowShown && displayedEntries.value.any(OverlayEntry::isResumed)

    /** True from a successful [create] until the window is removed, including during the exit animation of [destroy]. */
    val isAttached: Boolean
        get() = isWindowAdded

    private val name: String = "${javaClass.simpleName}@${Integer.toHexString(System.identityHashCode(this))}"

    /**
     * Add the window, hidden.
     *
     * @return false if the window can't be added, as when the accessibility service is unbound or being torn down.
     *         The host is then destroyed.
     */
    @MainThread
    fun create(): Boolean {
        check(lifecycleRegistry.currentState == Lifecycle.State.INITIALIZED) { "OverlayWindowHost is single use" }

        savedStateController.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED

        val compose = ComposeView(context).apply {
            // Kept while the window is re-added by bringToFront
            setParentCompositionContext(createWindowRecomposer())
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnLifecycleDestroyed(this@OverlayWindowHost))
            setContent { ProvideDisplayOrientation(displayOrientation) { KlickrTheme { WindowContent() } } }
        }
        val root = createRootView().apply {
            addView(compose)
            setViewTreeLifecycleOwner(this@OverlayWindowHost)
            setViewTreeSavedStateRegistryOwner(this@OverlayWindowHost)
        }

        rootView = root
        composeView = compose

        shownFlags = layoutParams.flags
        applyWindowVisibility(root, shown = false)
        if (!onBeforeWindowAdded() || !windowManager.safeAddView(root, layoutParams)) {
            Log.w(TAG, "$name: window can't be added")
            releaseWindow(isAttached = false)
            return false
        }

        isWindowAdded = true
        Log.d(TAG, "$name: window added")
        return true
    }

    /** @param entries the entries to display, from the bottom-most to the top-most one. Must not be empty. */
    @MainThread
    fun setEntries(entries: List<OverlayEntry>) {
        if (displayedEntries.value == entries) return

        Log.d(TAG, "$name: entries=${entries.map(OverlayEntry::id)}")
        displayedEntries.value = entries
    }

    @MainThread
    fun setShown(shown: Boolean) {
        if (rootView == null || isDestroyRequested) return

        if (contentVisibility.targetState != shown) Log.d(TAG, "$name: setShown($shown)")
        if (shown) {
            setWindowShown(true)
            contentVisibility.targetState = true
            updateLifecycle()
        } else {
            contentVisibility.targetState = false
            updateLifecycle()
            if (contentVisibility.isExited()) onContentExited()
        }
    }

    /** @param animate false to remove the window immediately, skipping the exit animation. */
    @MainThread
    fun destroy(animate: Boolean = true) {
        if (rootView == null) return

        Log.d(TAG, "$name: destroy(animate=$animate)")
        isDestroyRequested = true
        contentVisibility.targetState = false
        updateLifecycle()
        if (!animate || !isWindowShown || contentVisibility.isExited()) removeWindow()
    }

    /**
     * Move the window over all the other overlay windows. Windows of the same type are stacked in their add order, so
     * it is removed and added again: its composition is kept, but it can blink.
     *
     * @return false if the window can't be added again, see [create]. The host is then destroyed.
     */
    @MainThread
    fun bringToFront(): Boolean {
        val root = rootView ?: return false

        Log.d(TAG, "$name: bring to front")
        cancelPendingGlobalLayout()
        windowManager.safeRemoveViewImmediate(root)
        isWindowAdded = false
        if (!windowManager.safeAddView(root, layoutParams)) {
            Log.w(TAG, "$name: window can't be added again")
            releaseWindow(isAttached = false)
            return false
        }

        isWindowAdded = true
        return true
    }

    override fun isUnder(x: Int, y: Int): Boolean =
        isWindowShown && rootView?.isUnder(x, y) == true

    override fun dispatchScreenTouchEvent(screenEvent: MotionEvent) {
        rootView?.dispatchScreenTouchEvent(screenEvent)
    }

    /**
     * Apply a change to the [layoutParams] of the window, if it is attached. Before, the change is only kept for when it
     * is added: the window is positioned by [onBeforeWindowAdded].
     *
     * Moving a window doesn't lay out its content again: the onGloballyPositioned callbacks of the composition are not
     * called. Notify a global layout once the window is moved, so they are called with the new screen positions.
     */
    @MainThread
    protected fun updateLayoutParams(update: WindowManager.LayoutParams.() -> Unit) {
        layoutParams.update()

        val root = rootView ?: return
        if (!isWindowAdded) return
        windowManager.updateViewLayout(root, layoutParams)
        if (pendingGlobalLayout != null) return
        pendingGlobalLayout = OneShotPreDrawListener.add(root) {
            pendingGlobalLayout = null
            root.viewTreeObserver.dispatchOnGlobalLayout()
        }
    }

    /** Removed without being called when the root view is detached. */
    private fun cancelPendingGlobalLayout() {
        pendingGlobalLayout?.removeListener()
        pendingGlobalLayout = null
    }

    /** The root view of the window, containing the ComposeView. It must drop the touches while input is disabled. */
    protected open fun createRootView(): OverlayRootLayout =
        OverlayRootLayout(context, ::isInputEnabled)

    /**
     * Windows of the same type are stacked in the order they are added: a window added here is below this one.
     *
     * @return false if a window can't be added, see [create]. This window is then not added.
     */
    protected open fun onBeforeWindowAdded(): Boolean = true

    /** Called once the window is removed or failed to be added, after its composition is disposed. */
    protected open fun onAfterWindowRemoved(): Unit = Unit

    /** Called once the window is shown, or hidden at the end of its exit animation. */
    protected open fun onWindowShownChanged(shown: Boolean): Unit = Unit

    /**
     * Displays the entries of the window, inside the window show/hide animation. Parts of the content can have their
     * own show/hide animation with [AnimatedVisibilityScope.animateEnterExit], the window waits for them to complete.
     *
     * @param entries the entries to display, from the bottom-most to the top-most one. Never empty.
     * @param entryContent the content of an entry, with its saved state, ViewModels and lifecycle. Called in the
     *                     scope of the show/hide animation of the entry: it stays STARTED until this animation is
     *                     completed.
     */
    @Composable
    protected abstract fun AnimatedVisibilityScope.WindowEntries(
        entries: List<OverlayEntry>,
        entryContent: @Composable AnimatedVisibilityScope.(OverlayEntry) -> Unit,
    )

    @Composable
    private fun WindowContent() {
        val stateHolder = rememberSaveableStateHolder()
        val savedEntryIds = remember { mutableSetOf<Long>() }
        val backStackEntries by backStack.entries.collectAsState()
        val fullscreenEntry by backStack.fullscreen.collectAsState()

        KeepWindowInsetsListened()

        SideEffect {
            val aliveIds = (backStackEntries + listOfNotNull(fullscreenEntry)).mapTo(mutableSetOf(), OverlayEntry::id)
            val removedIds = savedEntryIds.filterNot(aliveIds::contains)
            removedIds.forEach(stateHolder::removeState)
            savedEntryIds.removeAll(removedIds.toSet())
        }

        LaunchedEffect(Unit) {
            snapshotFlow { contentVisibility.isIdle to contentVisibility.currentState }
                .collect {
                    updateLifecycle()
                    if (contentVisibility.isExited()) onContentExited()
                }
        }

        AnimatedVisibility(
            visibleState = contentVisibility,
            enter = windowEnterTransition,
            exit = windowExitTransition,
        ) {
            val entries = displayedEntries.value
            if (entries.isEmpty()) return@AnimatedVisibility

            WindowEntries(entries) { entry ->
                val isEntryShown = transition.isShown()

                SideEffect { savedEntryIds.add(entry.id) }
                stateHolder.SaveableStateProvider(entry.id) {
                    OverlayEntryContent(entry, backStack, content, isEntryShown)
                }
            }
        }
    }

    /**
     * The same recomposer as the default one of a window, but the default one is cancelled once the window root view
     * is detached. Created for a view never attached instead: it is only cancelled once this host is destroyed.
     */
    private fun createWindowRecomposer(): Recomposer =
        View(context).createLifecycleAwareWindowRecomposer(lifecycle = lifecycle)

    private fun onContentExited() {
        if (contentVisibility.targetState) return

        // Called from the composition: removing the window from there would dispose it while it is running.
        if (isDestroyRequested) rootView?.post(::removeWindow)
        else setWindowShown(false)
    }

    private fun setWindowShown(shown: Boolean) {
        val root = rootView ?: return
        if (isWindowShown == shown) return

        Log.d(TAG, "$name: window ${if (shown) "shown" else "hidden"}")
        applyWindowVisibility(root, shown)
        if (isWindowAdded) windowManager.updateViewLayout(root, layoutParams)
        updateLifecycle()
        onWindowShownChanged(shown)
    }

    /** RESUMED only once shown and the show animation is completed, see the class documentation. */
    private fun updateLifecycle() {
        if (rootView == null) return

        val newState = when {
            !isWindowShown -> Lifecycle.State.CREATED
            !isDestroyRequested && contentVisibility.isShown() -> Lifecycle.State.RESUMED
            else -> Lifecycle.State.STARTED
        }
        if (lifecycleRegistry.currentState == newState) return

        Log.d(TAG, "$name: lifecycle ${lifecycleRegistry.currentState} -> $newState")
        lifecycleRegistry.currentState = newState
    }

    /** A hidden window is kept attached to keep its saved states, so it must stop intercepting touches and focus. */
    private fun applyWindowVisibility(root: View, shown: Boolean) {
        isWindowShown = shown
        root.visibility = if (shown) View.VISIBLE else View.GONE
        layoutParams.flags = if (shown) shownFlags else shownFlags or HIDDEN_FLAGS
    }

    private fun removeWindow() {
        releaseWindow(isAttached = true)
    }

    private fun releaseWindow(isAttached: Boolean) {
        val root = rootView ?: return

        Log.d(TAG, "$name: window ${if (isAttached) "removed" else "released without being added"}")
        cancelPendingGlobalLayout()
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        composeView?.disposeComposition()
        if (isAttached) windowManager.safeRemoveViewImmediate(root)

        isWindowAdded = false
        rootView = null
        composeView = null
        onAfterWindowRemoved()
    }

    override fun dump(writer: PrintWriter, prefix: CharSequence) {
        val contentPrefix = prefix.addDumpTabulationLvl()

        writer.apply {
            append(prefix).println("* ${this@OverlayWindowHost.javaClass.simpleName}:")
            append(contentPrefix)
                .append("- lifecycle=${lifecycleRegistry.currentState}; ")
                .append("isAttached=$isWindowAdded; ")
                .append("isWindowShown=$isWindowShown; ")
                .append("isShown=$isShown; ")
                .append("isDestroyRequested=$isDestroyRequested; ")
                .append("isInputEnabled=$isInputEnabled; ")
                .println()
            append(contentPrefix)
                .append("- contentVisibility: ")
                .append("current=${contentVisibility.currentState}; ")
                .append("target=${contentVisibility.targetState}; ")
                .append("isIdle=${contentVisibility.isIdle}; ")
                .println()
            append(contentPrefix)
                .append("- layoutParams: ")
                .append("x=${layoutParams.x}; y=${layoutParams.y}; ")
                .append("width=${layoutParams.width}; height=${layoutParams.height}; ")
                .append("flags=0x${Integer.toHexString(layoutParams.flags)}; ")
                .println()
            append(contentPrefix)
                .append("- displayedEntries=${displayedEntries.value.map(OverlayEntry::id)}")
                .println()
        }
    }
}

/**
 * Replace the orientation of [LocalConfiguration] with the one of the display.
 *
 * A window added outside of any Activity receives the configuration of the process, which follows the top Activity of
 * the application: while an orientation locked Activity is shown below the overlays (as the scenario one), it is the
 * orientation of this Activity, not the one of the display. The screen sizes are swapped to match it.
 *
 * Each ComposeView provides its own [LocalConfiguration], so it must be applied in each of them.
 */
@Composable
internal fun ProvideDisplayOrientation(displayOrientation: StateFlow<Int>, content: @Composable () -> Unit) {
    val orientation by displayOrientation.collectAsState()
    val configuration = LocalConfiguration.current

    val displayConfiguration = remember(configuration, orientation) {
        configuration.withOrientation(orientation)
    }
    CompositionLocalProvider(LocalConfiguration provides displayConfiguration, content = content)
}

private fun Configuration.withOrientation(displayOrientation: Int): Configuration {
    if (displayOrientation == Configuration.ORIENTATION_UNDEFINED || orientation == displayOrientation) return this

    val isLandscape = displayOrientation == Configuration.ORIENTATION_LANDSCAPE
    val isSizeLandscape = screenWidthDp > screenHeightDp
    return Configuration(this).apply {
        orientation = displayOrientation
        if (isLandscape != isSizeLandscape) {
            screenWidthDp = this@withOrientation.screenHeightDp
            screenHeightDp = this@withOrientation.screenWidthDp
        }
    }
}

/**
 * Compose listens to the window insets of a ComposeView only while a composable reads them, and stops when the last one
 * leaves the composition. If that happens during an insets animation, as when the window content exits while the ime
 * hides, onEnd is never received: Compose then ignores all the following insets, and WindowInsets.isImeVisible stays
 * true forever. Reading them here, outside of the window content, keeps the listeners for the whole window lifetime.
 */
@Composable
private fun KeepWindowInsetsListened() {
    WindowInsets.ime
}

internal fun MutableTransitionState<Boolean>.isExited(): Boolean =
    isIdle && !currentState && !targetState

/** True once the show animation is completed, and no hide animation is requested. */
internal fun MutableTransitionState<Boolean>.isShown(): Boolean =
    isIdle && currentState && targetState

/** True once the show animation of the content is completed, including the animateEnterExit of its children. */
internal fun Transition<EnterExitState>.isShown(): Boolean =
    currentState == EnterExitState.Visible && targetState == EnterExitState.Visible

private const val TAG = "OverlayWindowHost"

private const val HIDDEN_FLAGS: Int =
    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE

/** Same durations as the View based overlay menus. */
internal const val WINDOW_SHOW_DURATION_MS = 250
internal const val WINDOW_HIDE_DURATION_MS = 150

/** The type of window used for the overlays. */
internal const val OVERLAY_WINDOW_TYPE: Int = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY

/**
 * Place the window at the origin of the display, cutout and system bars included: positions in it are screen positions.
 * To be used with FLAG_LAYOUT_IN_SCREEN and FLAG_LAYOUT_NO_LIMITS.
 */
internal fun WindowManager.LayoutParams.setLayoutInScreenOrigin() {
    gravity = Gravity.TOP or Gravity.START
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        fitInsetsTypes = 0
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
    }
}
