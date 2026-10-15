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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.condition

import android.content.Context

import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.formatters.toEffectDescription
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.formatters.toNaturalDisplayString

import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Creates the [ScreenConditionUiItem] displaying a screen condition in the Compose UI. */
class GetScreenConditionUiItemUseCase @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {

    /** @param isInError true if the condition must be displayed in error. Defaults to its completeness. */
    operator fun invoke(condition: ScreenCondition, isInError: Boolean = !condition.isComplete()): ScreenConditionUiItem {
        val uiCondition = condition.toUiScreenCondition(context, shortThreshold = true, inError = isInError)

        return ScreenConditionUiItem(
            id = condition.id,
            name = condition.name,
            shouldBeDetectedIcon = uiCondition.shouldBeVisibleIconRes,
            detectionTypeIcon = if (condition is ScreenCondition.Image) uiCondition.detectionTypeIconRes else null,
            thresholdText = uiCondition.thresholdText,
            visualization = condition.toVisualization(),
            isInError = uiCondition.haveError,
        )
    }

    private fun ScreenCondition.toVisualization(): ScreenConditionVisualization =
        when (this) {
            is ScreenCondition.Color -> ScreenConditionVisualization.Color(color)
            is ScreenCondition.Image -> ScreenConditionVisualization.Image(this)
            is ScreenCondition.Text -> ScreenConditionVisualization.Text(text)
            is ScreenCondition.Number -> ScreenConditionVisualization.Text(
                comparisonOperation.toEffectDescription(context, operand = counterValue.toNaturalDisplayString())
            )
        }
}
