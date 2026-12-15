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

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.window.core.layout.WindowSizeClass

import com.buzbuz.smartautoclicker.core.common.designsystem.components.appbar.AppTopBar
import com.buzbuz.smartautoclicker.core.common.navigation.ScreenEntries
import com.buzbuz.smartautoclicker.core.common.navigation.TutorialRoute
import com.buzbuz.smartautoclicker.feature.tutorial.R
import com.buzbuz.smartautoclicker.feature.tutorial.domain.model.TutorialCategory
import com.buzbuz.smartautoclicker.feature.tutorial.domain.model.TutorialSlideshow
import com.buzbuz.smartautoclicker.feature.tutorial.ui.game.clickcount.ClickCountGameScreen
import com.buzbuz.smartautoclicker.feature.tutorial.ui.game.timing.TimingGameScreen
import com.buzbuz.smartautoclicker.feature.tutorial.ui.list.TutorialListScreen
import com.buzbuz.smartautoclicker.feature.tutorial.ui.slideshow.TutorialSlideshowFullScreen

import kotlinx.serialization.Serializable

import javax.inject.Inject

@Serializable
internal data class TutorialListRoute(val categoryType: TutorialCategory.Type = TutorialCategory.Type.ROOT)

@Serializable
internal data class TutorialSlideshowRoute(val slideshowType: TutorialSlideshow.Type)

@Serializable
internal data object ClickCountGameRoute

@Serializable
internal data object TimingGameRoute

/**
 * The tutorial screens, entered with [TutorialRoute] on the root category.
 *
 * They are a nested graph: navigating up from the root category pops the whole graph, back to the host screen.
 */
internal class TutorialScreenEntries @Inject constructor() : ScreenEntries {

    override fun NavGraphBuilder.register(navController: NavController) {
        navigation<TutorialRoute>(startDestination = TutorialListRoute()) {
            composable<TutorialListRoute> {
                TutorialScaffold(navController = navController, isScrollable = true) { contentModifier ->
                    TutorialListScreen(
                        onCategoryClicked = { categoryType ->
                            navController.navigate(TutorialListRoute(categoryType))
                        },
                        onSlideshowClicked = { slideshowType ->
                            navController.navigate(TutorialSlideshowRoute(slideshowType))
                        },
                        onClickCountGameStarted = { navController.navigate(ClickCountGameRoute) },
                        onTimingGameStarted = { navController.navigate(TimingGameRoute) },
                        onExit = { navController.popBackStack<TutorialRoute>(inclusive = true) },
                        modifier = contentModifier,
                    )
                }
            }
            composable<TutorialSlideshowRoute> {
                TutorialScaffold(navController = navController) { contentModifier ->
                    TutorialSlideshowFullScreen(
                        onDismissed = { navController.popBackStack<TutorialSlideshowRoute>(inclusive = true) },
                        modifier = contentModifier,
                    )
                }
            }
            composable<ClickCountGameRoute> {
                KeepScreenOn()
                TutorialScaffold(navController = navController, isTopBarHiddenOnCompactHeight = true) {
                    contentModifier ->
                    ClickCountGameScreen(
                        onExit = { navController.popBackStack<ClickCountGameRoute>(inclusive = true) },
                        modifier = contentModifier,
                    )
                }
            }
            composable<TimingGameRoute> {
                KeepScreenOn()
                TutorialScaffold(navController = navController, isTopBarHiddenOnCompactHeight = true) {
                    contentModifier ->
                    TimingGameScreen(
                        onExit = { navController.popBackStack<TimingGameRoute>(inclusive = true) },
                        modifier = contentModifier,
                    )
                }
            }
        }
    }
}

/** The game runs with a scenario and no user input for a while: the screen must not turn off meanwhile. */
@Composable
private fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}

/**
 * Scaffold of a tutorial screen. Each destination owns its own, so the top bar can be adapted to the screen content.
 *
 * @param isScrollable true to collapse the top bar when the content is scrolled.
 * @param isTopBarHiddenOnCompactHeight true to give all the height to a content that can't scroll on landscape
 * phones. The system back still navigates up.
 * @param content the screen, with the modifier applying the Scaffold content padding.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TutorialScaffold(
    navController: NavController,
    isScrollable: Boolean = false,
    isTopBarHiddenOnCompactHeight: Boolean = false,
    content: @Composable (Modifier) -> Unit,
) {
    val scrollBehavior = if (isScrollable) TopAppBarDefaults.enterAlwaysScrollBehavior() else null
    val windowHeightDp = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp().value }
    val isTopBarVisible = !isTopBarHiddenOnCompactHeight ||
            windowHeightDp >= WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND

    Scaffold(
        modifier = scrollBehavior?.let { Modifier.nestedScroll(it.nestedScrollConnection) } ?: Modifier,
        topBar = {
            if (isTopBarVisible) {
                AppTopBar(
                    title = stringResource(R.string.activity_tutorial_name),
                    // Popping the root category also pops the now empty tutorial graph
                    onNavigateUp = dropUnlessResumed { navController.popBackStack() },
                    scrollBehavior = scrollBehavior,
                )
            }
        },
    ) { contentPadding ->
        content(Modifier.padding(contentPadding))
    }
}
