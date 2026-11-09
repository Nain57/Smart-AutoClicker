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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action

import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.Gesture
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFinger
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFingerMotion
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository

import javax.inject.Inject

/**
 * The edition of the fingers and motions of a gesture, shared by the gesture configuration dialog and editor.
 * Each operation returns the edited gesture, or the same gesture if it doesn't apply.
 */
class EditGestureUseCase @Inject constructor(
    private val editionRepository: EditionRepository,
) {

    /** @return [gesture] with a new finger at the end, unless it has the maximum finger count already. */
    fun addFinger(gesture: Gesture): Gesture {
        if (gesture.fingers.size >= Gesture.GESTURE_MAXIMUM_FINGER_COUNT) return gesture
        return gesture.copy(fingers = gesture.fingers + editionRepository.editedItemsBuilder.createNewGestureFinger())
    }

    /** @return [gesture] without the finger at [fingerIndex]. A gesture always keeps at least one finger. */
    fun deleteFinger(gesture: Gesture, fingerIndex: Int): Gesture {
        if (gesture.fingers.size <= 1 || fingerIndex !in gesture.fingers.indices) return gesture
        return gesture.copy(fingers = gesture.fingers.filterIndexed { index, _ -> index != fingerIndex })
    }

    fun setFingerStartTime(gesture: Gesture, fingerIndex: Int, startTimeMs: Long): Gesture =
        updateFinger(gesture, fingerIndex) { finger -> finger.copy(startTimeMs = startTimeMs) }

    /** @return [gesture] with a new move added just before the release of the finger, and the id of that move. */
    fun addMove(gesture: Gesture, fingerIndex: Int): Pair<Gesture, Identifier> {
        val move = editionRepository.editedItemsBuilder.createNewGestureMotionMove()
        return insertBeforeRelease(gesture, fingerIndex, move) to move.id
    }

    /**
     * @return [gesture] with a new wait added just before the release of the finger, and the id of that wait. Null
     * before Android O, as holding a finger still requires stroke continuation.
     */
    fun addWait(gesture: Gesture, fingerIndex: Int): Pair<Gesture, Identifier>? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null

        val wait = editionRepository.editedItemsBuilder.createNewGestureMotionWait()
        return insertBeforeRelease(gesture, fingerIndex, wait) to wait.id
    }

    /**
     * @return [gesture] with the motion [motionId] swapped with its neighbour at [offset]. The press and the release
     * always stay at both ends of the finger.
     */
    fun moveMotion(gesture: Gesture, fingerIndex: Int, motionId: Identifier, offset: Int): Gesture =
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
    fun deleteMotion(gesture: Gesture, fingerIndex: Int, motionId: Identifier): Gesture =
        updateFinger(gesture, fingerIndex) { finger ->
            finger.copy(
                motions = finger.motions.filterNot { motion ->
                    motion.id == motionId && motion !is GestureFingerMotion.Press && motion !is GestureFingerMotion.Release
                },
            )
        }

    /** @return [gesture] with the motion [motionId] of the finger at [fingerIndex] replaced by [transform]. */
    fun updateMotion(
        gesture: Gesture,
        fingerIndex: Int,
        motionId: Identifier,
        transform: (GestureFingerMotion) -> GestureFingerMotion,
    ): Gesture =
        updateFinger(gesture, fingerIndex) { finger ->
            finger.copy(motions = finger.motions.map { motion -> if (motion.id == motionId) transform(motion) else motion })
        }

    /** @return [gesture] with the finger at [fingerIndex] replaced by [transform]. */
    fun updateFinger(gesture: Gesture, fingerIndex: Int, transform: (GestureFinger) -> GestureFinger): Gesture {
        val finger = gesture.fingers.getOrNull(fingerIndex) ?: return gesture
        return gesture.copy(
            fingers = gesture.fingers.toMutableList().apply { set(fingerIndex, transform(finger)) },
        )
    }

    private fun insertBeforeRelease(gesture: Gesture, fingerIndex: Int, motion: GestureFingerMotion): Gesture =
        updateFinger(gesture, fingerIndex) { finger ->
            val releaseIndex = finger.motions.indexOfLast { it is GestureFingerMotion.Release }
            val insertIndex = if (releaseIndex == -1) finger.motions.size else releaseIndex
            finger.copy(motions = finger.motions.toMutableList().apply { add(insertIndex, motion) })
        }
}

/** True if the motions at both indexes can be swapped, keeping the press first and the release last. */
internal fun GestureFinger.canSwap(fromIndex: Int, toIndex: Int): Boolean {
    if (fromIndex !in motions.indices || toIndex !in motions.indices) return false
    return listOf(motions[fromIndex], motions[toIndex]).none { motion ->
        motion is GestureFingerMotion.Press || motion is GestureFingerMotion.Release
    }
}
