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
package com.buzbuz.smartautoclicker.feature.tutorial.navigation

import android.content.Context
import android.content.Intent
import android.util.Log

import com.buzbuz.smartautoclicker.core.common.navigation.TutorialNavigator
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.overlays.manager.OverlayManager.Companion.showAsOverlay
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.TutorialRepository
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.Tip
import com.buzbuz.smartautoclicker.feature.tutorial.domain.GetTutorialSlideshowUseCase
import com.buzbuz.smartautoclicker.feature.tutorial.domain.model.TutorialSlideshow
import com.buzbuz.smartautoclicker.feature.tutorial.ui.TutorialActivity
import com.buzbuz.smartautoclicker.feature.tutorial.ui.dialogs.StopWithVolumeDownTipDestination
import com.buzbuz.smartautoclicker.feature.tutorial.ui.dialogs.createStopWithVolumeDownTutorialDialog
import com.buzbuz.smartautoclicker.feature.tutorial.ui.slideshow.TutorialSlideshowDestination

import javax.inject.Inject

internal class TutorialNavigatorImpl @Inject constructor(
    private val tutorialRepository: TutorialRepository,
    private val getTutorialSlideshow: GetTutorialSlideshowUseCase,
) : TutorialNavigator {

    override fun startTutorialActivity(context: Context) {
        context.startActivity(Intent(context, TutorialActivity::class.java))
    }

    override fun showStopWithVolumeDownTipDialog(context: Context, onDismissed: (() -> Unit)?) {
        context.createStopWithVolumeDownTutorialDialog(
            tutorialRepository = tutorialRepository,
            onDismissed = onDismissed,
        ).showAsOverlay()
    }

    override fun pushTip(backStack: OverlayBackStack, tip: Tip, onDismissed: () -> Unit) {
        when (tip) {
            Tip.STOP_WITH_VOLUME_DOWN -> backStack.push(StopWithVolumeDownTipDestination(onDismissed))
            Tip.IMAGE_CAPTURE ->
                backStack.pushSlideshow(TutorialSlideshow.Type.IMAGE_CONDITION_CAPTURE, onDismissed = onDismissed)
            Tip.IMAGE_DETECTION_AREA ->
                backStack.pushSlideshow(TutorialSlideshow.Type.IMAGE_CONDITION_DETECTION_AREA, 1..1, onDismissed)
            Tip.NUMBER_DETECTION_AREA ->
                backStack.pushSlideshow(TutorialSlideshow.Type.NUMBER_CONDITION_DETECTION_AREA, onDismissed = onDismissed)
            Tip.TEXT_DETECTION_AREA ->
                backStack.pushSlideshow(TutorialSlideshow.Type.TEXT_CONDITION_DETECTION_AREA, onDismissed = onDismissed)
            Tip.ACTIONS_BRIEF ->
                backStack.pushSlideshow(TutorialSlideshow.Type.ACTIONS_LIST, onDismissed = onDismissed)
            Tip.SCREEN_CONDITION_BRIEF ->
                backStack.pushSlideshow(TutorialSlideshow.Type.SCREEN_CONDITIONS_LIST, onDismissed = onDismissed)
        }
    }

    private fun OverlayBackStack.pushSlideshow(
        type: TutorialSlideshow.Type,
        pageRange: IntRange? = null,
        onDismissed: () -> Unit,
    ) {
        val slideshow = getTutorialSlideshow(type, pageRange)
        if (slideshow == null) {
            Log.e(TAG, "Can't show slideshow $type, page range is invalid: $pageRange")
            return
        }

        push(TutorialSlideshowDestination(slideshow, onDismissed))
    }
}

private const val TAG = "TutorialNavigator"
