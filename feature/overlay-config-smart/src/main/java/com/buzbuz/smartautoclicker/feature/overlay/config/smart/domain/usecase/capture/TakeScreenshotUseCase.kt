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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.capture

import android.graphics.Bitmap

import com.buzbuz.smartautoclicker.core.base.di.Dispatcher
import com.buzbuz.smartautoclicker.core.base.di.HiltCoroutineDispatchers.IO
import com.buzbuz.smartautoclicker.core.base.di.HiltCoroutineDispatchers.Main
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.MonitoredViewsManager
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.display.recorder.DisplayRecorder

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

/**
 * Takes a screenshot for the screen condition capture menus, once their menu is hidden.
 * A successful capture is reported to the tutorials as a click on the capture button.
 */
class TakeScreenshotUseCase @Inject constructor(
    @param:Dispatcher(Main) private val mainDispatcher: CoroutineDispatcher,
    @param:Dispatcher(IO) private val ioDispatcher: CoroutineDispatcher,
    private val displayRecorder: DisplayRecorder,
    private val monitoredViewsManager: MonitoredViewsManager,
) {

    /** @return the screenshot, or null if no frame is available. */
    suspend operator fun invoke(): Bitmap? {
        val screenshot = withContext(ioDispatcher) {
            // Ensures the menu is effectively hidden, and a new frame without it is available
            delay(MENU_HIDE_DELAY)
            displayRecorder.takeScreenshot()
        }

        if (screenshot != null) withContext(mainDispatcher) {
            monitoredViewsManager.notifyClick(MonitoredViewType.SCREEN_CONDITION_CAPTURE_MENU_BUTTON_CAPTURE)
        }

        return screenshot
    }
}

private val MENU_HIDE_DELAY = 200.milliseconds
