/*
 * Copyright (C) 2025 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.di

import com.buzbuz.smartautoclicker.core.common.navigation.navigator.DebuggingNavigator
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayEntries
import com.buzbuz.smartautoclicker.feature.overlay.debugging.navigation.DebuggingNavigatorImpl
import com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.SmartDebuggingOverlayEntries
import dagger.Binds
import dagger.Module

import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class DebuggingNavigationModule {

    @Binds
    @Singleton
    abstract fun bindDebuggingNavigator(impl: DebuggingNavigatorImpl): DebuggingNavigator

    @Binds @IntoSet
    abstract fun bindsSmartDebuggingOverlayEntries(entries: SmartDebuggingOverlayEntries): OverlayEntries
}