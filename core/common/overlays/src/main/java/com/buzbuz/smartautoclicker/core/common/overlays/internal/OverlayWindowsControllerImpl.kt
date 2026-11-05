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
package com.buzbuz.smartautoclicker.core.common.overlays.internal

import android.content.Context
import android.graphics.Point
import android.util.Log
import android.view.KeyEvent

import androidx.annotation.MainThread

import com.buzbuz.smartautoclicker.core.base.addDumpTabulationLvl
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayEntries
import com.buzbuz.smartautoclicker.core.common.overlays.OverlayWindowsController
import com.buzbuz.smartautoclicker.core.common.overlays.internal.backstack.OverlayBackStackImpl
import com.buzbuz.smartautoclicker.core.common.overlays.internal.backstack.OverlayEntry
import com.buzbuz.smartautoclicker.core.common.overlays.internal.backstack.OverlayWindowsState
import com.buzbuz.smartautoclicker.core.common.overlays.internal.backstack.toWindowsState
import com.buzbuz.smartautoclicker.core.common.overlays.internal.keyevent.KeyPressDispatcher
import com.buzbuz.smartautoclicker.core.common.overlays.internal.keyguard.KeyguardStateDataSource
import com.buzbuz.smartautoclicker.core.common.overlays.internal.window.OverlayContentProvider
import com.buzbuz.smartautoclicker.core.common.overlays.internal.window.OverlayWindowHost
import com.buzbuz.smartautoclicker.core.common.overlays.internal.window.dialog.DialogWindowHost
import com.buzbuz.smartautoclicker.core.common.overlays.internal.window.menu.MenuWindowHost
import com.buzbuz.smartautoclicker.core.common.overlays.internal.window.menu.OverlayMenuPositionDataSource
import com.buzbuz.smartautoclicker.core.common.overlays.internal.window.splash.OverlayTouchTarget
import com.buzbuz.smartautoclicker.core.common.overlays.internal.window.splash.SplashWindowHost
import com.buzbuz.smartautoclicker.core.common.overlays.internal.window.toContentProvider
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager
import com.buzbuz.smartautoclicker.core.settings.domain.SettingsRepository

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

