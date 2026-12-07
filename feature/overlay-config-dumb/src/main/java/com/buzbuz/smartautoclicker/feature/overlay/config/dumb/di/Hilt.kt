/*
 * Copyright (C) 2024 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.di

import com.buzbuz.smartautoclicker.core.common.navigation.navigator.DumbConfigNavigator
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayEntries
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.navigation.DumbConfigNavigatorImpl
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.DumbConfigOverlayEntries

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class DumbConfigOverlaysModule {

    @Binds
    @Singleton
    abstract fun bindDumbConfigNavigator(impl: DumbConfigNavigatorImpl): DumbConfigNavigator

    @Binds @IntoSet
    abstract fun bindsDumbConfigOverlayEntries(entries: DumbConfigOverlayEntries): OverlayEntries
}
