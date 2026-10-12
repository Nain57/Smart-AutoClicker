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
import androidx.lifecycle.Lifecycle

import com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack.OverlayEntry
import com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack.OverlayWindowsState
import com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack.toWindowsState
import com.buzbuz.smartautoclicker.core.common.overlays.compose.keyevent.KeyPressDispatcher
import com.buzbuz.smartautoclicker.core.common.overlays.compose.window.DialogWindowHost
import com.buzbuz.smartautoclicker.core.common.overlays.compose.window.MenuWindowHost
import com.buzbuz.smartautoclicker.core.common.overlays.compose.window.OverlayContentProvider
import com.buzbuz.smartautoclicker.core.common.overlays.compose.window.OverlayWindowHost

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps the overlay windows in sync with the [OverlayBackStack].
 *
 * Windows are created when the back stack first contains an entry for them, hidden while an entry of the other
 * window is on top, and removed once the back stack contains no more entries for them. Showing, hiding and removing
 * are animated by the windows themselves.
 */
@Singleton
class OverlayWindowsController @Inject constructor(
    private val backStack: OverlayBackStack,
) {

    /** Hides all windows without touching the back stack. For the keyguard, a running scenario... */
    private val isSuspended: MutableStateFlow<Boolean> = MutableStateFlow(false)

    private var scope: CoroutineScope? = null
    private var context: Context? = null
    private var content: OverlayContentProvider? = null

    private var menuHost: MenuWindowHost? = null
    private var dialogHost: DialogWindowHost? = null

    private val keyPressDispatcher: KeyPressDispatcher = KeyPressDispatcher(::dispatchKeyPress)

    /** @param context must serve the WindowManager of the accessibility service. */
    @MainThread
    fun start(context: Context, content: OverlayContentProvider) {
        if (scope != null) return

        this.context = context
        this.content = content
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).also { mainScope ->
            combine(backStack.entries, isSuspended) { entries, suspended -> entries.toWindowsState() to suspended }
                .onEach { (state, suspended) -> applyWindowsState(state, suspended) }
                .launchIn(mainScope)
        }
    }

    @MainThread
    fun stop() {
        scope?.cancel()
        scope = null

        menuHost?.destroy(animate = false)
        menuHost = null
        dialogHost?.destroy(animate = false)
        dialogHost = null
        keyPressDispatcher.clear()

        context = null
        content = null
    }

    @MainThread
    fun setSuspended(suspended: Boolean) {
        isSuspended.value = suspended
    }

    /**
     * Key events filtered by the accessibility service, the overlay windows never receive them.
     *
     * Given first to the OverlayKeyEventHandlers of the top entry, if it is displayed. Then, back is consumed while a
     * dialog is shown: with the menu, it goes to the visible application below.
     *
     * @return true if the event was consumed.
     */
    @MainThread
    fun onKeyEvent(event: KeyEvent): Boolean =
        keyPressDispatcher.dispatch(event)

    private fun dispatchKeyPress(down: KeyEvent): ((KeyEvent) -> Unit)? {
        backStack.entries.value.lastOrNull()
            ?.takeIf { it.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) }
            ?.keyEventHandlers?.dispatchKeyPress(down)
            ?.let { return it }

        if (down.keyCode == KeyEvent.KEYCODE_BACK && dialogHost?.isShown == true) return ::onDialogBackKeyEvent
        return null
    }

    private fun onDialogBackKeyEvent(event: KeyEvent) {
        if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) dialogHost?.onBackPressed()
    }

    private fun applyWindowsState(state: OverlayWindowsState, suspended: Boolean) {
        menuHost = menuHost.update(
            entries = listOfNotNull(state.menu),
            shown = state.isMenuShown && !suspended,
            factory = ::createMenuHost,
        )
        dialogHost = dialogHost.update(
            entries = state.dialogs,
            shown = state.isDialogShown && !suspended,
            factory = ::createDialogHost,
        )
    }

    /** A destroyed host keeps itself alive until the end of its exit animation, a new one can be created meanwhile. */
    private fun <T : OverlayWindowHost> T?.update(entries: List<OverlayEntry>, shown: Boolean, factory: () -> T): T? {
        if (entries.isEmpty()) {
            this?.destroy()
            return null
        }

        return (this ?: factory().apply { create() }).apply {
            setEntries(entries)
            setShown(shown)
        }
    }

    private fun createMenuHost(): MenuWindowHost =
        MenuWindowHost(requireNotNull(context), backStack, requireNotNull(content))

    private fun createDialogHost(): DialogWindowHost =
        DialogWindowHost(requireNotNull(context), backStack, requireNotNull(content), ::onBackFallback)

    private fun onBackFallback() {
        if (backStack.entries.value.size < 2) return
        backStack.pop()
    }
}
