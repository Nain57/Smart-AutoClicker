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

import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyConnector
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyRepository
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.internal.MacroDroidConnector
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.internal.TaskerConnector
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.internal.ThirdPartyRepositoryImpl

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
internal abstract class IntentsModule {

    @Binds
    abstract fun bindThirdPartyRepository(impl: ThirdPartyRepositoryImpl): ThirdPartyRepository

    @Binds
    @IntoSet
    abstract fun bindTaskerConnector(connector: TaskerConnector): ThirdPartyConnector

    @Binds
    @IntoSet
    abstract fun bindMacroDroidConnector(connector: MacroDroidConnector): ThirdPartyConnector
}
