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

import androidx.lifecycle.ViewModelProvider

import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayEntries
import com.buzbuz.smartautoclicker.core.common.overlays.compose.OverlayWindowsController
import com.buzbuz.smartautoclicker.core.common.overlays.compose.SmartMainMenuPrototype
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.OverlayWindowsControllerImpl
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.backstack.OverlayBackStackImpl
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.prototype.PrototypeOverlayEntries
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.prototype.SmartMainMenuPrototypeImpl
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.viewmodel.OverlayViewModelFactory

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import dagger.multibindings.Multibinds

import javax.inject.Qualifier

@Module
@InstallIn(SingletonComponent::class)
abstract class OverlaysComposeModule {

    /** Allows the set to be empty, until the feature modules bind their entries. */
    @Multibinds
    internal abstract fun overlayEntries(): Set<OverlayEntries>

    @Binds
    internal abstract fun bindsOverlayBackStack(backStack: OverlayBackStackImpl): OverlayBackStack

    @Binds
    internal abstract fun bindsOverlayWindowsController(windowsController: OverlayWindowsControllerImpl): OverlayWindowsController

    @Binds
    internal abstract fun bindsSmartMainMenuPrototype(prototype: SmartMainMenuPrototypeImpl): SmartMainMenuPrototype

    @Binds @IntoSet
    internal abstract fun bindsPrototypeOverlayEntries(entries: PrototypeOverlayEntries): OverlayEntries

    @Binds @OverlayEntryViewModelFactory
    internal abstract fun bindsOverlayEntryViewModelFactory(factory: OverlayViewModelFactory): ViewModelProvider.Factory
}

/** The default ViewModel factory of the overlay entries. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
internal annotation class OverlayEntryViewModelFactory
