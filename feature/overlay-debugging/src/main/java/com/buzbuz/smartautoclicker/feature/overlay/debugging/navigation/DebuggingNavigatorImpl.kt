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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.navigation

import com.buzbuz.smartautoclicker.core.common.navigation.DebuggingNavigator
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.live.conditiontry.TryImageConditionDestination
import com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.live.eventtry.TryEventDestination
import com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.DebugReportDestination
import javax.inject.Inject


internal class DebuggingNavigatorImpl @Inject constructor() : DebuggingNavigator {

    override fun pushDebugReportDialog(backStack: OverlayBackStack) {
        backStack.push(DebugReportDestination)
    }

    override fun pushTryEventMenu(backStack: OverlayBackStack, scenario: Scenario, triedElement: ScreenEvent) {
        backStack.push(TryEventDestination(scenario, triedElement))
    }

    override fun pushTryConditionMenu(
        backStack: OverlayBackStack,
        scenario: Scenario,
        condition: ScreenCondition,
        onNewThresholdSelected: (Int) -> Unit,
    ) {
        backStack.push(TryImageConditionDestination(scenario, condition, onNewThresholdSelected))
    }
}
