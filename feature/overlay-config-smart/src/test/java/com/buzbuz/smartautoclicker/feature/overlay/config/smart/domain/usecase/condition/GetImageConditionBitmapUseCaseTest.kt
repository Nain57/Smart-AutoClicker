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

import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.bitmaps.BitmapRepository
import com.buzbuz.smartautoclicker.core.domain.model.EXACT
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition

import io.mockk.coEvery
import io.mockk.mockk

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class GetImageConditionBitmapUseCaseTest {

    private val mockBitmapRepository: BitmapRepository = mockk()

    @Test
    fun `bitmap is loaded from the condition path and area`() = runTest {
        val bitmap = mockk<Bitmap>()
        coEvery { mockBitmapRepository.getImageConditionBitmap(PATH, WIDTH, HEIGHT) } returns bitmap

        assertSame(bitmap, createUseCase().invoke(imageCondition()))
    }

    @Test
    fun `missing bitmap is null`() = runTest {
        coEvery { mockBitmapRepository.getImageConditionBitmap(any(), any(), any()) } returns null

        assertNull(createUseCase().invoke(imageCondition()))
    }

    private fun TestScope.createUseCase() =
        GetImageConditionBitmapUseCase(UnconfinedTestDispatcher(testScheduler), mockBitmapRepository)

    private fun imageCondition() = ScreenCondition.Image(
        id = Identifier(id = 1L),
        eventId = Identifier(id = 2L),
        name = "Condition",
        threshold = 4,
        shouldBeDetected = true,
        priority = 0,
        path = PATH,
        area = Rect(0, 0, WIDTH, HEIGHT),
        detectionType = EXACT,
    )
}

private const val PATH = "/path/condition.png"
private const val WIDTH = 20
private const val HEIGHT = 10
