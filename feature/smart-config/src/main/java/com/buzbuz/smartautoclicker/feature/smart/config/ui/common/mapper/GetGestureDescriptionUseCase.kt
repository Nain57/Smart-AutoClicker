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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.common.mapper

import android.content.Context

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.bitmaps.BitmapRepository
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.action.Gesture
import com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers.GestureDescription
import com.buzbuz.smartautoclicker.feature.smart.config.domain.EditionRepository

import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * Get what a gesture of the edited event does on the screen, its positions resolved with the conditions of the event
 * and the counters of the scenario. The event edition must be started.
 */
class GetGestureDescriptionUseCase @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val editionRepository: EditionRepository,
    private val displayConfigManager: DisplayConfigManager,
    private val bitmapRepository: BitmapRepository,
) {

    /** @param singleEditableMotionId when non null, only the waypoint of this motion is editable. */
    suspend operator fun invoke(gesture: Gesture, singleEditableMotionId: Identifier? = null): GestureDescription {
        val editionState = editionRepository.editionState
        val conditions = editionState.getEditedEventScreenConditions().orEmpty()

        return gesture.toGestureDescription(
            conditionOperator = editionState.getEditedEvent()?.conditionOperator ?: AND,
            conditions = conditions,
            counters = editionState.getAllEditedCounters(),
            screenSize = displayConfigManager.displayConfig.sizePx,
            singleEditableMotionId = singleEditableMotionId,
            conditionDisplays = conditions.toWaypointConditions(context, bitmapRepository),
        )
    }
}
