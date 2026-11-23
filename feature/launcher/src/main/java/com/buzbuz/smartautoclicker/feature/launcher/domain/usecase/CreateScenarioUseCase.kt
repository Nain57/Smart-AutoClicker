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
package com.buzbuz.smartautoclicker.feature.launcher.domain.usecase

import android.content.Context
import com.buzbuz.smartautoclicker.core.base.di.Dispatcher
import com.buzbuz.smartautoclicker.core.base.di.HiltCoroutineDispatchers.IO
import com.buzbuz.smartautoclicker.core.base.identifier.DATABASE_ID_INSERTION
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.dumb.domain.IDumbRepository
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.core.processing.domain.DETECTION_QUALITY_MIN
import com.buzbuz.smartautoclicker.core.ui.R
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.creation.ScenarioType

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

import javax.inject.Inject
import kotlin.math.floor
import kotlin.math.max

/** Creates a new empty scenario of the given [ScenarioType], with the default values. */
class CreateScenarioUseCase @Inject constructor(
    @param:Dispatcher(IO) private val ioDispatcher: CoroutineDispatcher,
    private val smartRepository: SmartRepository,
    private val dumbRepository: IDumbRepository,
    private val displayConfigManager: DisplayConfigManager,
) {

    suspend operator fun invoke(context: Context, name: String, type: ScenarioType): Unit = withContext(ioDispatcher) {
        when (type) {
            ScenarioType.DUMB -> dumbRepository.addDumbScenario(
                DumbScenario(
                    id = Identifier(databaseId = DATABASE_ID_INSERTION, tempId = 0L),
                    name = name,
                    dumbActions = emptyList(),
                    repeatCount = 1,
                    isRepeatInfinite = false,
                    maxDurationMin = 1,
                    isDurationInfinite = true,
                    randomize = false,
                )
            )

            ScenarioType.SMART -> {
                val scenario = Scenario(
                    id = Identifier(databaseId = DATABASE_ID_INSERTION, tempId = 0L),
                    name = name,
                    detectionQuality = getDefaultDetectionQuality(),
                    randomize = false,
                )

                val scenarioDbId = smartRepository.addScenario(scenario)
                val scenarioId = Identifier(databaseId = scenarioDbId)

                smartRepository.updateScenario(
                    scenario = scenario.copy(id = scenarioId),
                    eventGroups = listOf(
                        EventGroup(
                            id = Identifier(databaseId = DATABASE_ID_INSERTION, tempId = 0L),
                            scenarioId = scenarioId,
                            name = context.getString(R.string.default_event_group_name),
                            enabledOnStart = true,
                            priority = 0,
                            events = emptyList(),
                        )
                    ),
                    counters = emptyList(),
                )
            }
        }
    }

    private fun getDefaultDetectionQuality(): Int {
        val displaySize = displayConfigManager.displayConfig.sizePx
        val biggestScreenSideSize: Int = max(displaySize.x, displaySize.y)

        return max(
            DETECTION_QUALITY_MIN.toInt(),
            floor(biggestScreenSideSize / DEFAULT_DETECTION_QUALITY_RATIO).toInt(),
        )
    }
}

private const val DEFAULT_DETECTION_QUALITY_RATIO = 2.05
