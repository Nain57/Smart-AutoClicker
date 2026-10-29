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
package com.buzbuz.smartautoclicker.core.common.tutorial.impl.engine.step

import com.buzbuz.smartautoclicker.core.base.di.Dispatcher
import com.buzbuz.smartautoclicker.core.base.di.HiltCoroutineDispatchers.IO
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.TutorialSubjectController
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.tutorial.step.TutorialStepStartCondition
import com.buzbuz.smartautoclicker.core.common.tutorial.impl.engine.subject.QuickClickGameEngine
import com.buzbuz.smartautoclicker.core.common.tutorial.impl.monitoring.MonitoredViewsManagerImpl
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.monitoredOverlayType

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

internal class TutorialStepStartConditionMonitor @Inject constructor(
    @param:Dispatcher(IO) private val ioDispatcher: CoroutineDispatcher,
    private val monitoredViewsManager: MonitoredViewsManagerImpl,
    private val overlayBackStack: OverlayBackStack,
) {

    private val coroutineScopeIo: CoroutineScope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private var stepConditionMonitoringJob: Job? = null


    fun monitorCondition(
        condition: TutorialStepStartCondition,
        subjectController: TutorialSubjectController,
        onConditionReached: () -> Unit,
    ) = when (condition) {

            is TutorialStepStartCondition.MonitoredViewClicked -> {
                monitoredViewsManager.monitorNextClick(
                    type = condition.type,
                    listener = onConditionReached,
                )
            }

            is TutorialStepStartCondition.MonitoredOverlayDisplayed -> {
                stepConditionMonitoringJob = coroutineScopeIo.launch {
                    val topDestination = overlayBackStack.topDestination

                    // If we already are on the overlay wanted, we want to user to go away and then go back
                    var awaitingCurrentLeave = topDestination.value.monitoredOverlayType == condition.type

                    topDestination.collect { newTop ->
                        if (awaitingCurrentLeave && condition.type == newTop.monitoredOverlayType) return@collect

                        awaitingCurrentLeave = false
                        if (condition.type != newTop.monitoredOverlayType) return@collect

                        onConditionReached()
                        stepConditionMonitoringJob?.cancel()
                        stepConditionMonitoringJob = null
                    }
                }
            }

            is TutorialStepStartCondition.MonitoredTextInput -> {
                monitoredViewsManager.monitorText(condition.type, condition.expectedText) {
                    onConditionReached()
                }
            }

            TutorialStepStartCondition.GameLost ->
                (subjectController as? QuickClickGameEngine)?.monitorNextCompletion { isWon ->
                    if (isWon) return@monitorNextCompletion false
                    onConditionReached()
                    true
                }

            TutorialStepStartCondition.GameWon ->
                (subjectController as? QuickClickGameEngine)?.monitorNextCompletion { isWon ->
                    if (!isWon) return@monitorNextCompletion false
                    onConditionReached()
                    true
                }

            TutorialStepStartCondition.Immediate ->
                onConditionReached()

            is TutorialStepStartCondition.MonitoredNumberInput ->
                monitoredViewsManager.monitorNumber(condition.type, condition.expectedNumber) {
                    onConditionReached()
                }
    }

    fun stopMonitoring(condition: TutorialStepStartCondition, subjectController: TutorialSubjectController) {
        when (condition) {
            is TutorialStepStartCondition.MonitoredViewClicked -> {
                monitoredViewsManager.stopNextClickMonitoring(condition.type)
            }

            is TutorialStepStartCondition.MonitoredOverlayDisplayed -> {
                stepConditionMonitoringJob?.cancel()
                stepConditionMonitoringJob = null
            }

            is TutorialStepStartCondition.MonitoredTextInput -> {
                monitoredViewsManager.stopMonitoring(condition.type)
            }

            is TutorialStepStartCondition.MonitoredNumberInput -> {
                monitoredViewsManager.stopMonitoring(condition.type)
            }

            TutorialStepStartCondition.GameLost,
            TutorialStepStartCondition.GameWon -> {
                (subjectController as? QuickClickGameEngine)?.monitorNextCompletion(null)
            }

            TutorialStepStartCondition.Immediate -> Unit
        }
    }

    fun clearMonitoring() {
        stepConditionMonitoringJob?.cancel()
        stepConditionMonitoringJob = null
    }
}