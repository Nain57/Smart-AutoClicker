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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.brief

import android.content.res.Configuration

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.badges.ErrorBadge
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.brief.briefCardWidth
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.item.ConditionAliasBadge

/**
 * A screen condition in the brief panel, [briefCardWidth] wide and filling the height given to it, centered in its
 * space. Its details are on the side of its icon.
 */
@Composable
internal fun ScreenConditionBriefCard(
    item: ScreenConditionBriefItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    alias: String? = null,
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val titleMaxLines = if (isLandscape) 2 else 1

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Card(onClick = onClick, modifier = modifier.width(briefCardWidth).fillMaxHeight()) {
            Box(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .padding(horizontal = KlickrTheme.spacing.l),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ConditionIcon(icon = item.icon, modifier = Modifier.padding(end = KlickrTheme.spacing.m))
                    Column(
                        modifier = Modifier.weight(1f).padding(start = KlickrTheme.spacing.xs),
                        verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs),
                    ) {
                        ConditionName(name = item.name, maxLines = titleMaxLines)
                        when (val details = item.details) {
                            is ScreenConditionBriefDetails.Screen -> ScreenConditionDetails(details = details)
                            is ScreenConditionBriefDetails.Trigger -> TriggerConditionDetails(details = details)
                        }
                    }
                }

                Row(
                    modifier = Modifier.align(Alignment.TopEnd).padding(KlickrTheme.spacing.s),
                    horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (item.isInError) ErrorBadge()
                    alias?.let { ConditionAliasBadge(alias = it) }
                }
            }
        }
    }
}

@Composable
private fun ConditionName(name: String, maxLines: Int) {
    Text(
        text = name,
        modifier = Modifier.fillMaxWidth(),
        style = KlickrTheme.typography.cardTitle,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun ScreenConditionDetails(details: ScreenConditionBriefDetails.Screen) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
    ) {
        IconWithText(
            icon = R.drawable.ic_threshold,
            text = stringResource(R.string.item_image_condition_desc_threshold, details.threshold),
        )
        IconWithText(icon = details.shouldBeDetectedIcon, text = stringResource(details.shouldBeDetectedText))
    }
}

@Composable
private fun TriggerConditionDetails(details: ScreenConditionBriefDetails.Trigger) {
    Text(
        text = details.description,
        modifier = Modifier.fillMaxWidth(),
        style = MaterialTheme.typography.bodyMedium,
        fontStyle = FontStyle.Italic,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun IconWithText(@DrawableRes icon: Int, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xxs),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(DetailIconSize),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontStyle = FontStyle.Italic,
            maxLines = 1,
        )
    }
}

@Composable
private fun ConditionIcon(icon: ScreenConditionBriefIcon, modifier: Modifier = Modifier) {
    val iconModifier = modifier.size(KlickrTheme.dimensions.dialogChoiceIconSize)

    when (icon) {
        is ScreenConditionBriefIcon.Color -> Box(
            modifier = iconModifier
                .border(ColorIndicatorBorderWidth, LocalContentColor.current, CircleShape)
                .padding(ColorIndicatorBorderWidth)
                .background(Color(icon.color), CircleShape),
        )

        is ScreenConditionBriefIcon.Drawable -> Icon(
            painter = painterResource(icon.icon),
            contentDescription = null,
            modifier = iconModifier,
        )
    }
}

private val DetailIconSize = 18.dp
private val ColorIndicatorBorderWidth = 3.dp

@ComponentPreviews
@Composable
private fun ScreenConditionBriefCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Column(
            modifier = Modifier.width(400.dp).padding(KlickrTheme.spacing.l),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
        ) {
            PreviewSlot { ScreenConditionBriefCard(
                item = ScreenConditionBriefItem(
                    id = Identifier(id = 1L),
                    name = "Reward button",
                    details = ScreenConditionBriefDetails.Screen(
                        shouldBeDetectedIcon = R.drawable.ds_ic_confirm,
                        shouldBeDetectedText = R.string.item_image_condition_visible,
                        threshold = 4,
                    ),
                    icon = ScreenConditionBriefIcon.Drawable(R.drawable.ic_condition_image),
                    isInError = false,
                ),
                onClick = {},
                alias = "A",
            ) }
            PreviewSlot { ScreenConditionBriefCard(
                item = ScreenConditionBriefItem(
                    id = Identifier(id = 3L),
                    name = "Reward Color",
                    details = ScreenConditionBriefDetails.Screen(
                        shouldBeDetectedIcon = R.drawable.ds_ic_confirm,
                        shouldBeDetectedText = R.string.item_image_condition_visible,
                        threshold = 4,
                    ),
                    icon = ScreenConditionBriefIcon.Color(0xFFC83228.toInt()),
                    isInError = false,
                ),
                onClick = {},
            ) }
            PreviewSlot { ScreenConditionBriefCard(
                item = ScreenConditionBriefItem(
                    id = Identifier(id = 4L),
                    name = "Every 10 seconds",
                    details = ScreenConditionBriefDetails.Trigger("10 s after event is enabled"),
                    icon = ScreenConditionBriefIcon.Drawable(R.drawable.ic_condition_timer_reached),
                    isInError = false,
                ),
                onClick = {},
            ) }
            PreviewSlot { ScreenConditionBriefCard(
                item = ScreenConditionBriefItem(
                    id = Identifier(id = 2L),
                    name = "Red pixel",
                    details = ScreenConditionBriefDetails.Screen(
                        shouldBeDetectedIcon = R.drawable.ds_ic_cancel,
                        shouldBeDetectedText = R.string.item_image_condition_not_visible,
                        threshold = 12,
                    ),
                    icon = ScreenConditionBriefIcon.Color(0xFFC83228.toInt()),
                    isInError = true,
                ),
                onClick = {},
                alias = "D",
            ) }
        }
    }
}

@Composable
private fun PreviewSlot(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().height(80.dp)) { content() }
}
