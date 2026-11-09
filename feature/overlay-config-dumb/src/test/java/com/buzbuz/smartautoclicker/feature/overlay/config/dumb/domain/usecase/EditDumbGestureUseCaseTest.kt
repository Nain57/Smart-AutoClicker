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
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbGestureFingerMotion
import com.buzbuz.smartautoclicker.core.ui.model.RecordedGestureFinger
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.DumbEditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.EditedDumbActionsBuilder
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbGesture
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbGestureFinger
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbMove
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbPress
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbRelease
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbWait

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
class EditDumbGestureUseCaseTest {

    private val mockDumbEditionRepository: DumbEditionRepository = mockk()
    private val mockDumbActionBuilder: EditedDumbActionsBuilder = mockk()

    private lateinit var useCase: EditDumbGestureUseCase

    @Before
    fun setUp() {
        every { mockDumbEditionRepository.dumbActionBuilder } returns mockDumbActionBuilder
        every { mockDumbActionBuilder.createNewDumbGestureFinger() } returns testDumbGestureFinger(id = 5L)
        every { mockDumbActionBuilder.createNewDumbGestureMotionMove() } returns testDumbMove(id = 60L)
        every { mockDumbActionBuilder.createNewDumbGestureMotionWait() } returns testDumbWait(id = 70L)

        useCase = EditDumbGestureUseCase(mockDumbEditionRepository)
    }

    @Test
    fun `finger is added at the end`() {
        val result = useCase.addFinger(testDumbGesture(testDumbGestureFinger(id = 1L)))

        assertEquals(listOf(1L, 5L), result.fingers.map { it.id.databaseId })
    }

    @Test
    fun `finger is not added over the maximum finger count`() {
        val gesture = testDumbGesture(
            *Array(DumbAction.DumbGesture.GESTURE_MAXIMUM_FINGER_COUNT) { testDumbGestureFinger(id = it + 1L) }
        )

        assertSame(gesture, useCase.addFinger(gesture))
    }

    @Test
    fun `finger is deleted`() {
        val gesture = testDumbGesture(
            testDumbGestureFinger(id = 1L),
            testDumbGestureFinger(id = 2L),
            testDumbGestureFinger(id = 3L),
        )

        val result = useCase.deleteFinger(gesture, fingerIndex = 1)

        assertEquals(listOf(1L, 3L), result.fingers.map { it.id.databaseId })
    }

    @Test
    fun `last finger is never deleted`() {
        val gesture = testDumbGesture(testDumbGestureFinger(id = 1L))

        assertSame(gesture, useCase.deleteFinger(gesture, fingerIndex = 0))
    }

    @Test
    fun `finger start time is updated`() {
        val gesture = testDumbGesture(testDumbGestureFinger(id = 1L), testDumbGestureFinger(id = 2L))

        val result = useCase.setFingerStartTime(gesture, fingerIndex = 1, startTimeMs = 250L)

        assertEquals(listOf(0L, 250L), result.fingers.map { it.startTimeMs })
    }

    @Test
    fun `invalid finger index is ignored`() {
        val gesture = testDumbGesture(testDumbGestureFinger(id = 1L))

        assertSame(gesture, useCase.setFingerStartTime(gesture, fingerIndex = 3, startTimeMs = 250L))
    }

    @Test
    fun `finger motions are replaced by the recorded ones`() {
        val recordedFinger: RecordedGestureFinger = mockk()
        val recordedMotions = listOf(testDumbPress(id = 80L), testDumbMove(id = 81L), testDumbRelease(id = 82L))
        every { mockDumbActionBuilder.createNewDumbGestureMotionsFrom(recordedFinger) } returns recordedMotions

        val result = useCase.setFingerMotions(
            testDumbGesture(testDumbGestureFinger(id = 1L, testDumbWait(id = 11L))),
            fingerIndex = 0,
            recordedFinger = recordedFinger,
        )

        assertEquals(recordedMotions, result.fingers[0].motions)
        assertEquals(Identifier(id = 1L), result.fingers[0].id)
    }

