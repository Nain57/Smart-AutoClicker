/*
 * Copyright (C) 2024 Kevin Buzeau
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

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.annotation.VisibleForTesting

import com.buzbuz.smartautoclicker.core.common.actions.AndroidActionExecutor
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyRepository
import com.buzbuz.smartautoclicker.core.detection.ImageDetector
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFingerMotion.Release.Hold
import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventExecutionFlow
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.core.processing.data.processor.actions.ActionExecutor
import com.buzbuz.smartautoclicker.core.processing.data.processor.state.ProcessingState
import com.buzbuz.smartautoclicker.core.processing.data.scaling.ScalingManager
import com.buzbuz.smartautoclicker.core.processing.domain.HoldReleaseReason
import com.buzbuz.smartautoclicker.core.processing.domain.SmartProcessingListener

import kotlinx.coroutines.yield

/**
 * Process a screen image and tries to detect the list of [Event] on it.
 *
 * @param imageDetector the detector for images.
 * @param randomize true to randomize the actions values a bit to avoid being taken for a bot.
 * @param eventGroups the list of scenario events to be detected.
 * @param bitmapSupplier provides the conditions bitmaps.
 * @param androidExecutor execute the actions requiring an interaction with Android.
 * @param thirdPartyRepository provides the access to the third party apps.
 * @param currentTimeMs provides the current time in milliseconds, used to time the gestures holds.
 * @param onStopRequested called when an end condition of the scenario have been reached or all events are disabled.
 * @param progressListener the object to notify for detection progress. Can be null if not required.
 * @param processingState handle the processing state of the scenario.
 * @param conditionsVerifier check conditions and tell if they are fulfilled.
 * @param actionExecutor execute the detected event actions.
 */
