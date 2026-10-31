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
package com.buzbuz.smartautoclicker.feature.dumb.config.di

import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayEntries
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayComponent
import com.buzbuz.smartautoclicker.feature.dumb.config.ui.DumbConfigOverlayEntries
import com.buzbuz.smartautoclicker.feature.dumb.config.ui.actions.click.DumbClickViewModel
import com.buzbuz.smartautoclicker.feature.dumb.config.ui.actions.copy.DumbActionCopyModel
import com.buzbuz.smartautoclicker.feature.dumb.config.ui.actions.gesture.DumbGestureViewModel
import com.buzbuz.smartautoclicker.feature.dumb.config.ui.actions.gesture.editor.DumbGestureEditorViewModel
import com.buzbuz.smartautoclicker.feature.dumb.config.ui.actions.pause.DumbPauseViewModel
import com.buzbuz.smartautoclicker.feature.dumb.config.ui.brief.DumbScenarioBriefViewModel
import com.buzbuz.smartautoclicker.feature.dumb.config.ui.scenario.DumbScenarioViewModel
import com.buzbuz.smartautoclicker.feature.dumb.config.ui.scenario.actionlist.DumbActionListViewModel
import com.buzbuz.smartautoclicker.feature.dumb.config.ui.scenario.config.DumbScenarioConfigContentViewModel

import dagger.Binds
import dagger.Module
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@EntryPoint
@InstallIn(OverlayComponent::class)
interface DumbConfigViewModelsEntryPoint {
    fun dumbActionCopyModel(): DumbActionCopyModel
    fun dumbActionListViewModel(): DumbActionListViewModel
    fun dumbClickViewModel(): DumbClickViewModel
    fun dumbGestureViewModel(): DumbGestureViewModel
    fun dumbGestureEditorViewModel(): DumbGestureEditorViewModel
    fun dumbPauseViewModel(): DumbPauseViewModel
    fun dumbScenarioBriefViewModel(): DumbScenarioBriefViewModel
    fun dumbScenarioViewModel(): DumbScenarioViewModel
    fun dumbScenarioConfigContentViewModel(): DumbScenarioConfigContentViewModel
}

@Module
@InstallIn(SingletonComponent::class)
internal abstract class DumbConfigOverlaysModule {

    @Binds @IntoSet
    abstract fun bindsDumbConfigOverlayEntries(entries: DumbConfigOverlayEntries): OverlayEntries
}
