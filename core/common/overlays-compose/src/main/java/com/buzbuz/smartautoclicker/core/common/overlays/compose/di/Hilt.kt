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
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.OverlayWindowsControllerImpl
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.alert.AlertDialogEntries
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.backstack.OverlayBackStackImpl
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.moveto.MoveToDialogEntries
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.starter.ActivityStarterEntries
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.viewmodel.OverlayViewModelFactory

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

import javax.inject.Qualifier

@Module
@InstallIn(SingletonComponent::class)
abstract class OverlaysComposeModule {

    @Binds @IntoSet
    internal abstract fun bindsAlertDialogEntries(entries: AlertDialogEntries): OverlayEntries

    @Binds @IntoSet
    internal abstract fun bindsMoveToDialogEntries(entries: MoveToDialogEntries): OverlayEntries

    @Binds @IntoSet
    internal abstract fun bindsActivityStarterEntries(entries: ActivityStarterEntries): OverlayEntries

    @Binds
    internal abstract fun bindsOverlayBackStack(backStack: OverlayBackStackImpl): OverlayBackStack

    @Binds
    internal abstract fun bindsOverlayWindowsController(windowsController: OverlayWindowsControllerImpl): OverlayWindowsController

    @Binds @OverlayEntryViewModelFactory
    internal abstract fun bindsOverlayEntryViewModelFactory(factory: OverlayViewModelFactory): ViewModelProvider.Factory
}

/** The default ViewModel factory of the overlay entries. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
internal annotation class OverlayEntryViewModelFactory
