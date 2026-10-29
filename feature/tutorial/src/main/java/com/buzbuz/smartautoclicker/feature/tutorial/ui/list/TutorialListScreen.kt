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
package com.buzbuz.smartautoclicker.feature.tutorial.ui.list

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.util.Log
import android.widget.Toast

import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.display.recorder.createScreenCaptureIntentCompat
import com.buzbuz.smartautoclicker.feature.tutorial.R
import com.buzbuz.smartautoclicker.feature.tutorial.domain.model.TutorialCategory
import com.buzbuz.smartautoclicker.feature.tutorial.domain.model.TutorialCategoryUiItems
import com.buzbuz.smartautoclicker.feature.tutorial.domain.model.TutorialCategoryUiState
import com.buzbuz.smartautoclicker.feature.tutorial.domain.model.TutorialItem
import com.buzbuz.smartautoclicker.feature.tutorial.domain.model.TutorialSlideshow
import com.buzbuz.smartautoclicker.core.ui.R as UiR

/**
 * Content of a tutorial category: its sub categories, tutorials and slideshows.
 *
 * @param onCategoryClicked navigates to the content of a sub category.
 * @param onSlideshowClicked navigates to a slideshow.
 * @param onClickCountGameStarted navigates to the click count game, once its tutorial is started.
 * @param onExit closes the tutorials, when the device can't run them.
 */
@Composable
internal fun TutorialListScreen(
    onCategoryClicked: (TutorialCategory.Type) -> Unit,
    onSlideshowClicked: (TutorialSlideshow.Type) -> Unit,
    onClickCountGameStarted: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TutorialListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalActivity.current as? AppCompatActivity
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    var requestedTutorial by rememberSaveable { mutableStateOf<TutorialItem.Type?>(null) }
    var isUnsupportedDeviceDialogShown by rememberSaveable { mutableStateOf(false) }

    val projectionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        result ->
        val tutorialType = requestedTutorial ?: return@rememberLauncherForActivityResult
        requestedTutorial = null

        val projectionData = result.data
        if (result.resultCode == Activity.RESULT_OK && projectionData != null) {
            if (tutorialType == TutorialItem.Type.TIMER_REACHED_CONDITION) {
                // TODO: TimingGameFragment is not migrated to compose yet. Start the tutorial with
                //  TutorialListViewModel.startTutorial, then navigate to the TimingGame.
                Log.w(TAG, "Timing game is not available yet")
            } else {
                viewModel.startTutorial(tutorialType, result.resultCode, projectionData)
                onClickCountGameStarted()
            }
        } else {
            Toast.makeText(context, UiR.string.toast_denied_screen_sharing_permission, Toast.LENGTH_SHORT).show()
        }
    }

    // Back from a tutorial game, or the tutorial was stopped from the overlay
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.stopTutorial() }

    TutorialList(
        uiState = uiState,
        onItemClicked = { item ->
            if (!lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return@TutorialList

            when (item) {
                is TutorialCategoryUiItems.Item.Category -> onCategoryClicked(item.type)
                is TutorialCategoryUiItems.Item.Slideshow -> onSlideshowClicked(item.type)
                is TutorialCategoryUiItems.Item.Tutorial -> {
                    if (activity == null) return@TutorialList
                    viewModel.startPermissionFlowIfNeeded(activity) {
                        requestedTutorial = item.type
                        if (!projectionLauncher.launchScreenCapture(context)) {
                            requestedTutorial = null
                            isUnsupportedDeviceDialogShown = true
                        }
                    }
                }
            }
        },
        modifier = modifier,
    )

    if (isUnsupportedDeviceDialogShown) {
        UnsupportedDeviceDialog(
            onDismissed = {
                isUnsupportedDeviceDialogShown = false
                onExit()
            },
        )
    }
}