internal class ScenarioProcessor(
    private val processingTag: String,
    private val imageDetector: ImageDetector,
    scalingManager: ScalingManager,
    randomize: Boolean,
    eventGroups: List<EventGroup>,
    counters: List<Counter>,
    androidExecutor: AndroidActionExecutor,
    thirdPartyRepository: ThirdPartyRepository,
    unblockWorkaroundEnabled: Boolean = false,
    currentTimeMs: () -> Long = System::currentTimeMillis,
    private val bitmapSupplier: suspend (String, Int, Int) -> Bitmap?,
    private val onStopRequested: () -> Unit,
    private val progressListener: SmartProcessingListener?,
    @get:VisibleForTesting internal val processingState: ProcessingState = ProcessingState(
        eventGroups = eventGroups,
        counters = counters,
        thirdPartyRepository = thirdPartyRepository,
        progressListener = progressListener,
    ),
    private val conditionsVerifier: ConditionsVerifier = ConditionsVerifier(
        state = processingState,
        imageDetector = imageDetector,
        scalingManager = scalingManager,
        bitmapSupplier = bitmapSupplier,
        progressListener = progressListener,
    ),
    private val actionExecutor: ActionExecutor = ActionExecutor(
        androidExecutor = androidExecutor,
        processingState = processingState,
        thirdPartyRepository = thirdPartyRepository,
        randomize = randomize,
        unblockWorkaroundEnabled = unblockWorkaroundEnabled,
        currentTimeMs = currentTimeMs,
    ),
) {

    /** The last held event notified to the [progressListener]. */
    private var notifiedHeldEvent: Event? = null

    fun onScenarioStart(context: Context) {
        processingState.onProcessingStarted(context)
    }

    suspend fun onScreenRotation() {
        releaseHeldEvent(HoldReleaseReason.ScreenRotation)
    }

    suspend fun onScenarioEnd() {
        releaseHeldEvent(HoldReleaseReason.ScenarioStopped)
        processingState.onProcessingStopped()
    }

    /**
     * Find an event with the conditions fulfilled on the current image.
     *
     * @param screenFrame the bitmap containing the current screen display.
     *
     * @return the first Event with all conditions fulfilled, or null if none has been found.
     */
    suspend fun process(screenFrame: Bitmap) {
        // No more events enabled, there is nothing more to do. Stop the detection.
        if (processingState.areAllEventsDisabled()) {
            onStopRequested()
            return
        }

        // If there is a held event that has been disabled, release the held finger. Otherwise, verify the user didn't
        // lift it by touching the screen: the system already released it, only its cooldown remains to be started.
        // Finally, release it if it was held for a duration that has elapsed.
        val heldEvent = actionExecutor.getHeldEvent()
        if (heldEvent != null) {
            if (!processingState.isEventEnabled(heldEvent)) {
                Log.d(TAG, "Held event ${heldEvent.name} is disabled, releasing it")
                releaseHeldEvent(HoldReleaseReason.EventDisabled, cooldown = false)
            } else if (!actionExecutor.checkHeldFinger()) {
                onHeldEventInterrupted(heldEvent)
            } else {
                releaseHeldEventIfDurationElapsed()
            }
        }
        notifyHeldEventChangeIfNeeded(actionExecutor.getHeldEvent(), HoldReleaseReason.Interrupted)

        // Handle the image detection
        if (!processingState.areAllEventsDisabled()) {
            progressListener?.onEventsListProcessingStarted()

            // Set the current screen image
            imageDetector.setScreenBitmap(screenFrame, processingTag)
            processEvents(screenFrame)

            progressListener?.onEventsProcessingCompleted()
        }

        // Loop is completed
        actionExecutor.onScenarioLoopFinished()

        return
    }

    private suspend fun processEvents(screenFrame: Bitmap) {
        try {
            // First, if there is a screen event that keep a gesture held, verify it
            actionExecutor.getHeldEvent()?.let { heldEvent ->
                releaseHeldEventIfUnfulfilled(heldEvent)
            }

            // Check all events. They are ordered by group, so a group skipped by a BREAK_GROUP event is contiguous.
            var skippedGroupId: Identifier? = null
            for (event in processingState.getEvents()) {
                // A previous event of this group requested to skip the rest of it
                if (event.groupId == skippedGroupId) continue
                // No conditions ? This should not happen, skip this event
                if (event.conditions.isEmpty()) continue
                // Enabled state of the event might have changed during the loop
                if (!processingState.isEventEnabled(event)) continue
                // Event has a gesture currently held, skip interpretation
                if (actionExecutor.isEventHeld(event)) continue
                // Event is under cooldown, skip it
                if (processingState.isCooldownRunning(event)) continue

                val results = verifyConditions(event)
                if (results.fulfilled == true) {
                    executeEventActions(event, results)
                    when (event.executionFlow) {
                        EventExecutionFlow.BREAK_FRAME -> break
                        EventExecutionFlow.BREAK_GROUP -> skippedGroupId = event.groupId
                        EventExecutionFlow.CONTINUE -> Unit
                    }
                }

                // Stop processing if requested
                yield()
            }
        } finally {
            // We are done processing this frame, release it
            imageDetector.releaseScreenBitmap(screenFrame)
        }
    }

    private suspend fun verifyConditions(event: Event): ConditionsResults {
        progressListener?.onEventProcessingStarted(event)
        val results = conditionsVerifier.verifyConditions(event.conditions)
        progressListener?.onEventProcessingCompleted(
            event = event,
            fulfilled = results.fulfilled == true,
            results = results.getAllConditionsResults()
        )

        return results
    }

    /**
     * Execute the actions of a fulfilled event.
     *
     * A gesture of the event holding a finger takes the hold over from the previously held event, if any. For an event
     * left holding a finger, cooldown starts only once the finger is released.
     *
     * A finger held until the end of the actions is released once they are all executed, and a finger held for a
     * duration is released as soon as it has elapsed, even in the middle of the actions.
     */
    private suspend fun executeEventActions(event: Event, results: ConditionsResults) {
        // The user may have touched the screen while this frame was detected
        actionExecutor.getHeldEvent()?.let { heldEvent ->
            if (!actionExecutor.checkHeldFinger()) onHeldEventInterrupted(heldEvent)
        }

        val previousHeldEvent = actionExecutor.getHeldEvent()
        var isPreviousHoldReleased = false
        val executionStartTimeMs = System.currentTimeMillis()

        // The system may have dropped the held pointer since the last notification: notify it before this event
        // holds again, or a new hold by the same event would be seen as the continuation of the lost one.
        notifyHeldEventChangeIfNeeded(previousHeldEvent, HoldReleaseReason.Interrupted)

        actionExecutor.executeActions(
            event = event,
            results = results,
            onHoldDurationElapsed = {
                // Released while still held: its cooldown is started by the release, not by the loss of its hold
                if (previousHeldEvent != null && actionExecutor.isEventHeld(previousHeldEvent)) {
                    isPreviousHoldReleased = true
                }
                releaseHeldEventIfDurationElapsed()
            },
        )
        progressListener?.onEventActionsExecuted(
            event = event,
            results = results.getAllConditionsResults(),
        )

        // The previously held event lost its hold to this one, its cooldown started with the execution
        val heldEvent = actionExecutor.getHeldEvent()
        if (previousHeldEvent != null && !isPreviousHoldReleased && heldEvent?.id != previousHeldEvent.id) {
            startHeldEventCooldown(previousHeldEvent, executionStartTimeMs)
        }

        // New held pointer, delay cooldown to release time (no cooldown on trigger)
        notifyHeldEventChangeIfNeeded(heldEvent, HoldReleaseReason.OtherEvent)

        if (actionExecutor.getHeldGesture()?.hold == Hold.UntilActionsEnd) {
            Log.d(TAG, "Held event ${heldEvent?.name} actions are completed, releasing it")
            releaseHeldEvent(HoldReleaseReason.ActionsCompleted)
        }

        if (heldEvent?.id != previousHeldEvent?.id && heldEvent?.id == event.id) return
        startHeldEventCooldown(event)
    }

    /** Release the held event if it is held for a duration that has elapsed. */
    private suspend fun releaseHeldEventIfDurationElapsed() {
        if (!actionExecutor.isHeldDurationElapsed()) return

        // The hold may have started during the actions being executed, and not have been notified yet
        val heldEvent = actionExecutor.getHeldEvent()
        notifyHeldEventChangeIfNeeded(heldEvent, HoldReleaseReason.OtherEvent)

        Log.d(TAG, "Held event ${heldEvent?.name} hold duration has elapsed, releasing it")
        releaseHeldEvent(HoldReleaseReason.DurationElapsed)
    }

    /** Release the held event if it is held until unfulfilled, and its conditions are no longer fulfilled. */
    private suspend fun releaseHeldEventIfUnfulfilled(heldEvent: Event) {
        if (actionExecutor.getHeldGesture()?.hold != Hold.UntilUnfulfilled) return

        progressListener?.onEventProcessingStarted(heldEvent)
        val results = conditionsVerifier.verifyConditions(heldEvent.conditions)
        progressListener?.onEventProcessingCompleted(
            event = heldEvent,
            fulfilled = results.fulfilled == true,
            results = results.getAllConditionsResults(),
            isHeld = true,
        )

        if (results.fulfilled != true) {
            Log.d(TAG, "Held event ${heldEvent.name} is unfulfilled, releasing it; results=$results")
            releaseHeldEvent(HoldReleaseReason.Unfulfilled)
        }
    }

    private suspend fun releaseHeldEvent(reason: HoldReleaseReason, cooldown: Boolean = true) {
        val heldEvent = actionExecutor.getHeldEvent() ?: return
        if (!actionExecutor.releaseHeldFinger()) {
            if (cooldown) onHeldEventInterrupted(heldEvent)
            notifyHeldEventChangeIfNeeded(null, HoldReleaseReason.Interrupted)
            return
        }

        if (cooldown) startHeldEventCooldown(heldEvent)
        notifyHeldEventChangeIfNeeded(null, reason)
    }

    /** Cooldown of an event holding a finger starts once it is released. */
    private fun startHeldEventCooldown(heldEvent: Event, startTimeMs: Long = System.currentTimeMillis()) {
        processingState.startCooldownIfNeeded(heldEvent, startTimeMs)
    }

    /**
     * The finger of the held event has been lifted by a user touch. The system is still processing that release, and
     * a gesture dispatched right away can be ignored: the event is put under a minimum cooldown, even a trigger one.
     */
    private fun onHeldEventInterrupted(heldEvent: Event) {
        Log.d(TAG, "Held event ${heldEvent.name} finger has been lifted by the user")
        processingState.startCooldownIfNeeded(
            event = heldEvent,
            startTimeMs = System.currentTimeMillis(),
            minDurationMs = INTERRUPTED_HOLD_COOLDOWN_MS,
        )
    }

    /**
     * Notify the held event to the [progressListener] if it has changed since the last notification.
     * @param releaseReason the reason of the release of the previously notified held event, if any.
     */
    private fun notifyHeldEventChangeIfNeeded(heldEvent: Event?, releaseReason: HoldReleaseReason) {
        if (heldEvent?.id == notifiedHeldEvent?.id) return

        notifiedHeldEvent?.let { previousHeldEvent ->
            progressListener?.onHeldEventReleased(previousHeldEvent, releaseReason)
        }
        notifiedHeldEvent = heldEvent
        progressListener?.onHeldEventChanged(heldEvent)
    }
}

/** Minimum cooldown of an event whose held finger has been lifted by the user. */
@VisibleForTesting
internal const val INTERRUPTED_HOLD_COOLDOWN_MS = 1_000L

private const val TAG = "ScenarioProcessor"
