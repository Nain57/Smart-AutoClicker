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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window

import androidx.compose.runtime.Composable

import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayEntries
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayEntriesBuilder

import kotlin.reflect.KClass

/** Renders the UI of a destination, dispatching it to the entry registered for its class. */
internal typealias OverlayContentProvider = @Composable (OverlayDestination) -> Unit

internal fun Set<OverlayEntries>.toContentProvider(): OverlayContentProvider =
    OverlayEntriesBuilderImpl()
        .apply { forEach { entries -> with(entries) { register() } } }
        .build()

private class OverlayEntriesBuilderImpl : OverlayEntriesBuilder {

    private val renderers: MutableMap<KClass<*>, EntryRenderer<*>> = mutableMapOf()

    override fun <D : OverlayDestination> entry(destinationClass: KClass<D>, content: @Composable (D) -> Unit) {
        require(destinationClass !in renderers) { "$destinationClass is registered several times" }
        renderers[destinationClass] = EntryRenderer(destinationClass, content)
    }

    fun build(): OverlayContentProvider {
        val renderers = renderers.toMap()
        return { destination ->
            val renderer = checkNotNull(renderers[destination::class]) { "No OverlayEntries registers $destination" }
            renderer.Content(destination)
        }
    }
}

private class EntryRenderer<D : OverlayDestination>(
    private val destinationClass: KClass<D>,
    private val content: @Composable (D) -> Unit,
) {

    @Composable
    fun Content(destination: OverlayDestination) {
        content(destinationClass.java.cast(destination)!!)
    }
}
