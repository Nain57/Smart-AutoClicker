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

import javax.inject.Inject

class GetTutorialSlideshowUseCase @Inject constructor() {

    /**
     * @param pageRange the pages of the slideshow to keep, null to keep them all.
     * @return the slideshow with only the pages in [pageRange], or null if the range is out of the slideshow pages.
     */
    operator fun invoke(type: TutorialSlideshow.Type, pageRange: IntRange? = null): TutorialSlideshow? {
        val slideshow = type.toTutorialSlideshow()
        if (pageRange == null) return slideshow
        if (pageRange.isEmpty() || pageRange.first < 0 || pageRange.last > slideshow.slideshowItems.lastIndex) return null

        return slideshow.copy(slideshowItems = slideshow.slideshowItems.slice(pageRange))
    }
}
