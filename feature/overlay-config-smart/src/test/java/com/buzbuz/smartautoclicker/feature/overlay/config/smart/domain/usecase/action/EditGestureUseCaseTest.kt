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
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditedItemsBuilder
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository

import io.mockk.every
import io.mockk.mockk

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class EditGestureUseCaseTest {

    private val mockEditionRepository: EditionRepository = mockk()
    private val mockEditedItemsBuilder: EditedItemsBuilder = mockk()

    private lateinit var useCase: EditGestureUseCase

    @Before
    fun setUp() {
        every { mockEditionRepository.editedItemsBuilder } returns mockEditedItemsBuilder
        every { mockEditedItemsBuilder.createNewGestureFinger() } returns finger(id = 50L)
        every { mockEditedItemsBuilder.createNewGestureMotionMove() } returns move(id = 60L)
        every { mockEditedItemsBuilder.createNewGestureMotionWait() } returns wait(id = 70L)

        useCase = EditGestureUseCase(mockEditionRepository)
    }

    @Test
    fun `finger is added at the end`() {
        val result = useCase.addFinger(gesture(finger(id = 1L)))

        assertEquals(listOf(1L, 50L), result.fingers.map { it.id.databaseId })
    }

    @Test
    fun `finger is not added over the maximum finger count`() {
        val gesture = gesture(*Array(Gesture.GESTURE_MAXIMUM_FINGER_COUNT) { finger(id = it + 1L) })

        assertSame(gesture, useCase.addFinger(gesture))
    }

    @Test
    fun `finger is deleted`() {
        val result = useCase.deleteFinger(gesture(finger(id = 1L), finger(id = 2L), finger(id = 3L)), fingerIndex = 1)

        assertEquals(listOf(1L, 3L), result.fingers.map { it.id.databaseId })
    }

    @Test
    fun `last finger is never deleted`() {
        val gesture = gesture(finger(id = 1L))

        assertSame(gesture, useCase.deleteFinger(gesture, fingerIndex = 0))
    }

    @Test
    fun `finger start time is updated`() {
        val result = useCase.setFingerStartTime(gesture(finger(id = 1L), finger(id = 2L)), fingerIndex = 1, 250L)

        assertEquals(listOf(0L, 250L), result.fingers.map { it.startTimeMs })
    }

    @Test
    fun `invalid finger index is ignored`() {
        val gesture = gesture(finger(id = 1L))

        assertSame(gesture, useCase.setFingerStartTime(gesture, fingerIndex = 3, 250L))
    }

    @Test
    fun `move is added before the release`() {
        val (result, moveId) = useCase.addMove(gesture(finger(id = 1L)), fingerIndex = 0)

        assertEquals(Identifier(id = 60L), moveId)
        assertEquals(listOf(PRESS_ID, 60L, RELEASE_ID), result.motionIds())
    }

    @Test
    fun `wait is added before the release`() {
        val (result, waitId) = checkNotNull(useCase.addWait(gesture(finger(id = 1L)), fingerIndex = 0))

        assertEquals(Identifier(id = 70L), waitId)
        assertEquals(listOf(PRESS_ID, 70L, RELEASE_ID), result.motionIds())
    }

    @Test
    @Config(sdk = [Build.VERSION_CODES.N])
    fun `wait is not added before Android O`() {
        assertNull(useCase.addWait(gesture(finger(id = 1L)), fingerIndex = 0))
    }

    @Test
    fun `motion is moved down`() {
        val gesture = gesture(finger(id = 1L, move(id = 10L), move(id = 11L)))

        val result = useCase.moveMotion(gesture, fingerIndex = 0, Identifier(id = 10L), offset = 1)

        assertEquals(listOf(PRESS_ID, 11L, 10L, RELEASE_ID), result.motionIds())
    }

    @Test
    fun `motion is moved up`() {
        val gesture = gesture(finger(id = 1L, move(id = 10L), move(id = 11L)))

        val result = useCase.moveMotion(gesture, fingerIndex = 0, Identifier(id = 11L), offset = -1)

        assertEquals(listOf(PRESS_ID, 11L, 10L, RELEASE_ID), result.motionIds())
    }

    @Test
    fun `motion is never moved over the press or the release`() {
        val gesture = gesture(finger(id = 1L, move(id = 10L)))

        assertEquals(gesture, useCase.moveMotion(gesture, fingerIndex = 0, Identifier(id = 10L), offset = -1))
        assertEquals(gesture, useCase.moveMotion(gesture, fingerIndex = 0, Identifier(id = 10L), offset = 1))
        assertEquals(gesture, useCase.moveMotion(gesture, fingerIndex = 0, Identifier(id = PRESS_ID), offset = 1))
    }

    @Test
    fun `motion is deleted`() {
        val gesture = gesture(finger(id = 1L, move(id = 10L), move(id = 11L)))

        val result = useCase.deleteMotion(gesture, fingerIndex = 0, Identifier(id = 10L))

        assertEquals(listOf(PRESS_ID, 11L, RELEASE_ID), result.motionIds())
    }

    @Test
    fun `press and release are never deleted`() {
        val gesture = gesture(finger(id = 1L))

        assertEquals(gesture, useCase.deleteMotion(gesture, fingerIndex = 0, Identifier(id = PRESS_ID)))
        assertEquals(gesture, useCase.deleteMotion(gesture, fingerIndex = 0, Identifier(id = RELEASE_ID)))
    }

    @Test
    fun `motion is updated in the selected finger only`() {
        val gesture = gesture(finger(id = 1L, move(id = 10L)), finger(id = 2L, move(id = 10L)))

        val result = useCase.updateMotion(gesture, fingerIndex = 1, Identifier(id = 10L)) { motion ->
            (motion as GestureFingerMotion.Move).copy(durationMs = 999L)
        }

        assertEquals(DURATION_MS, (result.fingers[0].motions[1] as GestureFingerMotion.Move).durationMs)
        assertEquals(999L, (result.fingers[1].motions[1] as GestureFingerMotion.Move).durationMs)
    }

    @Test
    fun `only intermediate motions can be swapped`() {
        val finger = finger(id = 1L, move(id = 10L), wait(id = 11L))

        assertTrue(finger.canSwap(1, 2))
        assertFalse(finger.canSwap(0, 1))
        assertFalse(finger.canSwap(2, 3))
        assertFalse(finger.canSwap(2, 4))
    }

    private fun Gesture.motionIds(): List<Long> =
        fingers.first().motions.map { it.id.databaseId }

    private fun gesture(vararg fingers: GestureFinger) = Gesture(
        id = Identifier(id = 1L),
        eventId = Identifier(id = 2L),
        name = "Gesture",
        priority = 0,
        fingers = fingers.toList(),
    )

    private fun finger(id: Long, vararg motions: GestureFingerMotion) = GestureFinger(
        id = Identifier(id = id),
        startTimeMs = 0L,
        motions = listOf(press()) + motions + GestureFingerMotion.Release(id = Identifier(id = RELEASE_ID)),
    )

    private fun press() = GestureFingerMotion.Press(
        id = Identifier(id = PRESS_ID),
        position = coordinates(),
        offset = coordinates(),
    )

    private fun move(id: Long) = GestureFingerMotion.Move(
        id = Identifier(id = id),
        position = coordinates(),
        offset = coordinates(),
        durationMs = DURATION_MS,
    )

    private fun wait(id: Long) = GestureFingerMotion.Wait(
        id = Identifier(id = id),
        durationMs = DURATION_MS,
    )

    private fun coordinates() = Position.Coordinates(x = CoordinatesValue.Literal(0), y = CoordinatesValue.Literal(0))
}

private const val PRESS_ID = 100L
private const val RELEASE_ID = 101L
private const val DURATION_MS = 200L
