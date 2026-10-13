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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.di

import com.buzbuz.smartautoclicker.core.common.overlays.compose.prototype.PrototypeBriefMenuEntryProvider
import com.buzbuz.smartautoclicker.core.common.overlays.compose.prototype.PrototypeDialogEntryProvider
import com.buzbuz.smartautoclicker.core.common.overlays.compose.prototype.PrototypeFullscreenEntryProvider
import com.buzbuz.smartautoclicker.core.common.overlays.compose.prototype.SmartMainMenuEntryProvider
import com.buzbuz.smartautoclicker.core.common.overlays.compose.window.OverlayEntryProvider

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import dagger.multibindings.Multibinds

@Module
@InstallIn(SingletonComponent::class)
abstract class OverlaysComposeModule {

    /** Allows the set to be empty, until the feature modules bind their providers. */
    @Multibinds
    internal abstract fun overlayEntryProviders(): Set<OverlayEntryProvider<*>>

    @Binds @IntoSet
    internal abstract fun bindsSmartMainMenuEntryProvider(provider: SmartMainMenuEntryProvider): OverlayEntryProvider<*>

    @Binds @IntoSet
    internal abstract fun bindsPrototypeBriefMenuEntryProvider(
        provider: PrototypeBriefMenuEntryProvider,
    ): OverlayEntryProvider<*>

    @Binds @IntoSet
    internal abstract fun bindsPrototypeDialogEntryProvider(provider: PrototypeDialogEntryProvider): OverlayEntryProvider<*>

    @Binds @IntoSet
    internal abstract fun bindsPrototypeFullscreenEntryProvider(
        provider: PrototypeFullscreenEntryProvider,
    ): OverlayEntryProvider<*>
}
