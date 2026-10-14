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
package com.buzbuz.smartautoclicker.core.common.navigation

import android.content.Context
import androidx.annotation.MainThread
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.Tip
import dagger.hilt.EntryPoints

interface TutorialNavigator {

    fun startTutorialActivity(context: Context)

    fun showTipDialog(context: Context, tip: Tip, onDismissed: (() -> Unit)? = null)

    /**
     * The Compose overlays equivalent of [showTipDialog] for [Tip.STOP_WITH_VOLUME_DOWN].
     *
     * @param onDismissed called once the tip is closed, after it is popped: it can navigate.
     */
    @MainThread
    fun pushStopWithVolumeDownTip(backStack: OverlayBackStack, onDismissed: () -> Unit = {})

}

fun Context.getTutorialNavigator(): TutorialNavigator =
    EntryPoints
        .get(applicationContext, NavigationEntryPoint::class.java)
        .tutorialNavigator()
