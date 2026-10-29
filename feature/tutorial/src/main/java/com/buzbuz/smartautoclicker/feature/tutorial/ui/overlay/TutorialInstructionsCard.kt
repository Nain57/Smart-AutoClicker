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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

/** The instructions of a tutorial step, with an optional illustration. */
@Composable
internal fun TutorialInstructionsCard(
    @StringRes instructionsRes: Int,
    image: TutorialInstructionsImageUiState?,
    modifier: Modifier = Modifier,
) {
    ContentCard(
        modifier = modifier.fillMaxWidth(),
        border = BorderStroke(INSTRUCTIONS_BORDER_WIDTH, colorResource(R.color.tutorial_header_card_border)),
    ) {
        Text(
            text = stringResource(instructionsRes),
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )

        if (image == null) return@ContentCard

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.m),
        )

        Image(
            painter = painterResource(image.imageRes),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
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
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** Same values as the View based instructions. */
private val INSTRUCTIONS_BORDER_WIDTH = 2.dp
private val IMAGE_MIN_SIZE = 48.dp
private val IMAGE_MAX_WIDTH = 144.dp
private val IMAGE_MAX_HEIGHT = 82.dp

@ComponentPreviews
@Composable
private fun TutorialInstructionsCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            TutorialInstructionsCard(
                instructionsRes = R.string.message_tutorial_color_conditions_step_3,
                image = TutorialInstructionsImageUiState(
                    imageRes = R.drawable.tutorial_instructions_pixel_picker,
                    descriptionRes = R.string.message_tutorial_color_conditions_step_secondary_6,
                ),
                modifier = Modifier.padding(KlickrTheme.spacing.l),
            )
        }
    }
}
