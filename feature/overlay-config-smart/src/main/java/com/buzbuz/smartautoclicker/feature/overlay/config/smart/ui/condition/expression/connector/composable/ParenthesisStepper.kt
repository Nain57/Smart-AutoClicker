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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.expression.connector.composable

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.domain.model.condition.MAX_CONDITION_PARENTHESES
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.expression.connector.parenthesesText

/**
 * A vertical stepper from 0 to the maximum count of parentheses. A count above it, after the merge of a deleted
 * condition, can only be lowered.
 */
@Composable
internal fun ParenthesesStepper(
    parenthesis: Char,
    count: Int,
    label: String,
    increaseDescription: String,
    decreaseDescription: String,
    onCountChanged: (Int) -> Unit,
) {
    val outline = MaterialTheme.colorScheme.onSurface

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Column(
            modifier = Modifier
                .width(60.dp)
                .clip(StepperShape)
                .border(BorderStroke(ControlBorderWidth, outline), StepperShape),
        ) {
            StepperButton(
                icon = R.drawable.ds_ic_add,
                contentDescription = increaseDescription,
                enabled = count < MAX_CONDITION_PARENTHESES,
                onClick = { onCountChanged(count + 1) },
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .background(outline)
                    .padding(vertical = ControlBorderWidth)
                    .background(if (count > 0) outline else MaterialTheme.colorScheme.surfaceContainerHigh)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (count > 0) parenthesesText(parenthesis, count) else "0",
                    color = if (count > 0) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.outline,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    letterSpacing = (-0.06).em,
                    maxLines = 1,
                )
            }

            StepperButton(
                icon = R.drawable.ic_remove,
                contentDescription = decreaseDescription,
                enabled = count > 0,
                onClick = { onCountChanged(count - 1) },
            )
        }

        ControlLabel(label)
    }
}

@Composable
private fun StepperButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(44.dp),
        enabled = enabled,
        colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            modifier = Modifier.size(20.dp),
        )
    }
}

private val ControlBorderWidth = 2.dp
private val StepperShape = RoundedCornerShape(16.dp)

/** Empty, set, and at maximum: each one disables a different button. */
@ComponentPreviews
@Composable
private fun ParenthesesStepperPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                listOf(0, 2, MAX_CONDITION_PARENTHESES).forEach { initialCount ->
                    var count by remember { mutableIntStateOf(initialCount) }
                    ParenthesesStepper(
                        parenthesis = '(',
                        count = count,
                        label = stringResource(R.string.field_condition_connector_open),
                        increaseDescription = stringResource(R.string.content_desc_add_opening_parenthesis),
                        decreaseDescription = stringResource(R.string.content_desc_remove_opening_parenthesis),
                        onCountChanged = { count = it },
                    )
                }
            }
        }
    }
}