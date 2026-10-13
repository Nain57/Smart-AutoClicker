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

import androidx.compose.runtime.Composable

import com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack.OverlayDestination

import kotlin.reflect.KClass

/**
 * Renders the UI of the destinations of class [destinationClass].
 *
 * Declared by the module owning the destination, and contributed to the overlay windows with a Hilt multibinding:
 * ```
 * @Binds @IntoSet
 * abstract fun bindsMyEntryProvider(provider: MyEntryProvider): OverlayEntryProvider<*>
 * ```
 * Destinations stay internal to their module: other modules navigate to them through its navigator, declared in
 * core:common:navigation.
 *
 * @param destinationClass the exact class of the destinations, there must be a single provider per class.
 */
abstract class OverlayEntryProvider<D : OverlayDestination>(
    internal val destinationClass: KClass<D>,
) {

    @Composable
    abstract fun Content(destination: D)

    @Composable
    internal fun ContentOf(destination: OverlayDestination) {
        Content(destinationClass.java.cast(destination)!!)
    }
}

/** Renders the UI of a destination, dispatching it to its [OverlayEntryProvider]. */
internal typealias OverlayContentProvider = @Composable (OverlayDestination) -> Unit

internal fun Set<OverlayEntryProvider<*>>.toContentProvider(): OverlayContentProvider {
    val providersByClass = associateBy { it.destinationClass }
    require(providersByClass.size == size) {
        "Several OverlayEntryProvider for the same destination: ${map { it.destinationClass }}"
    }

    return { destination ->
        val provider = checkNotNull(providersByClass[destination::class]) {
            "No OverlayEntryProvider bound for $destination"
        }
        provider.ContentOf(destination)
    }
}
