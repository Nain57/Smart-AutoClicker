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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.gesture

import android.content.Context
import android.graphics.Point
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbGestureFingerMotion
import com.buzbuz.smartautoclicker.core.dumb.domain.model.REPEAT_COUNT_MAX_VALUE
import com.buzbuz.smartautoclicker.core.dumb.domain.model.REPEAT_COUNT_MIN_VALUE
import com.buzbuz.smartautoclicker.core.dumb.domain.model.REPEAT_DELAY_MAX_MS
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.DumbEditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.EditedDumbActionsBuilder
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.usecase.EditDumbGestureUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbGesture
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbGestureFinger
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbMove
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbWait
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.common.InfiniteValueUiState

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class DumbGestureViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val mockDumbEditionRepository: DumbEditionRepository = mockk()
    private val mockDumbActionBuilder: EditedDumbActionsBuilder = mockk()

    private val onSaved: (DumbAction.DumbGesture) -> Unit = mockk(relaxed = true)
    private val onDeleted: (DumbAction.DumbGesture) -> Unit = mockk(relaxed = true)
    private val onDiscarded: () -> Unit = mockk(relaxed = true)

    private lateinit var context: Context
    private lateinit var viewModel: DumbGestureViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = RuntimeEnvironment.getApplication()

        every { mockDumbEditionRepository.dumbActionBuilder } returns mockDumbActionBuilder
        every { mockDumbActionBuilder.createNewDumbGestureFinger() } returns testDumbGestureFinger(id = 5L)
        every { mockDumbActionBuilder.createNewDumbGestureMotionMove() } returns testDumbMove(id = 60L)
        every { mockDumbActionBuilder.createNewDumbGestureMotionWait() } returns testDumbWait(id = 70L)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_gestureIsDisplayed() = runUiStateTest {
        val uiState = viewModel.uiState.value

        assertTrue(uiState.canBeSaved)
        assertEquals(GESTURE_NAME, uiState.name)
        assertFalse(uiState.nameError)
        assertEquals(InfiniteValueUiState(value = "1", isInError = false, isInfinite = false), uiState.repeatCount)
        assertEquals("0", uiState.repeatDelay)
        assertTrue(uiState.isAddWaitVisible)
        assertEquals(
            DumbGestureFingerUiState(
                count = 2,
                selectedIndex = 0,
                indexesInError = emptySet(),
                startTimeMs = "0",
                isStartTimeEditable = false,
                isDeletable = false,
                durationDescription = "300ms / ${DumbAction.DumbGesture.GESTURE_MAXIMUM_DURATION_MS}ms",
                durationError = false,
            ),
            uiState.finger,
        )
        assertEquals(
            listOf(
                DumbGestureMotionUiState.Press(
                    id = Identifier(id = 10L),
                    isExpanded = false,
                    description = "Press at [540, 1800]",
                    positionX = "540",
                    positionY = "1800",
                ),
                DumbGestureMotionUiState.Move(
                    id = Identifier(id = 11L),
                    isExpanded = false,
                    description = "Move at [540, 600]",
                    isInError = false,
                    canMoveUp = false,
                    canMoveDown = false,
                    positionX = "540",
                    positionY = "600",
                    durationMs = "300",
                ),
                DumbGestureMotionUiState.Release(
                    id = Identifier(id = 19L),
                    description = "Release the finger from the screen",
                ),
            ),
            uiState.motions,
        )
    }

    @Test
    fun setName_empty_nameInErrorAndCantBeSaved() = runUiStateTest {
        viewModel.setName("")

        assertTrue(viewModel.uiState.value.nameError)
        assertFalse(viewModel.uiState.value.canBeSaved)
    }

    @Test
    fun setRepeatCount_empty_inErrorAndCantBeSaved() = runUiStateTest {
        viewModel.setRepeatCount("")

        assertEquals(
            InfiniteValueUiState(value = "0", isInError = true, isInfinite = false),
            viewModel.uiState.value.repeatCount,
        )
        assertFalse(viewModel.uiState.value.canBeSaved)
    }

    @Test
    fun setRepeatCount_aboveMaximum_isCapped() = runUiStateTest {
        viewModel.setRepeatCount("999999")

        assertEquals(REPEAT_COUNT_MAX_VALUE.toString(), viewModel.uiState.value.repeatCount.value)
    }

    @Test
    fun infiniteRepeat_invalidCount_notInErrorAndSavedWithTheMinimumCount() = runUiStateTest {
        viewModel.setRepeatCount("")
        viewModel.toggleInfiniteRepeat()

        assertFalse(viewModel.uiState.value.repeatCount.isInError)
        assertTrue(viewModel.uiState.value.canBeSaved)

        viewModel.saveDumbGesture()
        verify { onSaved(gesture().copy(isRepeatInfinite = true, repeatCount = REPEAT_COUNT_MIN_VALUE)) }
    }

    @Test
    fun setRepeatDelay_aboveMaximum_isCapped() = runUiStateTest {
        viewModel.setRepeatDelay("99999999")

        assertEquals(REPEAT_DELAY_MAX_MS.toString(), viewModel.uiState.value.repeatDelay)
    }

    @Test
    fun selectFinger_displaysItsMotions() = runUiStateTest {
        viewModel.selectFinger(1)

        val uiState = viewModel.uiState.value
        assertEquals(1, uiState.finger.selectedIndex)
        assertEquals("100", uiState.finger.startTimeMs)
        assertTrue(uiState.finger.isStartTimeEditable)
        assertTrue(uiState.finger.isDeletable)
        assertEquals(listOf(20L, 29L), uiState.motions.map { it.id.databaseId })
    }

    @Test
    fun selectFinger_outOfBounds_isKeptInTheFingers() = runUiStateTest {
        viewModel.selectFinger(10)

        assertEquals(1, viewModel.uiState.value.finger.selectedIndex)
        assertEquals(1, viewModel.getSelectedFingerIndex())
    }

    @Test
    fun addFinger_selectsTheNewFinger() = runUiStateTest {
        viewModel.addFinger()

        assertEquals(3, viewModel.uiState.value.finger.count)
        assertEquals(2, viewModel.uiState.value.finger.selectedIndex)
    }

    @Test
    fun deleteFinger_selectsThePreviousOne() = runUiStateTest {
        viewModel.selectFinger(1)
        viewModel.deleteFinger()

        assertEquals(1, viewModel.uiState.value.finger.count)
        assertEquals(0, viewModel.uiState.value.finger.selectedIndex)
    }

    @Test
    fun deleteFinger_firstFinger_isIgnored() = runUiStateTest {
        viewModel.deleteFinger()

        assertEquals(2, viewModel.uiState.value.finger.count)
    }

    @Test
    fun setFingerStartTime_firstFinger_isIgnored() = runUiStateTest {
        viewModel.setFingerStartTime("500")

        assertEquals("0", viewModel.uiState.value.finger.startTimeMs)
        assertEquals(0L, viewModel.getEditedDumbGesture().fingers[0].startTimeMs)
    }

    @Test
    fun setFingerStartTime_overMaximumDuration_fingerInError() = runUiStateTest {
        viewModel.selectFinger(1)
        viewModel.setFingerStartTime("99999999")

        val uiState = viewModel.uiState.value
        assertEquals((DumbAction.DumbGesture.GESTURE_MAXIMUM_DURATION_MS - 1).toString(), uiState.finger.startTimeMs)
        assertTrue(uiState.finger.durationError)
        assertEquals(setOf(1), uiState.finger.indexesInError)
        assertFalse(uiState.canBeSaved)
    }

    @Test
    fun addMove_isAddedExpandedBeforeTheRelease() = runUiStateTest {
        viewModel.addMove()

        val motions = viewModel.uiState.value.motions
        assertEquals(listOf(10L, 11L, 60L, 19L), motions.map { it.id.databaseId })
        assertTrue(motions[2].isExpanded)
        assertTrue((motions[1] as DumbGestureMotionUiState.Move).canMoveDown)
        assertTrue((motions[2] as DumbGestureMotionUiState.Move).canMoveUp)
    }

    @Test
    fun addWait_isAddedExpandedBeforeTheRelease() = runUiStateTest {
        viewModel.addWait()

        val motions = viewModel.uiState.value.motions
        assertEquals(listOf(10L, 11L, 70L, 19L), motions.map { it.id.databaseId })
        assertTrue(motions[2].isExpanded)
    }

    @Test
    fun toggleMotionExpanded_togglesTheMotion() = runUiStateTest {
        viewModel.toggleMotionExpanded(MOVE_ID)
        assertTrue(viewModel.uiState.value.motions[1].isExpanded)

        viewModel.toggleMotionExpanded(MOVE_ID)
        assertFalse(viewModel.uiState.value.motions[1].isExpanded)
    }

    @Test
    fun moveMotion_swapsTheIntermediateMotions() = runUiStateTest {
        viewModel.addWait()
        viewModel.moveMotionDown(MOVE_ID)

        assertEquals(listOf(10L, 70L, 11L, 19L), viewModel.uiState.value.motions.map { it.id.databaseId })

        viewModel.moveMotionUp(MOVE_ID)

        assertEquals(listOf(10L, 11L, 70L, 19L), viewModel.uiState.value.motions.map { it.id.databaseId })
    }

    @Test
    fun deleteMotion_isRemoved() = runUiStateTest {
        viewModel.deleteMotion(MOVE_ID)

        assertEquals(listOf(10L, 19L), viewModel.uiState.value.motions.map { it.id.databaseId })
    }

    @Test
    fun setMotionDuration_empty_inErrorAndCantBeSaved() = runUiStateTest {
        viewModel.setMotionDuration(MOVE_ID, "")

        val move = viewModel.uiState.value.motions[1] as DumbGestureMotionUiState.Move
        assertEquals("0", move.durationMs)
        assertTrue(move.isInError)
        assertEquals(setOf(0), viewModel.uiState.value.finger.indexesInError)
        assertFalse(viewModel.uiState.value.canBeSaved)
    }

    @Test
    fun setMotionDuration_wait_isUpdated() = runUiStateTest {
        viewModel.addWait()
        viewModel.setMotionDuration(Identifier(id = 70L), "450")

        assertEquals("450", (viewModel.uiState.value.motions[2] as DumbGestureMotionUiState.Wait).durationMs)
    }

    @Test
    fun setMotionPosition_updatesEachCoordinate() = runUiStateTest {
        viewModel.setMotionX(PRESS_ID, "10")
        viewModel.setMotionY(PRESS_ID, "")
        viewModel.setMotionPosition(MOVE_ID, Point(30, 40))

        val motions = viewModel.uiState.value.motions
        assertEquals("Press at [10, 0]", motions[0].description)
        assertEquals("Move at [30, 40]", motions[1].description)
    }

    @Test
    fun setEditedDumbGesture_replacesTheGesture() = runUiStateTest {
        viewModel.setEditedDumbGesture(gesture().copy(fingers = listOf(testDumbGestureFinger(id = 3L))))

        assertEquals(1, viewModel.uiState.value.finger.count)
        assertEquals(listOf(30L, 39L), viewModel.uiState.value.motions.map { it.id.databaseId })
    }

    @Test
    fun saveDumbGesture_notifiesTheEditedGesture() {
        createViewModel()

        viewModel.setName("New name")
        viewModel.saveDumbGesture()

        verify { onSaved(gesture().copy(name = "New name")) }
        verify(exactly = 0) { onDeleted(any()) }
        verify(exactly = 0) { onDiscarded() }
    }

    @Test
    fun deleteDumbGesture_notifiesTheEditedGesture() {
        createViewModel()

        viewModel.deleteMotion(MOVE_ID)
        viewModel.deleteDumbGesture()

        verify { onDeleted(match { it.fingers[0].motions.none { motion -> motion is DumbGestureFingerMotion.Move } }) }
        verify(exactly = 0) { onSaved(any()) }
    }

    @Test
    fun discardDumbGesture_notifiesWithoutTheGesture() {
        createViewModel()

        viewModel.discardDumbGesture()

        verify { onDiscarded() }
        verify(exactly = 0) { onSaved(any()) }
        verify(exactly = 0) { onDeleted(any()) }
    }

    private fun createViewModel() {
        viewModel = DumbGestureViewModel(
            context = context,
            editDumbGesture = EditDumbGestureUseCase(mockDumbEditionRepository),
            destination = DumbGestureDestination(
                dumbGesture = gesture(),
                onDumbGestureSaved = onSaved,
                onDumbGestureDeleted = onDeleted,
                onDumbGestureDiscarded = onDiscarded,
            ),
        )
    }

    /** The ui state is shared while subscribed: it is collected for the whole test. */
    private fun runUiStateTest(testBody: suspend TestScope.() -> Unit) = runTest(testDispatcher) {
        createViewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }
        testBody()
    }

    /** A swipe with its first finger, and a tap with its second one 100ms later. */
    private fun gesture(): DumbAction.DumbGesture =
        testDumbGesture(
            testDumbGestureFinger(id = 1L, testDumbMove(id = 11L)),
            testDumbGestureFinger(id = 2L, startTimeMs = 100),
            name = GESTURE_NAME,
        )
}

private const val GESTURE_NAME = "Swipe"
private val PRESS_ID = Identifier(id = 10L)
private val MOVE_ID = Identifier(id = 11L)
