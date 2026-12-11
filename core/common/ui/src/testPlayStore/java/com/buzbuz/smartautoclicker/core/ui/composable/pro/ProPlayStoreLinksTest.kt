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
package com.buzbuz.smartautoclicker.core.ui.composable.pro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProPlayStoreLinksTest {

    @Test
    fun `default browser is used`() {
        assertEquals(
            FIREFOX,
            pickWebBrowserPackage(defaultPackage = FIREFOX, candidatePackages = listOf(CHROME, FIREFOX)),
        )
    }

    @Test
    fun `first browser without default one`() {
        assertEquals(
            CHROME,
            pickWebBrowserPackage(defaultPackage = RESOLVER, candidatePackages = listOf(PLAY_STORE, CHROME, FIREFOX)),
        )
        assertEquals(CHROME, pickWebBrowserPackage(defaultPackage = null, candidatePackages = listOf(CHROME)))
    }

    @Test
    fun `play store is never used`() {
        assertEquals(
            CHROME,
            pickWebBrowserPackage(defaultPackage = PLAY_STORE, candidatePackages = listOf(PLAY_STORE, CHROME)),
        )
        assertNull(pickWebBrowserPackage(defaultPackage = PLAY_STORE, candidatePackages = listOf(PLAY_STORE)))
    }

    @Test
    fun `no browser`() {
        assertNull(pickWebBrowserPackage(defaultPackage = RESOLVER, candidatePackages = emptyList()))
    }
}

private const val CHROME = "com.android.chrome"
private const val FIREFOX = "org.mozilla.firefox"
private const val PLAY_STORE = "com.android.vending"
private const val RESOLVER = "android"
