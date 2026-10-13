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
package com.buzbuz.smartautoclicker.core.common.overlays.compose

import android.content.Context
import android.view.KeyEvent

import androidx.annotation.MainThread

import com.buzbuz.smartautoclicker.core.base.Dumpable
import com.buzbuz.smartautoclicker.core.base.addDumpTabulationLvl
import com.buzbuz.smartautoclicker.core.common.overlays.base.OverlayWindowManagerContext
import com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack.OverlayEntry
import com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack.OverlayWindowsState
import com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack.toWindowsState
import com.buzbuz.smartautoclicker.core.common.overlays.compose.keyevent.KeyPressDispatcher
import com.buzbuz.smartautoclicker.core.common.overlays.compose.window.dialog.DialogWindowHost
import com.buzbuz.smartautoclicker.core.common.overlays.compose.window.splash.SplashWindowHost
import com.buzbuz.smartautoclicker.core.common.overlays.compose.window.menu.MenuWindowHost
import com.buzbuz.smartautoclicker.core.common.overlays.compose.window.OverlayContentProvider
import com.buzbuz.smartautoclicker.core.common.overlays.compose.window.OverlayEntries
import com.buzbuz.smartautoclicker.core.common.overlays.compose.window.splash.OverlayTouchTarget
import com.buzbuz.smartautoclicker.core.common.overlays.compose.window.OverlayWindowHost
import com.buzbuz.smartautoclicker.core.common.overlays.compose.window.toContentProvider
import com.buzbuz.smartautoclicker.core.common.overlays.manager.KeyguardStateDataSource
import com.buzbuz.smartautoclicker.core.common.overlays.menu.implementation.common.OverlayMenuPositionDataSource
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

/**
 * Keeps the overlay windows in sync with the [OverlayBackStack].
 *
 * Windows are created when the back stack first contains an entry for them, hidden while an entry of the other
 * window is on top, and removed once the back stack contains no more entries for them. Showing, hiding and removing
 * are animated by the windows themselves.
 *
 * The fullscreen window exists while the back stack has a fullscreen entry, and is kept over the other windows.
 *
 * All windows are hidden while the keyguard is visible, unless the user allowed them on the lock screen.
 *
 * The UI of each destination is given by the [OverlayEntries] bound by the module declaring it.
 */
