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
package com.buzbuz.smartautoclicker.feature.tutorial.ui.game.clickcount

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.tutorial.subject.quickclickgame.QuickClickGameTargetType
import com.buzbuz.smartautoclicker.feature.tutorial.R

/**
 * Area of the click count game, with the targets centered on their position, but kept inside of it.
 *
 * @param content displayed over the targets, centered in the area.
 */
@Composable
internal fun ClickCountGameArea(
    targets: List<ClickCountGameTargetUiState>,
    onTargetClicked: (QuickClickGameTargetType) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit = {},
) {
    OutlinedCard(modifier = modifier) {
        Box(modifier = Modifier.fillMaxSize()) {
            Layout(
                content = {
                    targets.forEach { target ->
                        key(target.type) {
                            ClickCountGameTarget(target = target, onClick = { onTargetClicked(target.type) })
                        }
                    }
                },
                modifier = Modifier.fillMaxSize(),
            ) { measurables, constraints ->
                val margin = TARGET_MARGIN.roundToPx()
                val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }

                layout(constraints.maxWidth, constraints.maxHeight) {
                    placeables.forEachIndexed { index, placeable ->
                        val target = targets[index]
                        placeable.place(
                            x = centeredPosition(target.x, constraints.maxWidth, placeable.width, margin),
                            y = centeredPosition(target.y, constraints.maxHeight, placeable.height, margin),
                        )
                    }
                }
            }

            Box(modifier = Modifier.align(Alignment.Center), content = content)
        }
    }
}

@Composable
private fun ClickCountGameTarget(
    target: ClickCountGameTargetUiState,
    onClick: () -> Unit,
) {
    // No click indication on images: it would be captured by the detection.
    when (target) {
        is ClickCountGameTargetUiState.Image ->
            Image(
                painter = painterResource(target.iconRes),
                contentDescription = null,
                modifier = Modifier
                    .size(IMAGE_TARGET_SIZE)
                    .clickable(interactionSource = null, indication = null, onClick = onClick),
            )

        is ClickCountGameTargetUiState.Label ->
            OutlinedButton(onClick = onClick, modifier = Modifier.width(TEXT_TARGET_WIDTH)) {
                Text(text = stringResource(target.textRes))
            }

        is ClickCountGameTargetUiState.Number ->
            OutlinedButton(onClick = onClick, modifier = Modifier.width(TEXT_TARGET_WIDTH)) {
                Text(text = target.value)
            }
    }
}

/** @return the start of an item of [itemSize] centered on [ratio] of [areaSize], kept [margin] away from the edges. */
private fun centeredPosition(ratio: Float, areaSize: Int, itemSize: Int, margin: Int): Int =
    (ratio * areaSize - itemSize / 2f).toInt()
        .coerceAtMost(areaSize - itemSize - margin)
        .coerceAtLeast(margin)

private val IMAGE_TARGET_SIZE = 100.dp
private val TEXT_TARGET_WIDTH = 150.dp
private val TARGET_MARGIN = 8.dp

@ComponentPreviews
@Composable
private fun ClickCountGameAreaPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            ClickCountGameArea(
                targets = listOf(
                    ClickCountGameTargetUiState.Image(QuickClickGameTargetType.IMAGE_BLUE, 0.2f, 0.2f, R.drawable.ic_target_blue),
                    ClickCountGameTargetUiState.Label(QuickClickGameTargetType.TEXT_HELLO, 0.7f, 0.5f, R.string.button_text_hello),
                    ClickCountGameTargetUiState.Number(QuickClickGameTargetType.NUMBER, 0.3f, 0.9f, "42"),
                ),
                onTargetClicked = {},
                modifier = Modifier.size(width = 360.dp, height = 400.dp),
            )
        }
    }
}
