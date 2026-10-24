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
package com.buzbuz.smartautoclicker.core.common.designsystem.preview

import android.content.res.Configuration
import androidx.compose.ui.tooling.preview.Preview

const val PREVIEW_DEVICE_PHONE_SMALL = "spec:width=360dp,height=640dp"
const val PREVIEW_DEVICE_PHONE_LARGE = "spec:width=412dp,height=915dp"
const val PREVIEW_DEVICE_PHONE_SMALL_LANDSCAPE = "spec:width=640dp,height=360dp,orientation=landscape"
const val PREVIEW_DEVICE_PHONE_LARGE_LANDSCAPE = "spec:width=915dp,height=412dp,orientation=landscape"
const val PREVIEW_DEVICE_TABLET = "spec:width=1280dp,height=800dp,dpi=240"

/**
 * Every reference screen size in light and dark, for full screen content (dialogs, pages, canvases).
 * Multipreview annotations stacked on a function are a union, not a product, so each combination is listed.
 */
@Preview(name = "A - Phone large - Light", device = PREVIEW_DEVICE_PHONE_LARGE)
@Preview(name = "B - Phone large - Dark", device = PREVIEW_DEVICE_PHONE_LARGE, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "C - Phone large landscape - Light", device = PREVIEW_DEVICE_PHONE_LARGE_LANDSCAPE)
@Preview(name = "D - Phone large landscape - Dark", device = PREVIEW_DEVICE_PHONE_LARGE_LANDSCAPE, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "E - Phone small", device = PREVIEW_DEVICE_PHONE_SMALL)
@Preview(name = "F - Phone small landscape", device = PREVIEW_DEVICE_PHONE_SMALL_LANDSCAPE)
@Preview(name = "G - Tablet", device = PREVIEW_DEVICE_TABLET)
annotation class ScreenPreviews

/** Light and dark previews, for components whose layout doesn't depend on the screen size. */
@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
annotation class ComponentPreviews
