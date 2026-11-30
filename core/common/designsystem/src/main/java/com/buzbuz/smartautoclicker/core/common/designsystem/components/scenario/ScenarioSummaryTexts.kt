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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.scenario

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

import com.buzbuz.smartautoclicker.core.common.designsystem.R
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.countText
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.numberText

/** The content of a smart scenario, in one line: "4 events in 2 groups", or "No events yet" without events. */
@Composable
fun smartScenarioSummaryText(eventCount: Int, groupCount: Int): String =
    if (eventCount == 0) stringResource(R.string.ds_scenario_summary_smart_empty)
    else stringResource(
        R.string.ds_scenario_summary_smart,
        countText(R.plurals.ds_scenario_event_count, eventCount.toLong()),
        countText(R.plurals.ds_scenario_group_count, groupCount.toLong()),
    )

/**
 * The content of a simple scenario, in one line: "3 actions · Repeat ×1", or "No actions yet" without actions.
 *
 * @param repeatCount the number of repetitions, null if infinite.
 */
@Composable
fun dumbScenarioSummaryText(actionCount: Int, repeatCount: Int?): String =
    if (actionCount == 0) stringResource(R.string.ds_scenario_summary_dumb_empty)
    else stringResource(
        R.string.ds_scenario_summary_dumb,
        countText(R.plurals.ds_scenario_action_count, actionCount.toLong()),
        repeatText(repeatCount),
    )

@Composable
private fun repeatText(count: Int?): String =
    if (count == null) stringResource(R.string.ds_scenario_repeat_infinite)
    else stringResource(R.string.ds_scenario_repeat_count, numberText(count.toLong()))
