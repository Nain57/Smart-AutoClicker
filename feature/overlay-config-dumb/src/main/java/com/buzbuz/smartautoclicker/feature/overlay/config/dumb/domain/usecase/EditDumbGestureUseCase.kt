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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.usecase

import android.graphics.Point
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbGestureFinger
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbGestureFingerMotion
import com.buzbuz.smartautoclicker.core.ui.model.RecordedGestureFinger
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.DumbEditionRepository

import javax.inject.Inject

/**
 * The edition of the fingers and motions of a dumb gesture, shared by the gesture configuration dialog and editor.
 * Each operation returns the edited gesture, or the same gesture if it doesn't apply.
 */
class EditDumbGestureUseCase @Inject constructor(
    private val dumbEditionRepository: DumbEditionRepository,
) {

    /** @return [gesture] with a new finger at the end, unless it has the maximum finger count already. */
    fun addFinger(gesture: DumbAction.DumbGesture): DumbAction.DumbGesture {
        if (gesture.fingers.size >= DumbAction.DumbGesture.GESTURE_MAXIMUM_FINGER_COUNT) return gesture
        return gesture.copy(
            fingers = gesture.fingers + dumbEditionRepository.dumbActionBuilder.createNewDumbGestureFinger(),
        )
    }

    /** @return [gesture] without the finger at [fingerIndex]. A gesture always keeps at least one finger. */
    fun deleteFinger(gesture: DumbAction.DumbGesture, fingerIndex: Int): DumbAction.DumbGesture {
        if (gesture.fingers.size <= 1 || fingerIndex !in gesture.fingers.indices) return gesture
        return gesture.copy(fingers = gesture.fingers.filterIndexed { index, _ -> index != fingerIndex })
    }

    fun setFingerStartTime(gesture: DumbAction.DumbGesture, fingerIndex: Int, startTimeMs: Long): DumbAction.DumbGesture =
        updateFinger(gesture, fingerIndex) { finger -> finger.copy(startTimeMs = startTimeMs) }

    /** @return [gesture] with the motions of the finger at [fingerIndex] replaced by the [recordedFinger] ones. */
    fun setFingerMotions(
        gesture: DumbAction.DumbGesture,
        fingerIndex: Int,
        recordedFinger: RecordedGestureFinger,
    ): DumbAction.DumbGesture =
        updateFinger(gesture, fingerIndex) { finger ->
            finger.copy(motions = dumbEditionRepository.dumbActionBuilder.createNewDumbGestureMotionsFrom(recordedFinger))
        }

    /** @return [gesture] with a new move added just before the release of the finger, and the id of that move. */
    fun addMove(gesture: DumbAction.DumbGesture, fingerIndex: Int): Pair<DumbAction.DumbGesture, Identifier> {
        val move = dumbEditionRepository.dumbActionBuilder.createNewDumbGestureMotionMove()
        return insertBeforeRelease(gesture, fingerIndex, move) to move.id
    }

    /**
     * @return [gesture] with a new wait added just before the release of the finger, and the id of that wait. Null
     * before Android O, as holding a finger still requires stroke continuation.
     */
    fun addWait(gesture: DumbAction.DumbGesture, fingerIndex: Int): Pair<DumbAction.DumbGesture, Identifier>? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null

        val wait = dumbEditionRepository.dumbActionBuilder.createNewDumbGestureMotionWait()
        return insertBeforeRelease(gesture, fingerIndex, wait) to wait.id
    }

    /**
     * @return [gesture] with the motion [motionId] swapped with its neighbour at [offset]. The press and the release
     * always stay at both ends of the finger.
     */
    fun moveMotion(
        gesture: DumbAction.DumbGesture,
        fingerIndex: Int,
        motionId: Identifier,
        offset: Int,
    ): DumbAction.DumbGesture =
        updateFinger(gesture, fingerIndex) { finger ->
            val motionIndex = finger.motions.indexOfFirst { it.id == motionId }
            val targetIndex = motionIndex + offset
            if (motionIndex == -1 || !finger.canSwap(motionIndex, targetIndex)) return@updateFinger finger

            finger.copy(
                motions = finger.motions.toMutableList().apply {
                    this[motionIndex] = this[targetIndex].also { this[targetIndex] = this[motionIndex] }
                },
            )
        }

    /** @return [gesture] without the motion [motionId]. The press and the release can't be deleted. */
    fun deleteMotion(gesture: DumbAction.DumbGesture, fingerIndex: Int, motionId: Identifier): DumbAction.DumbGesture =
        updateFinger(gesture, fingerIndex) { finger ->
            finger.copy(
                motions = finger.motions.filterNot { motion ->
                    motion.id == motionId &&
                            motion !is DumbGestureFingerMotion.Press &&
                            motion !is DumbGestureFingerMotion.Release
                },
            )
        }

    /** @return [gesture] with the position of the press or move [motionId] replaced by [transform]. */
    fun updateMotionPosition(
        gesture: DumbAction.DumbGesture,
        fingerIndex: Int,
        motionId: Identifier,
        transform: (Point) -> Point,
    ): DumbAction.DumbGesture =
        updateMotion(gesture, fingerIndex, motionId) { motion ->
            when (motion) {
                is DumbGestureFingerMotion.Press -> motion.copy(position = transform(motion.position))
                is DumbGestureFingerMotion.Move -> motion.copy(position = transform(motion.position))
                else -> motion
            }
        }

    /** @return [gesture] with the motion [motionId] of the finger at [fingerIndex] replaced by [transform]. */
    fun updateMotion(
        gesture: DumbAction.DumbGesture,
        fingerIndex: Int,
        motionId: Identifier,
        transform: (DumbGestureFingerMotion) -> DumbGestureFingerMotion,
    ): DumbAction.DumbGesture =
        updateFinger(gesture, fingerIndex) { finger ->
            finger.copy(motions = finger.motions.map { motion -> if (motion.id == motionId) transform(motion) else motion })
        }

    private fun updateFinger(
        gesture: DumbAction.DumbGesture,
        fingerIndex: Int,
        transform: (DumbGestureFinger) -> DumbGestureFinger,
    ): DumbAction.DumbGesture {
        val finger = gesture.fingers.getOrNull(fingerIndex) ?: return gesture
        return gesture.copy(
            fingers = gesture.fingers.toMutableList().apply { set(fingerIndex, transform(finger)) },
        )
    }

    private fun insertBeforeRelease(
        gesture: DumbAction.DumbGesture,
        fingerIndex: Int,
        motion: DumbGestureFingerMotion,
    ): DumbAction.DumbGesture =
        updateFinger(gesture, fingerIndex) { finger ->
            val releaseIndex = finger.motions.indexOfLast { it is DumbGestureFingerMotion.Release }
            val insertIndex = if (releaseIndex == -1) finger.motions.size else releaseIndex
            finger.copy(motions = finger.motions.toMutableList().apply { add(insertIndex, motion) })
        }
}

/** True if the motions at both indexes can be swapped, keeping the press first and the release last. */
internal fun DumbGestureFinger.canSwap(fromIndex: Int, toIndex: Int): Boolean {
    if (fromIndex !in motions.indices || toIndex !in motions.indices) return false
    return listOf(motions[fromIndex], motions[toIndex]).none { motion ->
        motion is DumbGestureFingerMotion.Press || motion is DumbGestureFingerMotion.Release
    }
}