@Singleton
class OverlayWindowsController @Inject constructor(
    private val backStack: OverlayBackStack,
    private val displayConfigManager: DisplayConfigManager,
    private val menuPositionDataSource: OverlayMenuPositionDataSource,
    private val keyguardStateDataSource: KeyguardStateDataSource,
    private val settingsRepository: SettingsRepository,
    entries: Set<@JvmSuppressWildcards OverlayEntries>,
) : Dumpable {

    /** Hides all windows without touching the back stack. For a running scenario... */
    private val _isSuspended: MutableStateFlow<Boolean> = MutableStateFlow(false)
    /** True while the windows are hidden by [setSuspended]. Hiding because of the keyguard is not reflected here. */
    val isSuspended: StateFlow<Boolean> = _isSuspended

    @OptIn(ExperimentalCoroutinesApi::class)
    private val isHiddenByKeyguard: Flow<Boolean> = settingsRepository.showOnLockScreenFlow
        .distinctUntilChanged()
        .flatMapLatest { showOnLockScreen ->
            if (showOnLockScreen) flowOf(false) else keyguardStateDataSource.isKeyguardVisibleFlow
        }
        .distinctUntilChanged()
        .onEach { lastIsHiddenByKeyguard = it }
    /** The last value of [isHiddenByKeyguard], for the dump. */
    private var lastIsHiddenByKeyguard: Boolean = false

    private val content: OverlayContentProvider = entries.toContentProvider()

    private var mainScope: CoroutineScope? = null
    private var context: Context? = null

    private var menuHost: MenuWindowHost? = null
    private var dialogHost: DialogWindowHost? = null
    private var fullscreenHost: SplashWindowHost? = null

    private val keyPressDispatcher: KeyPressDispatcher = KeyPressDispatcher(::dispatchKeyPress)

    /** @param context the accessibility service: its WindowManager is required to add the overlay windows. */
    @MainThread
    fun start(context: Context) {
        if (mainScope != null) return

        // A service has no display, but the views can request the one of their context (the text selection toolbar)
        this.context = OverlayWindowManagerContext(context)
        mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).also { mainScope ->
            combine(backStack.entries, backStack.fullscreen, _isSuspended, isHiddenByKeyguard) {
                    entries, fullscreen, suspended, hiddenByKeyguard ->
                Triple(entries, fullscreen, suspended || hiddenByKeyguard)
            }
                .onEach { (entries, fullscreen, hidden) ->
                    applyWindowsState(entries.toWindowsState(), fullscreen, hidden)
                }
                .launchIn(mainScope)
        }
    }

    @MainThread
    fun stop() {
        mainScope?.cancel()
        mainScope = null

        menuHost?.destroy(animate = false)
        menuHost = null
        dialogHost?.destroy(animate = false)
        dialogHost = null
        fullscreenHost?.destroy(animate = false)
        fullscreenHost = null
        keyPressDispatcher.clear()
        _isSuspended.value = false
        lastIsHiddenByKeyguard = false

        context = null
    }

    @MainThread
    fun setSuspended(suspended: Boolean) {
        _isSuspended.value = suspended
    }

    /**
     * Key events filtered by the accessibility service, the overlay windows never receive them.
     *
     * Given first to the OverlayKeyEventHandlers of the fullscreen entry, then of the top entry, if they are RESUMED.
     * Then, back is consumed while a dialog is shown: with the menu, it goes to the visible application below.
     *
     * @return true if the event was consumed.
     */
    @MainThread
    fun onKeyEvent(event: KeyEvent): Boolean =
        keyPressDispatcher.dispatch(event)

    private fun dispatchKeyPress(down: KeyEvent): ((KeyEvent) -> Unit)? {
        listOfNotNull(backStack.fullscreen.value, backStack.top)
            .filter(OverlayEntry::isResumed)
            .firstNotNullOfOrNull { it.keyEventHandlers.dispatchKeyPress(down) }
            ?.let { return it }

        if (down.keyCode == KeyEvent.KEYCODE_BACK && dialogHost?.isShown == true) return ::onDialogBackKeyEvent
        return null
    }

    private fun onDialogBackKeyEvent(event: KeyEvent) {
        if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) dialogHost?.onBackPressed()
    }

    /**
     * Once a window can't be added, the back stack is changed by [onWindowAddFailed]: the rest of [state] is outdated,
     * and is not applied. The new back stack is applied next.
     */
    private fun applyWindowsState(state: OverlayWindowsState, fullscreen: OverlayEntry?, suspended: Boolean) {
        val previousHosts = listOf(menuHost, dialogHost)

        val menuEntries = listOfNotNull(state.menu)
        menuHost = menuHost.update(
            entries = menuEntries,
            shown = state.isMenuShown && !suspended,
            factory = ::createMenuHost,
        )
        if (menuHost == null && menuEntries.isNotEmpty()) return onWindowAddFailed(menuEntries)

        dialogHost = dialogHost.update(
            entries = state.dialogs,
            shown = state.isDialogShown && !suspended,
            factory = ::createDialogHost,
        )
        if (dialogHost == null && state.dialogs.isNotEmpty()) return onWindowAddFailed(state.dialogs)

        val isWindowAdded = listOf(menuHost, dialogHost).any { it != null && it !in previousHosts }

        val previousFullscreenHost = fullscreenHost
        val fullscreenEntries = listOfNotNull(fullscreen)
        fullscreenHost = fullscreenHost.update(
            entries = fullscreenEntries,
            shown = !suspended,
            factory = ::createFullscreenHost,
        )
        if (fullscreenHost == null && fullscreenEntries.isNotEmpty()) return onWindowAddFailed(fullscreenEntries)

        if (isWindowAdded && fullscreenHost === previousFullscreenHost && fullscreenHost?.bringToFront() == false) {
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
        )

    private fun createDialogHost(): DialogWindowHost =
        DialogWindowHost(requireNotNull(context), backStack, content, ::onBackFallback)

    private fun createFullscreenHost(): SplashWindowHost =
        SplashWindowHost(requireNotNull(context), backStack, content, ::windowsBelowFullscreen)

    /** The dialog and the menu windows are never shown together. */
    private fun windowsBelowFullscreen(): List<OverlayTouchTarget> =
        listOfNotNull(dialogHost, menuHost, menuHost?.screenOverlayWindow)

    private fun onBackFallback() {
        if (backStack.entries.value.size < 2) return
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
                .println()

            backStack.dump(this, contentPrefix)
            hosts.forEach { (name, host) ->
                if (host != null) host.dump(this, contentPrefix)
                else append(contentPrefix).append("* $name: none").println()
            }
        }
    }
}
