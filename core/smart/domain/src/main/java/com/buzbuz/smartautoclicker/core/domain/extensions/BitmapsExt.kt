/*
 * Copyright (C) 2025 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.core.domain.extensions

import android.graphics.Bitmap
import com.buzbuz.smartautoclicker.core.bitmaps.BitmapRepository
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition


suspend fun BitmapRepository.getConditionBitmap(
    condition: ScreenCondition.Image,
    targetWidth: Int = condition.area.width(),
    targetHeight: Int = condition.area.height(),
): Bitmap? = getImageConditionBitmap(
    path = condition.path,
    width = targetWidth,
    height = targetHeight,
)
