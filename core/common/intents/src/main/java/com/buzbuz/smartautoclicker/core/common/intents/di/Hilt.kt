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
package com.buzbuz.smartautoclicker.core.common.intents.di

import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationConnector
import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationRepository
import com.buzbuz.smartautoclicker.core.common.intents.automation.internal.AutomationRepositoryImpl
import com.buzbuz.smartautoclicker.core.common.intents.automation.internal.MacroDroidConnector
import com.buzbuz.smartautoclicker.core.common.intents.automation.internal.TaskerConnector

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
internal abstract class IntentsModule {

    @Binds
    abstract fun bindAutomationRepository(impl: AutomationRepositoryImpl): AutomationRepository

    @Binds
    @IntoSet
    abstract fun bindTaskerConnector(connector: TaskerConnector): AutomationConnector

    @Binds
    @IntoSet
    abstract fun bindMacroDroidConnector(connector: MacroDroidConnector): AutomationConnector
}
