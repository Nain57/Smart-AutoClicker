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

import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.MenuDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayEntries
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayEntriesBuilder
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.entry

import org.junit.Test

class OverlayEntriesTests {

    private data object MainMenu : MenuDestination { override val menuPositionKey: String = "MainMenu" }
    private data object EventDialog : DialogDestination

    private class TestEntries(private val register: OverlayEntriesBuilder.() -> Unit) : OverlayEntries {
        override fun OverlayEntriesBuilder.register() = register(this)
    }

    @Test
    fun `entries of several modules are merged`() {
        setOf(
            TestEntries { entry<MainMenu> { } },
            TestEntries { entry<EventDialog> { } },
        ).toContentProvider()
    }

    @Test(expected = IllegalArgumentException::class)
    fun `destination registered twice in a module`() {
        setOf(
            TestEntries {
                entry<MainMenu> { }
                entry<MainMenu> { }
            },
        ).toContentProvider()
    }

    @Test(expected = IllegalArgumentException::class)
    fun `destination registered by two modules`() {
        setOf(
            TestEntries { entry<MainMenu> { } },
            TestEntries { entry<MainMenu> { } },
        ).toContentProvider()
    }
}
