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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation

import androidx.compose.runtime.Composable

import kotlin.reflect.KClass

/**
 * The UI of the overlay destinations declared by a module.
 *
 * Contributed to the overlay windows with a Hilt multibinding, once per module:
 * ```
 * @Binds @IntoSet
 * abstract fun bindsMyOverlayEntries(entries: MyOverlayEntries): OverlayEntries
 * ```
 * Destinations stay internal to their module: other modules navigate to them through its navigator, declared in
 * core:common:navigation.
 */
interface OverlayEntries {

    /** Register the UI of each destination of the module with [OverlayEntriesBuilder.entry]. */
    fun OverlayEntriesBuilder.register()
}

interface OverlayEntriesBuilder {

    /** Register the UI of the destinations of class [D]. A destination class must be registered only once. */
    fun <D : OverlayDestination> entry(destinationClass: KClass<D>, content: @Composable (destination: D) -> Unit)
}

/** Register the UI of the destinations of class [D]. A destination class must be registered only once. */
inline fun <reified D : OverlayDestination> OverlayEntriesBuilder.entry(
    noinline content: @Composable (destination: D) -> Unit,
) {
    entry(D::class, content)
}
