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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action

import android.content.Context
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.position.ConditionTarget
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class GetOffsetDescriptionUseCaseTest {

    private lateinit var context: Context
    private lateinit var useCase: GetOffsetDescriptionUseCase

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        useCase = GetOffsetDescriptionUseCase(context)
    }

    @Test
    fun `missing offset is described as none`() {
        assertEquals(context.getString(R.string.field_click_offset_desc_none), useCase(null))
    }

    @Test
    fun `offset on a condition is described as none`() {
        assertEquals(
            context.getString(R.string.field_click_offset_desc_none),
            useCase(Position.Condition(ConditionTarget.Specific(Identifier(id = 1L)))),
        )
    }

    @Test
    fun `coordinates are described with their literal and counter values`() {
        val offset = Position.Coordinates(x = CoordinatesValue.Literal(-5), y = CoordinatesValue.Counter("dy"))

        assertEquals(context.getString(R.string.field_click_offset_desc, "-5", "{dy}"), useCase(offset))
    }
}
