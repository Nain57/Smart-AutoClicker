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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.viewmodel

import android.app.Application
import android.content.Context

import androidx.lifecycle.SavedStateViewModelFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.MutableCreationExtras

import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.di.OverlayViewModelComponent
import com.buzbuz.smartautoclicker.core.common.overlays.compose.di.OverlayViewModelComponentBuilder
import com.buzbuz.smartautoclicker.core.common.overlays.compose.di.OverlayViewModelsEntryPoint

import dagger.hilt.EntryPoints
import dagger.hilt.android.qualifiers.ApplicationContext

import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

/** The destination of the entry creating the ViewModel, set in its default CreationExtras. */
internal val OVERLAY_DESTINATION_KEY: CreationExtras.Key<OverlayDestination> =
    object : CreationExtras.Key<OverlayDestination> {}

/**
 * Creates the ViewModels registered in the [OverlayViewModelComponent], with a new component for each of them. The
 * other ones are created by a [SavedStateViewModelFactory], like the default factory of an Activity.
 */
@Singleton
internal class OverlayViewModelFactory @Inject constructor(
    @ApplicationContext context: Context,
    private val componentBuilder: Provider<OverlayViewModelComponentBuilder>,
) : ViewModelProvider.Factory {

    private val application: Application = context.applicationContext as Application
    private val fallbackFactory: ViewModelProvider.Factory = SavedStateViewModelFactory()

    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        val destination = checkNotNull(extras[OVERLAY_DESTINATION_KEY]) {
            "$modelClass must be created from an OverlayEntry"
        }
        val overlayExtras = MutableCreationExtras(extras).apply { set(APPLICATION_KEY, application) }

        val component = componentBuilder.get()
            .destination(destination)
            .creationExtras(overlayExtras)
            .build()
        val viewModelProvider = EntryPoints.get(component, OverlayViewModelsEntryPoint::class.java)
            .overlayViewModels()[modelClass]
            ?: return fallbackFactory.create(modelClass, overlayExtras)

        return modelClass.cast(viewModelProvider.get())!!
    }
}