    @Test
    fun `move is added before the release`() {
        val (result, moveId) = useCase.addMove(testDumbGesture(testDumbGestureFinger(id = 1L)), fingerIndex = 0)

        assertEquals(Identifier(id = 60L), moveId)
        assertEquals(listOf(10L, 60L, 19L), result.motionIds())
    }

    @Test
    fun `wait is added before the release`() {
        val (result, waitId) =
            checkNotNull(useCase.addWait(testDumbGesture(testDumbGestureFinger(id = 1L)), fingerIndex = 0))

        assertEquals(Identifier(id = 70L), waitId)
        assertEquals(listOf(10L, 70L, 19L), result.motionIds())
    }

    @Test
    @Config(sdk = [Build.VERSION_CODES.N])
    fun `wait is not added before Android O`() {
        assertNull(useCase.addWait(testDumbGesture(testDumbGestureFinger(id = 1L)), fingerIndex = 0))
    }

    @Test
    fun `motion is moved down`() {
        val gesture = testDumbGesture(testDumbGestureFinger(id = 1L, testDumbMove(id = 11L), testDumbWait(id = 12L)))

        val result = useCase.moveMotion(gesture, fingerIndex = 0, motionId = Identifier(id = 11L), offset = 1)

        assertEquals(listOf(10L, 12L, 11L, 19L), result.motionIds())
    }

    @Test
    fun `motion is never moved over the press or the release`() {
        val gesture = testDumbGesture(testDumbGestureFinger(id = 1L, testDumbMove(id = 11L)))

        assertEquals(gesture, useCase.moveMotion(gesture, fingerIndex = 0, motionId = Identifier(id = 11L), offset = -1))
        assertEquals(gesture, useCase.moveMotion(gesture, fingerIndex = 0, motionId = Identifier(id = 11L), offset = 1))
    }

    @Test
    fun `motion is deleted`() {
        val gesture = testDumbGesture(testDumbGestureFinger(id = 1L, testDumbMove(id = 11L)))

        val result = useCase.deleteMotion(gesture, fingerIndex = 0, motionId = Identifier(id = 11L))

        assertEquals(listOf(10L, 19L), result.motionIds())
    }

    @Test
    fun `press and release are never deleted`() {
        val gesture = testDumbGesture(testDumbGestureFinger(id = 1L))

        assertEquals(gesture, useCase.deleteMotion(gesture, fingerIndex = 0, motionId = Identifier(id = 10L)))
        assertEquals(gesture, useCase.deleteMotion(gesture, fingerIndex = 0, motionId = Identifier(id = 19L)))
    }

    @Test
    fun `position of a press and a move is updated`() {
        val gesture = testDumbGesture(testDumbGestureFinger(id = 1L, testDumbMove(id = 11L)))

        val withPress = useCase.updateMotionPosition(gesture, 0, Identifier(id = 10L)) { Point(1, 2) }
        val withMove = useCase.updateMotionPosition(withPress, 0, Identifier(id = 11L)) { Point(it.x, 3) }

        assertEquals(Point(1, 2), (withMove.fingers[0].motions[0] as DumbGestureFingerMotion.Press).position)
        assertEquals(Point(540, 3), (withMove.fingers[0].motions[1] as DumbGestureFingerMotion.Move).position)
    }

    @Test
    fun `position of a motion without one is ignored`() {
        val gesture = testDumbGesture(testDumbGestureFinger(id = 1L, testDumbWait(id = 11L)))

        assertEquals(gesture, useCase.updateMotionPosition(gesture, 0, Identifier(id = 11L)) { Point(1, 2) })
    }

    @Test
    fun `motions are swappable only between the press and the release`() {
        val finger = testDumbGestureFinger(id = 1L, testDumbMove(id = 11L), testDumbWait(id = 12L))

        assertTrue(finger.canSwap(1, 2))
        assertFalse(finger.canSwap(0, 1))
        assertFalse(finger.canSwap(2, 3))
        assertFalse(finger.canSwap(2, 4))
    }

    private fun DumbAction.DumbGesture.motionIds(fingerIndex: Int = 0): List<Long> =
        fingers[fingerIndex].motions.map { it.id.databaseId }
}
