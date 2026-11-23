/*
 * Copyright (C) 2025 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.details.condition

import android.content.Context
import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.di.Dispatcher
import com.buzbuz.smartautoclicker.core.base.di.HiltCoroutineDispatchers.IO
import com.buzbuz.smartautoclicker.core.bitmaps.BitmapRepository
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.domain.extensions.getConditionBitmap
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation.EQUALS
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation.GREATER
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation.GREATER_OR_EQUALS
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation.LOWER
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation.LOWER_OR_EQUALS
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportConditionResult
import com.buzbuz.smartautoclicker.core.ui.utils.formatDuration
import com.buzbuz.smartautoclicker.feature.overlay.debugging.R
import com.buzbuz.smartautoclicker.feature.overlay.debugging.domain.usecase.GetOccurrenceEventUseCase
import com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.details.DebugReportEventOccurrenceDetailsDestination
import com.buzbuz.smartautoclicker.feature.overlay.debugging.utils.formatDebugDuration
import com.buzbuz.smartautoclicker.feature.overlay.debugging.utils.getConditionExpressionDisplayText
import com.buzbuz.smartautoclicker.feature.overlay.debugging.utils.toNaturalDisplayString

import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext

import javax.inject.Inject

/** ViewModel for the [DebugConditionPage]. */
@OverlayViewModel
class DebugConditionContentViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:Dispatcher(IO) private val ioDispatcher: CoroutineDispatcher,
    destination: OverlayDestination,
    getOccurrenceEvent: GetOccurrenceEventUseCase,
    private val bitmapRepository: BitmapRepository,
) : ViewModel() {

    private val args = destination as DebugReportEventOccurrenceDetailsDestination

    val uiState: StateFlow<DebugConditionContentUiState> =
        flow {
            val event = getOccurrenceEvent(args.scenarioId, args.occurrence) ?: return@flow
            emit(
                DebugConditionContentUiState.Available(
                    items = buildList {
                        add(event.toHeaderItem())
                        addAll(args.occurrence.conditionsResults.toItems(event))
                    },
                )
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DebugConditionContentUiState.Loading,
        )

    /** @return the bitmap of the condition, or null if it can't be loaded. */
    suspend fun getConditionBitmap(condition: ScreenCondition.Image): Bitmap? =
        withContext(ioDispatcher) {
            bitmapRepository.getConditionBitmap(condition)
        }

    private fun Event.toHeaderItem(): EventOccurrenceItem.Header =
        EventOccurrenceItem.Header(
            conditionExpressionText = conditions.getConditionExpressionDisplayText(context),
        )

    /**
     * Conditions are displayed in the event order. The ones without a result have been skipped by the evaluation, as
     * they could not change the event result.
     */
    private fun List<DebugReportConditionResult>.toItems(event: Event): List<EventOccurrenceItem> =
        event.conditions
            .sortedBy { condition -> condition.priority }
            .mapNotNull { condition ->
                val result = find { result -> condition.id.databaseId == result.conditionId }
                    ?: return@mapNotNull condition.toNotEvaluatedItem()

                when {
                    condition is ScreenCondition && result is DebugReportConditionResult.ScreenCondition ->
                        condition.toItem(result)
                    condition is TriggerCondition && result is DebugReportConditionResult.TriggerCondition ->
                        condition.toItem(result)
                    else -> null
                }
            }

    private fun Condition.toNotEvaluatedItem(): EventOccurrenceItem =
        EventOccurrenceItem.NotEvaluated(
            id = id.databaseId,
            conditionName = name,
            iconRes = getIcon(),
        )

    private fun ScreenCondition.toItem(result: DebugReportConditionResult.ScreenCondition): EventOccurrenceItem =
        EventOccurrenceItem.Screen(
            id = result.conditionId,
            condition = this,
            conditionName = name,
            durationText = result.detectionDurationMs.formatDebugDuration(),
            shouldDetectedValue = shouldBeDetected,
            isFulfilledValue = result.isFulFilled,
            confidenceValid = result.confidenceRate.toDisplayConfidence() >= threshold.toMinimumConfidence(),
            confidenceText = context.getString(
                R.string.item_event_occurrence_details_image_confidence,
                result.confidenceRate.toDisplayConfidence(), threshold.toMinimumConfidence(),
            ),
        )

    private fun TriggerCondition.toItem(result: DebugReportConditionResult.TriggerCondition): EventOccurrenceItem =
        EventOccurrenceItem.Trigger(
            id = result.conditionId,
            conditionName = name,
            iconRes = getIcon(),
            description = getDescription(),
        )

    private fun TriggerCondition.getDescription(): String =
        when (this) {
            is TriggerCondition.OnBroadcastReceived -> context.getString(
                R.string.item_event_occurrence_details_trigger_desc_broadcast,
                intentAction.getIntentActionDisplayName(),
            )
            is TriggerCondition.OnCounterCountReached -> context.getString(
                R.string.item_event_occurrence_details_trigger_desc_counter,
                counterName,
                comparisonOperation.getComparisonOperationDisplayName(),
                counterValue.toNaturalDisplayString(),
            )
            is TriggerCondition.OnTimerReached -> context.getString(
                R.string.item_event_occurrence_details_trigger_desc_timer,
                formatDuration(durationMs),
            )
        }

    @DrawableRes
    private fun Condition.getIcon(): Int =
        when (this) {
            is ScreenCondition.Color -> R.drawable.ic_condition_color
            is ScreenCondition.Image -> R.drawable.ic_condition_image
            is ScreenCondition.Number -> R.drawable.ic_condition_number
            is ScreenCondition.Text -> R.drawable.ic_condition_text
            is TriggerCondition.OnBroadcastReceived -> R.drawable.ic_condition_broadcast_received
            is TriggerCondition.OnCounterCountReached -> R.drawable.ic_condition_counter_reached
            is TriggerCondition.OnTimerReached -> R.drawable.ic_condition_timer_reached
        }

    private fun String.getIntentActionDisplayName(): String {
        val lastDotIndex = lastIndexOf('.')

        return if (lastDotIndex != -1 && lastDotIndex != lastIndex) substring(lastDotIndex + 1)
        else this
    }

    private fun ComparisonOperation.getComparisonOperationDisplayName(): String =
        when (this) {
            GREATER -> context.getString(R.string.comparison_operator_greater)
            GREATER_OR_EQUALS -> context.getString(R.string.comparison_operator_greater_or_equals)
            EQUALS -> context.getString(R.string.comparison_operator_equals)
            LOWER_OR_EQUALS -> context.getString(R.string.comparison_operator_lower_or_equals)
            LOWER -> context.getString(R.string.comparison_operator_lower)
        }

    private fun Double.toDisplayConfidence(): Double =
        (this * 100).coerceIn(0.00, 100.00)

    private fun Int.toMinimumConfidence(): Double =
        100.00 - this

    private fun CounterOperationValue.toNaturalDisplayString(): String =
        when (this) {
            is CounterOperationValue.Counter -> counterName
            is CounterOperationValue.Number -> value.toNaturalDisplayString()
            is CounterOperationValue.Condition -> "?"
        }
}
