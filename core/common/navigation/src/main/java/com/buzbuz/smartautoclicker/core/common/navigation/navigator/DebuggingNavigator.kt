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
package com.buzbuz.smartautoclicker.core.common.navigation.navigator

import android.content.Context
import androidx.annotation.MainThread
import com.buzbuz.smartautoclicker.core.common.navigation.NavigationEntryPoint
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import dagger.hilt.EntryPoints

interface DebuggingNavigator {

    /** Push the dialog displaying the last debug report. */
    @MainThread
    fun pushDebugReportDialog(backStack: OverlayBackStack)

    /** Push the menu trying [triedElement] on the current screen, until it is closed. */
    @MainThread
    fun pushTryEventMenu(backStack: OverlayBackStack, scenario: Scenario, triedElement: Event)

    /**
     * Push the menu trying [condition] on the current screen, until it is closed.
     *
     * @param onNewThresholdSelected called with the threshold selected by the user once the menu is closed, after it
     *                               is popped.
     */
    @MainThread
    fun pushTryConditionMenu(
        backStack: OverlayBackStack,
        scenario: Scenario,
        condition: ScreenCondition,
        onNewThresholdSelected: (Int) -> Unit,
    )
}

fun Context.getDebuggingNavigator(): DebuggingNavigator =
    EntryPoints
        .get(applicationContext, NavigationEntryPoint::class.java)
        .debuggingNavigator()
