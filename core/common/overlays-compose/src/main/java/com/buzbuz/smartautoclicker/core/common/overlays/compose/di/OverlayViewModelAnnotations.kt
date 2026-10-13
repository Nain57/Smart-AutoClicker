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

import androidx.lifecycle.ViewModel
import dagger.MapKey
import javax.inject.Scope
import kotlin.reflect.KClass

/**
 * Registers a ViewModel in the [OverlayViewModelComponent], the overlay equivalent of @HiltViewModel:
 * ```
 * @OverlayViewModel
 * class MyViewModel @Inject constructor(...) : ViewModel()
 * ```
 * The KSP processor of core:common:overlays-compose:overlays-ksp-processor, added by the buzbuz.hilt convention plugin,
 * generates the Hilt module binding it with an [OverlayViewModelKey].
*/
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.BINARY)
annotation class OverlayViewModel

/** A single instance of the binding is shared by the dependencies of a ViewModel. */
@Scope
@Retention(AnnotationRetention.BINARY)
annotation class OverlayViewModelScoped

/** Map key registering a ViewModel in the [OverlayViewModelComponent], see [OverlayViewModel]. */
@MapKey
@Retention(AnnotationRetention.RUNTIME)
annotation class OverlayViewModelKey(val value: KClass<out ViewModel>)