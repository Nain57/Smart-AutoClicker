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
package com.buzbuz.smartautoclicker.core.ui.di

import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayEntries
import com.buzbuz.smartautoclicker.core.ui.internal.alert.AlertDialogEntries
import com.buzbuz.smartautoclicker.core.ui.internal.moveto.MoveToDialogEntries
import com.buzbuz.smartautoclicker.core.ui.internal.starter.ActivityStarterEntries

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
abstract class UiOverlaysModule {

    @Binds @IntoSet
    internal abstract fun bindsAlertDialogEntries(entries: AlertDialogEntries): OverlayEntries

    @Binds @IntoSet
    internal abstract fun bindsMoveToDialogEntries(entries: MoveToDialogEntries): OverlayEntries

    @Binds @IntoSet
    internal abstract fun bindsActivityStarterEntries(entries: ActivityStarterEntries): OverlayEntries
}
