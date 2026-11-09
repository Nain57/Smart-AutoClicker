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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition

import android.content.Context
import androidx.annotation.DrawableRes

import com.buzbuz.smartautoclicker.core.domain.model.EXACT
import com.buzbuz.smartautoclicker.core.domain.model.IN_AREA
import com.buzbuz.smartautoclicker.core.domain.model.WHOLE_SCREEN
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.toEffectDescription
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.toNaturalDisplayString
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionVisualization

import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Creates the [ScreenConditionUiItem] displaying a screen condition in the Compose UI. */
class GetScreenConditionUiItemUseCase @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {

    /** @param isInError true if the condition must be displayed in error. Defaults to its completeness. */
    operator fun invoke(condition: ScreenCondition, isInError: Boolean = !condition.isComplete()): ScreenConditionUiItem =
        ScreenConditionUiItem(
            id = condition.id,
            name = condition.name,
            shouldBeDetectedIcon = condition.getShouldBeDetectedIconRes(),
            detectionTypeIcon = (condition as? ScreenCondition.Image)?.getDetectionTypeIconRes(),
            thresholdText = context.getString(R.string.item_image_condition_desc_threshold, condition.threshold),
            visualization = condition.toVisualization(context),
            isInError = isInError,
        )
}

/** @return what this condition is looking for on the screen, as displayed in its thumbnail. */
fun ScreenCondition.toVisualization(context: Context): ScreenConditionVisualization =
    when (this) {
        is ScreenCondition.Color -> ScreenConditionVisualization.Color(color)
        is ScreenCondition.Image -> ScreenConditionVisualization.Image(this)
        is ScreenCondition.Text -> ScreenConditionVisualization.Text(text)
        is ScreenCondition.Number -> ScreenConditionVisualization.Text(
            comparisonOperation.toEffectDescription(context, operand = counterValue.toNaturalDisplayString())
        )
    }

@DrawableRes
private fun ScreenCondition.getShouldBeDetectedIconRes(): Int =
    if (shouldBeDetected) R.drawable.ds_ic_confirm else R.drawable.ds_ic_cancel

@DrawableRes
private fun ScreenCondition.Image.getDetectionTypeIconRes(): Int =
    when (detectionType) {
        EXACT -> R.drawable.ic_detect_exact
        WHOLE_SCREEN -> R.drawable.ic_detect_whole_screen
        IN_AREA -> R.drawable.ic_detect_in_area
        else -> throw IllegalStateException("Can't get detection type icon, unknown type $detectionType")
    }
