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
package com.buzbuz.smartautoclicker.feature.tutorial.ui.overlay

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.VectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.tutorial.R

/**
 * The instructions of a tutorial step, with an optional illustration.
 *
 * @param isLandscape true to display the illustration next to the instructions, false to display it below them.
 */
@Composable
internal fun TutorialInstructionsCard(
    @StringRes instructionsRes: Int,
    image: TutorialInstructionsImageUiState?,
    isLandscape: Boolean,
    modifier: Modifier = Modifier,
) {
    ContentCard(
        modifier = modifier.fillMaxWidth(),
        border = BorderStroke(INSTRUCTIONS_BORDER_WIDTH, colorResource(R.color.tutorial_header_card_border)),
    ) {
        when {
            image == null -> InstructionsText(instructionsRes, Modifier.fillMaxWidth())

            isLandscape -> Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InstructionsText(instructionsRes, Modifier.weight(1f))
                VerticalDivider(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(horizontal = KlickrTheme.spacing.m, vertical = KlickrTheme.spacing.s),
                )
                InstructionsImage(image, Modifier.weight(1f))
            }

            else -> {
                InstructionsText(instructionsRes, Modifier.fillMaxWidth())
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.m),
                )
                InstructionsImage(image, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun InstructionsText(@StringRes instructionsRes: Int, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(instructionsRes),
        modifier = modifier,
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun InstructionsImage(image: TutorialInstructionsImageUiState, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val painter = painterResource(image.imageRes)
        Image(
            painter = painter,
            contentDescription = null,
            // The icons tint from the overlay context theme, which doesn't follow the Compose night theme.
            colorFilter = if (painter is VectorPainter) ColorFilter.tint(LocalContentColor.current) else null,
            modifier = Modifier
                .padding(vertical = KlickrTheme.spacing.s)
                .sizeIn(
                    minWidth = IMAGE_MIN_SIZE,
                    minHeight = IMAGE_MIN_SIZE,
                    maxWidth = IMAGE_MAX_WIDTH,
                    maxHeight = IMAGE_MAX_HEIGHT,
                ),
            contentScale = ContentScale.Fit,
        )

        Text(
            text = stringResource(image.descriptionRes),
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

private val INSTRUCTIONS_BORDER_WIDTH = 2.dp
private val IMAGE_MIN_SIZE = 48.dp
private val IMAGE_MAX_WIDTH = 144.dp
private val IMAGE_MAX_HEIGHT = 82.dp

@ComponentPreviews
@Composable
private fun TutorialInstructionsCardPreview() {
    val image = TutorialInstructionsImageUiState(
        imageRes = R.drawable.tutorial_instructions_pixel_picker,
        descriptionRes = R.string.message_tutorial_color_conditions_step_secondary_6,
    )

    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            ) {
                TutorialInstructionsCard(
                    instructionsRes = R.string.message_tutorial_color_conditions_step_3,
                    image = image,
                    isLandscape = false,
                )
                TutorialInstructionsCard(
                    instructionsRes = R.string.message_tutorial_color_conditions_step_3,
                    image = image,
                    isLandscape = true,
                )
            }
        }
    }
}
