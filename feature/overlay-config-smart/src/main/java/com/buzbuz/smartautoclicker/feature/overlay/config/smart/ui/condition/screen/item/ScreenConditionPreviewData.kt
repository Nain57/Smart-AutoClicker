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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.item

import android.graphics.Rect

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.EXACT
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionVisualization

/** A [ScreenConditionUiItem] for the Compose previews. */
internal fun previewScreenConditionItem(
    name: String,
    visualization: ScreenConditionVisualization,
    isInError: Boolean,
    detectionTypeIcon: Int? = null,
): ScreenConditionUiItem =
    ScreenConditionUiItem(
        id = Identifier(id = name.hashCode().toLong()),
        name = name,
        shouldBeDetectedIcon = R.drawable.ds_ic_confirm,
        detectionTypeIcon = detectionTypeIcon,
        thresholdText = "4%",
        visualization = visualization,
        isInError = isInError,
    )

/** An image condition for the Compose previews. Its bitmap can't be loaded. */
internal fun previewImageCondition(): ScreenCondition.Image =
    ScreenCondition.Image(
        id = Identifier(id = 1L),
        eventId = Identifier(id = 1L),
        name = "Reward button",
        threshold = 4,
        shouldBeDetected = true,
        priority = 0,
        path = "",
        area = Rect(0, 0, 10, 10),
        detectionType = EXACT,
    )
