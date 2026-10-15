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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.screen.text.alphabet

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope

import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.OverlayWindowsController
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.ActivityStarterDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlaysEntryPoint
import com.buzbuz.smartautoclicker.core.common.overlays.manager.OverlayManager
import com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.screen.text.alphabet.required.RequiredAlphabetScreen
import com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.screen.text.alphabet.selection.AlphabetSelectionScreen

import dagger.hilt.EntryPoints
import dagger.hilt.android.AndroidEntryPoint

import kotlinx.coroutines.launch

import javax.inject.Inject

/** The sheets displayed by the [AlphabetActivity]. */
enum class AlphabetSheet {
    /** Selection of the alphabet of the edited text condition. */
    SELECTION,
    /** Download of the alphabets required by the running scenario. */
    REQUIRED,
}

/** We use an activiy instead of an overlay here because the Play Asset Delivery requires a foreground Activity. */
@AndroidEntryPoint
class AlphabetActivity : ComponentActivity() {

    companion object {
        private const val EXTRA_SHEET =
            "com.buzbuz.smartautoclicker.feature.smart.config.ui.EXTRA_ALPHABET_SHEET"

        fun getStartIntent(context: Context, sheet: AlphabetSheet): Intent =
            Intent(context, AlphabetActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(EXTRA_SHEET, sheet.name)
    }

    @Inject lateinit var overlayBackStack: OverlayBackStack
    @Inject lateinit var overlayWindowsController: OverlayWindowsController

    private val overlayManager: OverlayManager by lazy {
        EntryPoints.get(applicationContext, OverlaysEntryPoint::class.java)
            .overlayManager()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // The Compose overlays are not hidden by the OverlayManager, the ActivityStarterMenu would be shown over the sheet
        overlayManager.hideAll()
        overlayWindowsController.setSuspended(true)

        val extra = intent?.getStringExtra(EXTRA_SHEET)
        val sheet = AlphabetSheet.entries.find { it.name == extra }
        if (sheet == null) {
            Log.e(TAG, "Invalid sheet $extra")
            finish()
            return
        }

        setContent {
            KlickrTheme {
                AlphabetBottomSheet(onDismissed = ::finish) { dismiss ->
                    when (sheet) {
                        AlphabetSheet.SELECTION -> AlphabetSelectionScreen(onDismiss = dismiss)
                        AlphabetSheet.REQUIRED -> RequiredAlphabetScreen(onDismiss = dismiss)
                    }
                }
            }
        }
    }

    // Replaces android:noHistory, which lets the system finish the activity while it is stopping and can desync its
    // lifecycle. Finishing once stopped also ensures the overlays visibility is restored when the user leaves.
    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        overlayManager.restoreVisibility()

        // Nothing is popped if the user already went back with the menu, or if it was started without it
        if (!isChangingConfigurations) {
            overlayBackStack.popUpTo(inclusive = true) { it is ActivityStarterDestination }
            // After the pop, or the ActivityStarterMenu would be shown until it is removed
            overlayWindowsController.setSuspended(false)
        }
    }
}

/**
 * Expanded, non draggable sheet, as the content scrolls.
 *
 * @param onDismissed called once the sheet is hidden.
 * @param content the content of the sheet, with the method hiding it with an animation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlphabetBottomSheet(
    onDismissed: () -> Unit,
    content: @Composable (dismiss: () -> Unit) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val dismiss: () -> Unit = {
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismissed() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissed,
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        dragHandle = null,
    ) {
        content(dismiss)
    }
}

private const val TAG = "AlphabetActivity"