import java.io.PrintWriter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class OverlayWindowsControllerImpl @Inject constructor(
    private val backStack: OverlayBackStackImpl,
    private val displayConfigManager: DisplayConfigManager,
    private val menuPositionDataSource: OverlayMenuPositionDataSource,
    private val keyguardStateDataSource: KeyguardStateDataSource,
    settingsRepository: SettingsRepository,
    entries: Set<@JvmSuppressWildcards OverlayEntries>,
) : OverlayWindowsController {

    /** Hides all windows without touching the back stack. For a running scenario... */
    private val _isSuspended: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val isSuspended: StateFlow<Boolean> = _isSuspended

    @OptIn(ExperimentalCoroutinesApi::class)
    private val isHiddenByKeyguard: Flow<Boolean> = settingsRepository.showOnLockScreenFlow
        .distinctUntilChanged()
        .flatMapLatest { showOnLockScreen ->
            if (showOnLockScreen) flowOf(false) else keyguardStateDataSource.isKeyguardVisibleFlow
        }
        .distinctUntilChanged()
        .onEach { hidden ->
            Log.d(TAG, "isHiddenByKeyguard=$hidden")
            lastIsHiddenByKeyguard = hidden
        }
    /** The last value of [isHiddenByKeyguard], for the dump. */
    private var lastIsHiddenByKeyguard: Boolean = false

    private val content: OverlayContentProvider = entries.toContentProvider()

    /** The configuration of the windows follows the top Activity of the application, not the display: see the hosts. */
    private val displayOrientation: MutableStateFlow<Int> =
        MutableStateFlow(displayConfigManager.displayConfig.orientation)
    private val orientationListener: (Context) -> Unit = {
        displayOrientation.value = displayConfigManager.displayConfig.orientation
    }

    private var mainScope: CoroutineScope? = null
    private var context: Context? = null

    private var menuHost: MenuWindowHost? = null
    private var dialogHost: DialogWindowHost? = null
    private var fullscreenHost: SplashWindowHost? = null
    /** Hosts destroyed but still attached during their exit animation, removed immediately by [stop]. */
    private val exitingHosts: MutableSet<OverlayWindowHost> = mutableSetOf()
    /** The fullscreen host during its exit animation: the next one is shown once it is removed, they never cross fade. */
    private val exitingFullscreenHost: MutableStateFlow<SplashWindowHost?> = MutableStateFlow(null)

    private val keyPressDispatcher: KeyPressDispatcher = KeyPressDispatcher(::dispatchKeyPress)

    @MainThread
    override fun start(context: Context) {
        if (mainScope != null) {
            Log.d(TAG, "start: already started")
            return
        }

        Log.d(TAG, "start")
        // A service has no display, but the views can request the one of their context (the text selection toolbar)
        this.context = OverlayWindowManagerContext(context)
        displayOrientation.value = displayConfigManager.displayConfig.orientation
        displayConfigManager.addOrientationListener(orientationListener)
        mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).also { mainScope ->
            combine(
                backStack.entries,
                backStack.fullscreen,
                _isSuspended,
                isHiddenByKeyguard,
                exitingFullscreenHost,
            ) { entries, fullscreen, suspended, hiddenByKeyguard, exitingFullscreen ->
                applyWindowsState(
                    state = entries.toWindowsState(),
                    fullscreen = fullscreen,
                    suspended = suspended,
                    hiddenByKeyguard = hiddenByKeyguard,
                    isFullscreenExiting = exitingFullscreen != null,
                )
            }
                .launchIn(mainScope)
        }
    }

    @MainThread
    override fun stop() {
        Log.d(TAG, "stop")
        mainScope?.cancel()
        mainScope = null
        displayConfigManager.removeOrientationListener(orientationListener)

        menuHost?.destroy(animate = false)
        menuHost = null
        dialogHost?.destroy(animate = false)
        dialogHost = null
        fullscreenHost?.destroy(animate = false)
        fullscreenHost = null
        exitingHosts.forEach { it.destroy(animate = false) }
        exitingHosts.clear()
        exitingFullscreenHost.value = null
        keyPressDispatcher.clear()
        _isSuspended.value = false
        lastIsHiddenByKeyguard = false

        context = null
    }

    @MainThread
    override fun setSuspended(suspended: Boolean) {
        if (_isSuspended.value == suspended) return

        Log.d(TAG, "setSuspended: $suspended")
        _isSuspended.value = suspended
    }

    @MainThread
    override fun onKeyEvent(event: KeyEvent): Boolean =
        keyPressDispatcher.dispatch(event)

    override fun lockMenuPosition(position: Point) {
        menuPositionDataSource.lockPosition(position)
    }

    override fun unlockMenuPosition() {
        menuPositionDataSource.unlockPosition()
    }

    private fun dispatchKeyPress(down: KeyEvent): ((KeyEvent) -> Unit)? {
        val keyName = KeyEvent.keyCodeToString(down.keyCode)
        listOfNotNull(backStack.fullscreen.value, backStack.top)
            .filter(OverlayEntry::isResumed)
            .firstNotNullOfOrNull { entry ->
                entry.keyEventHandlers.dispatchKeyPress(down)
                    ?.also { Log.d(TAG, "Key press $keyName consumed by a handler of $entry") }
            }
            ?.let { return it }

        if (down.keyCode == KeyEvent.KEYCODE_BACK && dialogHost?.isShown == true) {
            Log.d(TAG, "Key press $keyName consumed by the dialog window")
            return ::onDialogBackKeyEvent
        }
        return null
    }

    private fun onDialogBackKeyEvent(event: KeyEvent) {
        if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) dialogHost?.onBackPressed()
    }

    /**
     * Once a window can't be added, the back stack is changed by [onWindowAddFailed]: the rest of [state] is outdated,
     * and is not applied. The new back stack is applied next.
     *
     * The suspension doesn't hide the fullscreen window: the tutorial explains why the floating UI was suspended.
     *
     * @param isFullscreenExiting true while the previous fullscreen window plays its exit animation: the new one is
     *                            shown after it.
     */
    private fun applyWindowsState(
        state: OverlayWindowsState,
        fullscreen: OverlayEntry?,
        suspended: Boolean,
        hiddenByKeyguard: Boolean,
        isFullscreenExiting: Boolean,
    ) {
        Log.d(
            TAG,
            "Apply windows state: menu=${state.menu?.id} (shown=${state.isMenuShown}), " +
                    "dialogs=${state.dialogs.map(OverlayEntry::id)} (shown=${state.isDialogShown}), " +
                    "fullscreen=${fullscreen?.id} (previous exiting=$isFullscreenExiting), " +
                    "suspended=$suspended, hiddenByKeyguard=$hiddenByKeyguard",
        )
        exitingHosts.removeAll { !it.isAttached }

        val previousHosts = listOf(menuHost, dialogHost)
        val isStackHidden = suspended || hiddenByKeyguard

        val menuEntries = listOfNotNull(state.menu)
        menuHost = menuHost.update(
            entries = menuEntries,
            shown = state.isMenuShown && !isStackHidden,
            factory = ::createMenuHost,
        )
        if (menuHost == null && menuEntries.isNotEmpty()) return onWindowAddFailed(menuEntries)

        dialogHost = dialogHost.update(
            entries = state.dialogs,
            shown = state.isDialogShown && !isStackHidden,
            factory = ::createDialogHost,
        )
        if (dialogHost == null && state.dialogs.isNotEmpty()) return onWindowAddFailed(state.dialogs)

        val isWindowAdded = listOf(menuHost, dialogHost).any { it != null && it !in previousHosts }

        val previousFullscreenHost = fullscreenHost
        val fullscreenEntries = listOfNotNull(fullscreen)
        fullscreenHost = fullscreenHost.update(
            entries = fullscreenEntries,
            shown = !hiddenByKeyguard && !isFullscreenExiting,
            factory = ::createFullscreenHost,
        )
        if (previousFullscreenHost != null && fullscreenHost == null && previousFullscreenHost.isAttached) {
            exitingFullscreenHost.value = previousFullscreenHost
        }
        if (fullscreenHost == null && fullscreenEntries.isNotEmpty()) return onWindowAddFailed(fullscreenEntries)

        if (isWindowAdded && fullscreenHost === previousFullscreenHost && fullscreenHost?.bringToFront() == false) {
            Log.w(TAG, "Fullscreen window can't be brought to front")
            fullscreenHost = null
            onWindowAddFailed(fullscreenEntries)
        }
    }

    /**
     * A destroyed host keeps itself alive until the end of its exit animation, a new one can be created meanwhile.
     *
     * @return null if [entries] is empty, or if the window of the host can't be added.
     */
    private fun <T : OverlayWindowHost> T?.update(entries: List<OverlayEntry>, shown: Boolean, factory: () -> T): T? {
        if (entries.isEmpty()) {
            this?.destroy()
            if (this?.isAttached == true) exitingHosts.add(this)
            return null
        }

        return (this ?: factory().takeIf { it.create() } ?: return null).apply {
            setEntries(entries)
            setShown(shown)
        }
    }

    /**
     * As a View based overlay finishes itself when its window can't be added, the entries of the window are popped.
     * The entries over them are popped as well: they were displayed from them.
     *
     * @param entries the entries of the window, from the bottom-most to the top-most one.
     */
    private fun onWindowAddFailed(entries: List<OverlayEntry>) {
        Log.w(TAG, "Window can't be added, removing its entries: ${entries.map(OverlayEntry::id)}")
        val bottomEntry = entries.first()
        if (bottomEntry == backStack.fullscreen.value) backStack.removeFullscreen()
        else backStack.popUpTo(bottomEntry, inclusive = true)
    }

    private fun createMenuHost(): MenuWindowHost =
        MenuWindowHost(
            context = requireNotNull(context),
            backStack = backStack,
            content = content,
            displayConfigManager = displayConfigManager,
            positionDataSource = menuPositionDataSource,
            displayOrientation = displayOrientation,
        )

    private fun createDialogHost(): DialogWindowHost =
        DialogWindowHost(requireNotNull(context), backStack, content, displayOrientation, ::onBackFallback)

    private fun createFullscreenHost(): SplashWindowHost =
        SplashWindowHost(
            context = requireNotNull(context),
            backStack = backStack,
            content = content,
            displayOrientation = displayOrientation,
            windowsBelow = ::windowsBelowFullscreen,
            onWindowRemoved = { host -> exitingFullscreenHost.compareAndSet(host, null) },
        )

    /** The dialog and the menu windows are never shown together. */
    private fun windowsBelowFullscreen(): List<OverlayTouchTarget> =
        listOfNotNull(dialogHost, menuHost, menuHost?.screenOverlayWindow)

    private fun onBackFallback() {
        if (backStack.entries.value.size < 2) {
            Log.d(TAG, "Back not handled: the dialog is the root of the back stack")
            return
        }

        Log.d(TAG, "Back not handled by the dialog, popping it")
        backStack.pop()
    }

    override fun dump(writer: PrintWriter, prefix: CharSequence) {
        val contentPrefix = prefix.addDumpTabulationLvl()
        val hosts = listOf(
            "MenuWindowHost" to menuHost,
            "DialogWindowHost" to dialogHost,
            "SplashWindowHost" to fullscreenHost,
        )

        writer.apply {
            append(prefix).println("* OverlayWindowsController:")
            append(contentPrefix)
                .append("- isStarted=${mainScope != null}; ")
                .append("isSuspended=${_isSuspended.value}; ")
                .append("isHiddenByKeyguard=$lastIsHiddenByKeyguard; ")
                .append("exitingHosts=${exitingHosts.size}; ")
                .println()

            backStack.dump(this, contentPrefix)
            hosts.forEach { (name, host) ->
                if (host != null) host.dump(this, contentPrefix)
                else append(contentPrefix).append("* $name: none").println()
            }
        }
    }
}

private const val TAG = "OverlayWindowsController"
