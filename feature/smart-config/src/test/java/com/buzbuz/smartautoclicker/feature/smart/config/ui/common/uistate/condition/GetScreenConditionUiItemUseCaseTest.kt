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
import android.graphics.Rect
import android.os.Build

import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRAlphabet
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.EXACT
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.feature.smart.config.R
import com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.condition.GetScreenConditionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.smart.config.domain.model.condition.ScreenConditionUiItem
import com.buzbuz.smartautoclicker.feature.smart.config.domain.model.condition.ScreenConditionVisualization
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.formatters.toEffectDescription
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.formatters.toNaturalDisplayString

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class GetScreenConditionUiItemUseCaseTest {

    private lateinit var context: Context
    private lateinit var useCase: GetScreenConditionUiItemUseCase

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        useCase = GetScreenConditionUiItemUseCase(context)
    }

    @Test
    fun `color condition is displayed with its color`() {
        assertEquals(
            ScreenConditionUiItem(
                id = CONDITION_ID,
                name = CONDITION_NAME,
                shouldBeDetectedIcon = R.drawable.ic_confirm,
                detectionTypeIcon = null,
                thresholdText = context.getString(R.string.item_image_condition_desc_threshold, THRESHOLD),
                visualization = ScreenConditionVisualization.Color(COLOR),
                isInError = false,
            ),
            useCase(colorCondition()),
        )
    }

    @Test
    fun `image condition is displayed with its detection type`() {
        val condition = imageCondition()
        val item = useCase(condition)

        assertEquals(R.drawable.ic_detect_exact, item.detectionTypeIcon)
        assertEquals(ScreenConditionVisualization.Image(condition), item.visualization)
    }

    @Test
    fun `text condition is displayed with its text`() {
        val item = useCase(textCondition())

        assertNull(item.detectionTypeIcon)
        assertEquals(ScreenConditionVisualization.Text(TEXT), item.visualization)
    }

    @Test
    fun `number condition is displayed with its comparison`() {
        val condition = numberCondition()

        assertEquals(
            ScreenConditionVisualization.Text(
                condition.comparisonOperation.toEffectDescription(
                    context = context,
                    operand = condition.counterValue.toNaturalDisplayString(),
                )
            ),
            useCase(condition).visualization,
        )
    }

    @Test
    fun `condition that should not be detected is displayed with the cancel icon`() {
        assertEquals(R.drawable.ic_cancel, useCase(colorCondition().copy(shouldBeDetected = false)).shouldBeDetectedIcon)
    }

    @Test
    fun `incomplete condition is in error by default`() {
        assertTrue(useCase(textCondition().copy(text = "")).isInError)
    }

    @Test
    fun `error can be provided by the caller`() {
        assertTrue(useCase(colorCondition(), isInError = true).isInError)
        assertFalse(useCase(textCondition().copy(text = ""), isInError = false).isInError)
    }

    private fun colorCondition() = ScreenCondition.Color(
        id = CONDITION_ID,
        eventId = EVENT_ID,
        name = CONDITION_NAME,
        threshold = THRESHOLD,
        shouldBeDetected = true,
        priority = 0,
        color = COLOR,
        detectionArea = Rect(0, 0, 10, 10),
    )

    private fun imageCondition() = ScreenCondition.Image(
        id = CONDITION_ID,
        eventId = EVENT_ID,
        name = CONDITION_NAME,
        threshold = THRESHOLD,
        shouldBeDetected = true,
        priority = 0,
        path = "/path/condition.png",
        area = Rect(0, 0, 10, 10),
        detectionType = EXACT,
    )

    private fun textCondition() = ScreenCondition.Text(
        id = CONDITION_ID,
        eventId = EVENT_ID,
        name = CONDITION_NAME,
        threshold = THRESHOLD,
        shouldBeDetected = true,
        priority = 0,
        text = TEXT,
        detectionArea = Rect(0, 0, 100, 50),
        alphabet = OCRAlphabet.LATIN,
    )

    private fun numberCondition() = ScreenCondition.Number(
        id = CONDITION_ID,
        eventId = EVENT_ID,
        name = CONDITION_NAME,
        threshold = THRESHOLD,
        priority = 0,
        detectionArea = Rect(0, 0, 100, 50),
        comparisonOperation = ComparisonOperation.GREATER_OR_EQUALS,
        counterValue = CounterOperationValue.Number(42.0),
    )
}

private val EVENT_ID = Identifier(id = 1L)
private val CONDITION_ID = Identifier(id = 2L)
private const val CONDITION_NAME = "Condition"
private const val THRESHOLD = 4
private const val COLOR = 0xFFFF0000.toInt()
private const val TEXT = "Victory"
