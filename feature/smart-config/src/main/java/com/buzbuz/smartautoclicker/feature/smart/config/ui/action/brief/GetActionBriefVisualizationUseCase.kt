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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.action.brief

import android.content.Context
import androidx.core.graphics.toPointF

import com.buzbuz.smartautoclicker.core.bitmaps.BitmapRepository
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.Click
import com.buzbuz.smartautoclicker.core.domain.model.action.Gesture
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.feature.smart.config.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.mapper.toGestureDescription
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.mapper.toWaypointConditions
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.action.getIconRes
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.condition.GetScreenConditionUiItemUseCase

import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Get what an action of the edited event does on the screen. The event edition must be started. */
class GetActionBriefVisualizationUseCase @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val editionRepository: EditionRepository,
    private val displayConfigManager: DisplayConfigManager,
    private val bitmapRepository: BitmapRepository,
    private val getScreenConditionUiItem: GetScreenConditionUiItemUseCase,
) {

    suspend operator fun invoke(action: Action): ActionBriefVisualization =
        when (action) {
            is Click -> action.toClickVisualization()
            is Gesture -> action.toGestureVisualization()
            is Pause -> ActionBriefVisualization.Pause(durationMs = action.pauseDuration ?: 1)
            else -> ActionBriefVisualization.Icon(action.getIconRes())
        }

    private fun Click.toClickVisualization(): ActionBriefVisualization.Click {
        val clickedConditionId = getClickOnConditionId()
        val clickedCondition = clickedConditionId?.let { conditionId ->
            editionRepository.editionState.getEditedEventScreenConditions()?.find { it.id == conditionId }
        }

        return ActionBriefVisualization.Click(
            position = getLiteralPosition()?.toPointF(),
            pressDurationMs = pressDuration ?: 1,
            condition = clickedCondition?.let { condition -> getScreenConditionUiItem(condition).visualization },
        )
    }

    private suspend fun Gesture.toGestureVisualization(): ActionBriefVisualization.Gesture {
        val editionState = editionRepository.editionState
        val conditions = editionState.getEditedEventScreenConditions().orEmpty()

        return ActionBriefVisualization.Gesture(
            toGestureDescription(
                conditionOperator = editionState.getEditedEvent()?.conditionOperator ?: AND,
                conditions = conditions,
                counters = editionState.getAllEditedCounters(),
                screenSize = displayConfigManager.displayConfig.sizePx,
                conditionDisplays = conditions.toWaypointConditions(context, bitmapRepository),
            )
        )
    }
}