@Composable
internal fun TutorialList(
    uiState: TutorialCategoryUiState,
    onItemClicked: (TutorialCategoryUiItems.Item) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        TutorialCategoryUiState.Loading ->
            Box(modifier = modifier.fillMaxSize()) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

        is TutorialCategoryUiState.Loaded ->
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
            ) {
                itemsIndexed(
                    items = uiState.items,
                    key = { index, item -> item.key(index) },
                    contentType = { _, item -> item.javaClass },
                ) { _, item ->
                    when (item) {
                        is TutorialCategoryUiItems.Header ->
                            TutorialCategoryHeader(header = item)

                        TutorialCategoryUiItems.SectionDivider ->
                            HorizontalDivider(
                                modifier = Modifier.padding(
                                    horizontal = KlickrTheme.spacing.l,
                                    vertical = KlickrTheme.spacing.l,
                                ),
                            )

                        is TutorialCategoryUiItems.Item ->
                            TutorialListItem(item = item, onClick = { onItemClicked(item) })
                    }
                }
            }
    }
}

@Composable
private fun UnsupportedDeviceDialog(onDismissed: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismissed,
        confirmButton = {
            TextButton(onClick = onDismissed) {
                Text(text = stringResource(android.R.string.ok))
            }
        },
        title = { Text(text = stringResource(UiR.string.dialog_overlay_title_warning)) },
        text = { Text(text = stringResource(UiR.string.message_error_screen_capture_permission_dialog_not_found)) },
    )
}

/** @return false if the projection permission screen can't be displayed. There is no way to use the app then. */
private fun ActivityResultLauncher<Intent>.launchScreenCapture(context: Context): Boolean {
    val projectionManager = ContextCompat.getSystemService(context, MediaProjectionManager::class.java) ?: return false

    // The component name defined in com.android.internal.R.string.config_mediaProjectionPermissionDialogComponent
    // specifying the dialog to start to request the permission is invalid on some devices (Chinese Honor6X Android 10).
    return try {
        launch(projectionManager.createScreenCaptureIntentCompat(forceEntireScreen = true))
        true
    } catch (ex: Exception) {
        Log.e(TAG, "Can't start projection permission screen", ex)
        false
    }
}

private fun TutorialCategoryUiItems.key(index: Int): String =
    when (this) {
        is TutorialCategoryUiItems.Header -> "header"
        TutorialCategoryUiItems.SectionDivider -> "divider_$index"
        is TutorialCategoryUiItems.Item.Category -> "category_${type.name}"
        is TutorialCategoryUiItems.Item.Tutorial -> "tutorial_${type.name}"
        is TutorialCategoryUiItems.Item.Slideshow -> "slideshow_${type.name}"
    }

private const val TAG = "TutorialListScreen"

@ScreenPreviews
@Composable
private fun TutorialListPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            TutorialList(
                uiState = TutorialCategoryUiState.Loaded(
                    categoryNameRes = R.string.tutorial_category_root_name,
                    items = listOf(
                        TutorialCategoryUiItems.Header(
                            categoryNameRes = R.string.tutorial_category_root_name,
                            descriptionRes = R.string.tutorial_category_root_desc_long,
                            iconRes = R.drawable.ic_tutorials,
                        ),
                        TutorialCategoryUiItems.SectionDivider,
                        TutorialCategoryUiItems.Item.Category(
                            type = TutorialCategory.Type.BASICS,
                            nameRes = R.string.tutorial_category_basics_name,
                            descriptionRes = R.string.tutorial_category_basics_desc_short,
                            iconRes = R.drawable.ic_click,
                        ),
                        TutorialCategoryUiItems.Item.Tutorial(
                            type = TutorialItem.Type.COLOR_CONDITION,
                            nameRes = R.string.tutorial_category_basics_name,
                            descriptionRes = R.string.tutorial_category_basics_desc_short,
                            tutorialCompleted = false,
                        ),
                    ),
                ),
                onItemClicked = {},
            )
        }
    }
}
