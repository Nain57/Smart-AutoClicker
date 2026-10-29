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
package com.buzbuz.smartautoclicker.feature.tutorial.domain

import com.buzbuz.smartautoclicker.feature.tutorial.data.mapping.toTutorialSlideshow
import com.buzbuz.smartautoclicker.feature.tutorial.domain.model.TutorialSlideshow

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GetTutorialSlideshowUseCaseTest {

    private val useCase = GetTutorialSlideshowUseCase()

    private val type = TutorialSlideshow.Type.IMAGE_CONDITION_DETECTION_AREA
    private val fullSlideshow = type.toTutorialSlideshow()

    @Test
    fun `all pages without range`() {
        assertEquals(fullSlideshow, useCase(type))
    }

    @Test
    fun `only the pages in range`() {
        val result = useCase(type, 1..2)

        assertEquals(fullSlideshow.copy(slideshowItems = fullSlideshow.slideshowItems.subList(1, 3)), result)
    }

    @Test
    fun `single page range`() {
        val result = useCase(type, 1..1)

        assertEquals(listOf(fullSlideshow.slideshowItems[1]), result?.slideshowItems)
    }

    @Test
    fun `slideshow info kept with a range`() {
        val result = useCase(type, 0..0)

        assertEquals(fullSlideshow.type, result?.type)
        assertEquals(fullSlideshow.nameRes, result?.nameRes)
        assertEquals(fullSlideshow.shortDescriptionRes, result?.shortDescriptionRes)
    }

    @Test
    fun `null for a range starting before the first page`() {
        assertNull(useCase(type, -1..0))
    }

    @Test
    fun `null for a range ending after the last page`() {
        assertNull(useCase(type, 0..fullSlideshow.slideshowItems.size))
    }

    @Test
    fun `null for an empty range`() {
        assertNull(useCase(type, 1..0))
    }
}
