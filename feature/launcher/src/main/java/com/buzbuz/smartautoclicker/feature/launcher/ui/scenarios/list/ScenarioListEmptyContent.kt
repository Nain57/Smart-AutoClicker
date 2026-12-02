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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign

import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition

import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme

/**
 * Displayed instead of the scenario list when there is no scenario, inviting the user to create one.
 * The animation is next to the text in landscape, above it in portrait.
 */
@Composable
internal fun ScenarioListEmptyContent(
    onCreateClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight

        Column(modifier = Modifier.fillMaxSize()) {
            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    EmptyAnimation()
                    EmptyText(modifier = Modifier.weight(1f).padding(end = KlickrTheme.spacing.xxl))
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Weighted so the text is measured first and the animation shrinks into the remaining space.
                    EmptyAnimation(modifier = Modifier.weight(1f, fill = false))
                    EmptyText(modifier = Modifier.padding(horizontal = KlickrTheme.spacing.l))
                }
            }

            Button(
                onClick = onCreateClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = KlickrTheme.spacing.xl, vertical = KlickrTheme.spacing.l),
            ) {
                Text(stringResource(R.string.button_text_create_scenario))
            }
        }
    }
}

@Composable
private fun EmptyAnimation(modifier: Modifier = Modifier) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.lottie_empty))
    LottieAnimation(composition = composition, modifier = modifier, iterations = LottieConstants.IterateForever)
}

@Composable
private fun EmptyText(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.message_empty_scenario_list),
        modifier = modifier,
        style = KlickrTheme.typography.emptyTitle,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
    )
}

@ScreenPreviews
@Composable
private fun ScenarioListEmptyContentPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            ScenarioListEmptyContent(onCreateClick = {})
        }
    }
}
