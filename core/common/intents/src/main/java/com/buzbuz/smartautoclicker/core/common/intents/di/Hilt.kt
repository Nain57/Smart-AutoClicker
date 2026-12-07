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

import com.buzbuz.smartautoclicker.core.common.intents.AndroidIntentApiRepository
import com.buzbuz.smartautoclicker.core.common.intents.application.AndroidApplicationsRepository
import com.buzbuz.smartautoclicker.core.common.intents.internal.AndroidIntentApiRepositoryImpl
import com.buzbuz.smartautoclicker.core.common.intents.internal.application.AndroidApplicationsRepositoryImpl
import com.buzbuz.smartautoclicker.core.common.intents.internal.thirdparty.MacroDroidConnector
import com.buzbuz.smartautoclicker.core.common.intents.internal.thirdparty.TaskerConnector
import com.buzbuz.smartautoclicker.core.common.intents.internal.thirdparty.ThirdPartyRepositoryImpl
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyConnector
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyRepository

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
internal abstract class IntentsModule {

    @Binds
    abstract fun bindAndroidIntentApiRepository(impl: AndroidIntentApiRepositoryImpl): AndroidIntentApiRepository

    @Binds
    abstract fun bindAndroidApplicationsRepository(impl: AndroidApplicationsRepositoryImpl): AndroidApplicationsRepository

    @Binds
    abstract fun bindThirdPartyRepository(impl: ThirdPartyRepositoryImpl): ThirdPartyRepository

    @Binds
    @IntoSet
    abstract fun bindTaskerConnector(connector: TaskerConnector): ThirdPartyConnector

    @Binds
    @IntoSet
    abstract fun bindMacroDroidConnector(connector: MacroDroidConnector): ThirdPartyConnector
}
