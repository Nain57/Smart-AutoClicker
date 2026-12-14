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
package com.buzbuz.smartautoclicker.core.processing.data.processor

import android.graphics.Bitmap

import com.buzbuz.smartautoclicker.core.detection.ImageDetector
import com.buzbuz.smartautoclicker.core.detection.NumberFormatType as DetectionNumberFormatType
import com.buzbuz.smartautoclicker.core.domain.model.condition.NumberFormatType as DomainNumberFormatType
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ConditionExpression
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.condition.toConditionExpression
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation
import com.buzbuz.smartautoclicker.core.processing.data.processor.state.ProcessingState
import com.buzbuz.smartautoclicker.core.processing.data.scaling.ScalingManager
import com.buzbuz.smartautoclicker.core.processing.data.scaling.ScreenConditionScalingInfo
import com.buzbuz.smartautoclicker.core.processing.domain.SmartProcessingListener
import com.buzbuz.smartautoclicker.core.processing.domain.model.ProcessedConditionResult

import kotlinx.coroutines.yield
import java.util.IdentityHashMap
import kotlin.math.abs


internal class ConditionsVerifier(
    private val state: ProcessingState,
    private val imageDetector: ImageDetector,
    private val scalingManager: ScalingManager,
    private val bitmapSupplier: suspend (String, Int, Int) -> Bitmap?,
    private val progressListener: SmartProcessingListener? = null,
) {

    /** List of results for the last call to verifyConditions. */
    private val verificationResults: ConditionsResults = ConditionsResults()

    /**
     * Set only during a [verifyConditions], it contains the system time at verification start.
     * This allows to use the same reference time for all conditions during the same verification loop.
     */
    private var currentVerificationTsMs: Long? = null

    /**
     * The expression of each event, keyed by the instance of its conditions list. Conditions can't change during
     * the detection, so they are parsed once instead of on every loop. An invalid expression is stored as null.
     */
    private val eventsExpressions: Map<List<Condition>, ConditionExpression?> =
        IdentityHashMap<List<Condition>, ConditionExpression?>().apply {
            state.getEvents().forEach { event -> put(event.conditions, event.conditions.toConditionExpression()) }
        }

    /**
     * Verify the expression formed by [conditions], from left to right.
     *
     * A condition that can't change the expression result anymore is not verified, and has no result. An invalid
     * expression is never fulfilled.
     */
    suspend fun verifyConditions(conditions: List<Condition>): ConditionsResults {
        verificationResults.reset()
        currentVerificationTsMs = System.currentTimeMillis()

        val expression =
            if (eventsExpressions.containsKey(conditions)) eventsExpressions[conditions]
            else conditions.toConditionExpression()
        val fulfilled = expression?.evaluate { condition ->
            val verificationResult = verifyCondition(condition)
            verificationResults.addResult(condition.id, verificationResult)
            yield()

            verificationResult.isFulfilled
        } ?: false

        verificationResults.setFulfilledState(fulfilled)
        return verificationResults
    }

    private suspend fun verifyCondition(condition: Condition): ProcessedConditionResult =
        when (condition) {
            is ScreenCondition.Color -> verifyColorCondition(condition)
            is ScreenCondition.Image -> verifyImageCondition(condition)
            is ScreenCondition.Text -> verifyTextCondition(condition)
            is ScreenCondition.Number -> verifyNumberCondition(condition)
            is TriggerCondition.OnBroadcastReceived -> verifyOnBroadcastReceived(condition)
            is TriggerCondition.OnCounterCountReached -> verifyOnCounterReached(condition)
            is TriggerCondition.OnTimerReached -> verifyOnTimerReached(condition)
        }

    private fun verifyOnBroadcastReceived(condition: TriggerCondition.OnBroadcastReceived): ProcessedConditionResult.Trigger =
        ProcessedConditionResult.Trigger(
            isFulfilled =
                if (condition.clearWhenVerified) state.consumeReceivedBroadcast(condition.id)
                else state.isBroadcastReceived(condition.id),
            condition = condition,
        )

    private fun verifyOnCounterReached(condition: TriggerCondition.OnCounterCountReached): ProcessedConditionResult.Trigger =
        ProcessedConditionResult.Trigger(
            isFulfilled = state.getCounterValue(condition.counterName)?.let { counterValue ->
                val operandValue = when (val operationValue = condition.counterValue) {
                    is CounterOperationValue.Counter -> state.getCounterValue(operationValue.counterName) ?: 0.0
                    is CounterOperationValue.Number -> operationValue.value
                    // Only supported by the ChangeCounter action
                    is CounterOperationValue.Condition -> return@let false
                }

                when (condition.comparisonOperation) {
                    ComparisonOperation.GREATER -> counterValue > operandValue
                    ComparisonOperation.GREATER_OR_EQUALS -> counterValue >= operandValue
                    ComparisonOperation.EQUALS -> abs(counterValue - operandValue) < DOUBLE_EQUALS_EPSILON
                    ComparisonOperation.LOWER_OR_EQUALS -> counterValue <= operandValue
                    ComparisonOperation.LOWER -> counterValue < operandValue
                }
            } ?: false,
            condition = condition,
        )

    private fun verifyOnTimerReached(condition: TriggerCondition.OnTimerReached): ProcessedConditionResult.Trigger {
        val currentTsMs = currentVerificationTsMs
        val timerEndMs = state.getTimerEndMs(condition.id)

        val isFulfilled = when {
            currentTsMs == null || timerEndMs == null -> false
            currentTsMs > timerEndMs -> {
                if (condition.restartWhenReached) state.setTimerStartToNow(condition)
                else state.setTimerToDisabled(condition.id)

                true
            }
            else -> false
        }

        return ProcessedConditionResult.Trigger(
            isFulfilled = isFulfilled,
            condition = condition,
        )
    }

    private fun verifyColorCondition(condition: ScreenCondition.Color): ProcessedConditionResult.Screen {
        progressListener?.onScreenConditionProcessingStarted()

        val conditionScalingInfo = scalingManager
            .getScreenConditionScalingInfo(condition) as? ScreenConditionScalingInfo.Color
            ?: return condition.toInvalidConditionResult()

        val detectionResult = imageDetector.detectColor(
            conditionColor = condition.color,
            detectionArea = conditionScalingInfo.detectionArea,
            threshold = condition.threshold,
        )

        val result = ProcessedConditionResult.Screen(
            isFulfilled = detectionResult.isDetected == condition.shouldBeDetected,
            haveBeenDetected = detectionResult.isDetected,
            condition = condition,
            confidenceRate = detectionResult.confidenceRate,
            position = scalingManager.scaleUpDetectionResult(detectionResult.position),
            size = scalingManager.scaleUpDetectionResult(detectionResult.size),
        )

        progressListener?.onScreenConditionProcessingCompleted(result)
        return result
    }

    private suspend fun verifyImageCondition(condition: ScreenCondition.Image): ProcessedConditionResult.Screen {
        progressListener?.onScreenConditionProcessingStarted()

        val conditionScalingInfo = scalingManager
            .getScreenConditionScalingInfo(condition) as? ScreenConditionScalingInfo.Image
            ?: return condition.toInvalidConditionResult()

        val bitmap = bitmapSupplier(
            condition.path,
            conditionScalingInfo.imageArea.width(),
            conditionScalingInfo.imageArea.height(),
        )

        val result = bitmap?.let { conditionBitmap ->
            val detectionResult = imageDetector.detectImage(
                conditionBitmap = conditionBitmap,
                conditionWidth = conditionScalingInfo.imageArea.width(),
                conditionHeight = conditionScalingInfo.imageArea.height(),
                detectionArea = conditionScalingInfo.detectionArea,
                threshold = condition.threshold,
            )

            ProcessedConditionResult.Screen(
                isFulfilled = detectionResult.isDetected == condition.shouldBeDetected,
                haveBeenDetected = detectionResult.isDetected,
                condition = condition,
                position = scalingManager.scaleUpDetectionResult(detectionResult.position),
                confidenceRate = detectionResult.confidenceRate,
                size = scalingManager.scaleUpDetectionResult(detectionResult.size),
            )
        } ?: condition.toInvalidConditionResult()

        progressListener?.onScreenConditionProcessingCompleted(result)
        return result
    }

    private fun verifyNumberCondition(condition: ScreenCondition.Number): ProcessedConditionResult.Screen {
        progressListener?.onScreenConditionProcessingStarted()

        val conditionScalingInfo = scalingManager
            .getScreenConditionScalingInfo(condition) as? ScreenConditionScalingInfo.Number
            ?: return condition.toInvalidConditionResult()

        // Evaluated before the detection: with shouldBeDetected false, an invalid operand must not be fulfilled
        // when no number is displayed.
        val operandValue = when (val operationValue = condition.counterValue) {
            is CounterOperationValue.Counter -> state.getCounterValue(operationValue.counterName) ?: 0.0
            is CounterOperationValue.Number -> operationValue.value
            // Only supported by the ChangeCounter action
            is CounterOperationValue.Condition -> {
                val invalidResult = condition.toInvalidConditionResult()
                progressListener?.onScreenConditionProcessingCompleted(invalidResult)
                return invalidResult
            }
        }

        val detectionResult = imageDetector.detectNumber(
            detectionArea = conditionScalingInfo.detectionArea,
            threshold = condition.threshold,
            numberFormatType = condition.numberFormatType.toDetectionNumberFormatType(),
        )

        val numberDetected: Double? = detectionResult.numberDetected?.takeIf { detectionResult.isDetected }
        val result =
            if (numberDetected == null) condition.toInvalidConditionResult()
                .copy(isFulfilled = !condition.shouldBeDetected)
            else {
                val comparisonResult = when (condition.comparisonOperation) {
                    ComparisonOperation.GREATER -> numberDetected > operandValue
                    ComparisonOperation.GREATER_OR_EQUALS -> numberDetected >= operandValue
                    ComparisonOperation.EQUALS -> abs(numberDetected - operandValue) < DOUBLE_EQUALS_EPSILON
                    ComparisonOperation.LOWER_OR_EQUALS -> numberDetected <= operandValue
                    ComparisonOperation.LOWER -> numberDetected < operandValue
                }

                ProcessedConditionResult.Screen(
                    isFulfilled = comparisonResult == condition.shouldBeDetected,
                    haveBeenDetected = true,
                    condition = condition,
                    position = scalingManager.scaleUpDetectionResult(detectionResult.position),
                    confidenceRate = detectionResult.confidenceRate,
                    size = scalingManager.scaleUpDetectionResult(detectionResult.size),
                )
            }

        progressListener?.onScreenConditionProcessingCompleted(result)
        return result
    }

    private fun verifyTextCondition(condition: ScreenCondition.Text): ProcessedConditionResult.Screen {
        progressListener?.onScreenConditionProcessingStarted()

        val conditionScalingInfo = scalingManager
            .getScreenConditionScalingInfo(condition) as? ScreenConditionScalingInfo.Text
            ?: return condition.toInvalidConditionResult()

        val detectionResult = imageDetector.detectText(
            conditionText = condition.text,
            recognitionModelId = condition.alphabet.name,
            detectionArea = conditionScalingInfo.detectionArea,
            threshold = condition.threshold,
        )

        val result = ProcessedConditionResult.Screen(
            isFulfilled = detectionResult.isDetected == condition.shouldBeDetected,
            haveBeenDetected = detectionResult.isDetected,
            condition = condition,
            position = scalingManager.scaleUpDetectionResult(detectionResult.position),
            confidenceRate = detectionResult.confidenceRate,
            size = scalingManager.scaleUpDetectionResult(detectionResult.size),
        )

        progressListener?.onScreenConditionProcessingCompleted(result)
        return result
    }

    private fun ScreenCondition.toInvalidConditionResult(): ProcessedConditionResult.Screen =
        ProcessedConditionResult.Screen(
            isFulfilled = false,
            haveBeenDetected = false,
            condition = this,
            confidenceRate = 0.0,
            position = null,
            size = null,
        )
}

private fun DomainNumberFormatType.toDetectionNumberFormatType(): DetectionNumberFormatType =
    when (this) {
        DomainNumberFormatType.AUTO -> DetectionNumberFormatType.AUTO
        DomainNumberFormatType.DOT_DECIMAL -> DetectionNumberFormatType.DOT_DECIMAL
        DomainNumberFormatType.COMMA_DECIMAL -> DetectionNumberFormatType.COMMA_DECIMAL
    }

private const val DOUBLE_EQUALS_EPSILON = 1e-9
