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
package com.buzbuz.smartautoclicker.feature.tutorial.ui

import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

import com.buzbuz.smartautoclicker.core.common.designsystem.components.appbar.AppTopBar
import com.buzbuz.smartautoclicker.feature.tutorial.R
import com.buzbuz.smartautoclicker.feature.tutorial.domain.model.TutorialCategory
import com.buzbuz.smartautoclicker.feature.tutorial.domain.model.TutorialSlideshow
import com.buzbuz.smartautoclicker.feature.tutorial.ui.game.clickcount.ClickCountGameScreen
import com.buzbuz.smartautoclicker.feature.tutorial.ui.game.timing.TimingGameScreen
import com.buzbuz.smartautoclicker.feature.tutorial.ui.list.TutorialListScreen
import com.buzbuz.smartautoclicker.feature.tutorial.ui.slideshow.TutorialSlideshowFullScreen

import kotlinx.serialization.Serializable

@Serializable
internal data class TutorialListRoute(val categoryType: TutorialCategory.Type = TutorialCategory.Type.ROOT)

@Serializable
internal data class TutorialSlideshowRoute(val slideshowType: TutorialSlideshow.Type)

@Serializable
internal data object ClickCountGameRoute

@Serializable
internal data object TimingGameRoute

/**
 * Screens of the [TutorialActivity].
 *
 * @param onExit finishes the activity, when navigating up from the root category.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TutorialNavHost(onExit: () -> Unit) {
    val navController = rememberNavController()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.activity_tutorial_name),
                onNavigateUp = {
                    if (navController.previousBackStackEntry != null) navController.popBackStack()
                    else onExit()
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentPadding ->
        NavHost(
            navController = navController,
            startDestination = TutorialListRoute(),
            modifier = Modifier.padding(contentPadding),
            enterTransition = { slideIntoContainer(SlideDirection.Start) },
            exitTransition = { slideOutOfContainer(SlideDirection.Start) },
            popEnterTransition = { slideIntoContainer(SlideDirection.End) },
            popExitTransition = { slideOutOfContainer(SlideDirection.End) },
        ) {
            composable<TutorialListRoute> {
                TutorialListScreen(
                    onCategoryClicked = { categoryType -> navController.navigate(TutorialListRoute(categoryType)) },
                    onSlideshowClicked = { slideshowType ->
                        navController.navigate(TutorialSlideshowRoute(slideshowType))
                    },
                    onClickCountGameStarted = { navController.navigate(ClickCountGameRoute) },
                    onTimingGameStarted = { navController.navigate(TimingGameRoute) },
                    onExit = onExit,
                )
            }
            composable<TutorialSlideshowRoute> {
                TutorialSlideshowFullScreen(
                    onDismissed = { navController.popBackStack() },
                )
            }
            composable<ClickCountGameRoute> {
                ClickCountGameScreen(
                    onExit = { navController.popBackStack<ClickCountGameRoute>(inclusive = true) },
                )
            }
            composable<TimingGameRoute> {
                TimingGameScreen(
                    onExit = { navController.popBackStack<TimingGameRoute>(inclusive = true) },
                )
            }
        }
    }
}

