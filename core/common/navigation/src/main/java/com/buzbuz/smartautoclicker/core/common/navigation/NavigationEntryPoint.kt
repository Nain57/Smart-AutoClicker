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
package com.buzbuz.smartautoclicker.core.common.navigation

import com.buzbuz.smartautoclicker.core.common.navigation.navigator.DebuggingNavigator
import com.buzbuz.smartautoclicker.core.common.navigation.navigator.DumbConfigNavigator
import com.buzbuz.smartautoclicker.core.common.navigation.navigator.QSTileNavigator
import com.buzbuz.smartautoclicker.core.common.navigation.navigator.RevenueNavigator
import com.buzbuz.smartautoclicker.core.common.navigation.navigator.ReviewNavigator
import com.buzbuz.smartautoclicker.core.common.navigation.navigator.ScenarioPickerNavigator
import com.buzbuz.smartautoclicker.core.common.navigation.navigator.SmartConfigNavigator
import com.buzbuz.smartautoclicker.core.common.navigation.navigator.TutorialNavigator
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface NavigationEntryPoint {

    fun debuggingNavigator(): DebuggingNavigator
    fun dumbConfigNavigator(): DumbConfigNavigator
    fun qsTileNavigator(): QSTileNavigator
    fun revenueNavigator(): RevenueNavigator
    fun reviewNavigator(): ReviewNavigator
    fun scenarioPickerNavigator(): ScenarioPickerNavigator
    fun smartConfigNavigator(): SmartConfigNavigator
    fun tutorialNavigator(): TutorialNavigator
}
