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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain

import android.content.Context
import android.graphics.Point
import android.graphics.PointF
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfig
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbGestureFinger
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbGestureFingerMotion
import com.buzbuz.smartautoclicker.core.ui.model.RecordedGestureFinger
import com.buzbuz.smartautoclicker.core.ui.model.RecordedGestureFingerMotion
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.TEST_SCENARIO_ID
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.data.getDumbConfigPreferences
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.data.putClickPressDurationConfig
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.data.putClickRepeatCountConfig
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.data.putClickRepeatDelayConfig
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.data.putPauseDurationConfig
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbClick
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbGesture
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbGestureFinger
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbMove
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbPause
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbWait

import io.mockk.every
import io.mockk.mockk

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class EditedDumbActionsBuilderTest {

    private val mockDisplayConfigManager: DisplayConfigManager = mockk {
        every { displayConfig } returns DisplayConfig(
            sizePx = Point(1080, 2400),
            orientation = 0,
            safeInsetTopPx = 0,
            roundedCorners = emptyMap(),
        )
    }

    private lateinit var context: Context
    private lateinit var builder: EditedDumbActionsBuilder

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        builder = EditedDumbActionsBuilder(mockDisplayConfigManager)
        builder.startEdition(TEST_SCENARIO_ID)
    }

    @Test(expected = IllegalStateException::class)
    fun createAction_noEdition_throws() {
        EditedDumbActionsBuilder(mockDisplayConfigManager).createNewDumbPause(context)
    }

    @Test(expected = IllegalStateException::class)
    fun createAction_afterClearState_throws() {
        builder.clearState()

        builder.createNewDumbPause(context)
    }

    @Test
    fun createNewDumbClick_defaultValuesAtDisplayCenter() {
        assertEquals(
            DumbAction.DumbClick(
                id = tempId(1),
                scenarioId = TEST_SCENARIO_ID,
                name = "Click",
                position = Point(540, 1200),
                pressDurationMs = 1,
                repeatCount = 1,
                isRepeatInfinite = false,
                repeatDelayMs = 0,
            ),
            builder.createNewDumbClick(context),
        )
    }

    @Test
    fun createNewDumbClick_withPosition() {
        assertEquals(Point(12, 34), builder.createNewDumbClick(context, Point(12, 34)).position)
    }

    @Test
    fun createNewDumbClick_lastUsedValues() {
        context.getDumbConfigPreferences().edit()
            .putClickPressDurationConfig(150)
            .putClickRepeatCountConfig(4)
            .putClickRepeatDelayConfig(500)
            .apply()

        val click = builder.createNewDumbClick(context)

        assertEquals(150L, click.pressDurationMs)
        assertEquals(4, click.repeatCount)
        assertEquals(500L, click.repeatDelayMs)
    }

    @Test
    fun createNewDumbPause_defaultValues() {
        assertEquals(
            DumbAction.DumbPause(
                id = tempId(1),
                scenarioId = TEST_SCENARIO_ID,
                name = "Wait",
                pauseDurationMs = 50,
            ),
            builder.createNewDumbPause(context),
        )
    }

    @Test
    fun createNewDumbPause_lastUsedDuration() {
        context.getDumbConfigPreferences().edit().putPauseDurationConfig(2000).apply()

        assertEquals(2000L, builder.createNewDumbPause(context).pauseDurationMs)
    }

    @Test
    fun createNewDumbGesture_defaultValuesWithAPressAtDisplayCenter() {
        assertEquals(
            DumbAction.DumbGesture(
                id = tempId(1),
                scenarioId = TEST_SCENARIO_ID,
                name = "Gesture",
                repeatCount = 1,
                isRepeatInfinite = false,
                repeatDelayMs = 0,
                fingers = listOf(
                    DumbGestureFinger(
                        id = tempId(1),
                        startTimeMs = 0,
                        motions = listOf(
                            DumbGestureFingerMotion.Press(id = tempId(1), position = Point(540, 1200)),
                            DumbGestureFingerMotion.Release(id = tempId(2)),
                        ),
                    ),
                ),
            ),
            builder.createNewDumbGesture(context),
        )
    }

    @Test
    fun createNewDumbGesture_recordedFingers_startTimesRelativeToFirstPress() {
        val gesture = builder.createNewDumbGesture(
            context,
            listOf(
                RecordedGestureFinger(pressedAtMs = 1_250, motions = RECORDED_TAP),
                RecordedGestureFinger(pressedAtMs = 1_000, motions = RECORDED_TAP),
            ),
        )

        assertEquals(listOf(250L, 0L), gesture.fingers.map { it.startTimeMs })
        assertEquals("Gesture", gesture.name)
        assertEquals(TEST_SCENARIO_ID, gesture.scenarioId)
    }

    @Test
    fun createNewDumbGesture_recordedFingers_uniqueIds() {
        val gesture = builder.createNewDumbGesture(
            context,
            listOf(
                RecordedGestureFinger(pressedAtMs = 0, motions = RECORDED_TAP),
                RecordedGestureFinger(pressedAtMs = 0, motions = RECORDED_TAP),
            ),
        )

        assertEquals(2, gesture.fingers.map { it.id }.distinct().size)
        assertEquals(4, gesture.fingers.flatMap { it.motions }.map { it.id }.distinct().size)
    }

    @Test
    fun createNewDumbGestureMotionsFrom_recordedMotionsWithRoundedPositions() {
        val motions = builder.createNewDumbGestureMotionsFrom(
            RecordedGestureFinger(
                pressedAtMs = 0,
                motions = listOf(
                    RecordedGestureFingerMotion.Press(PointF(10.4f, 20.6f)),
                    RecordedGestureFingerMotion.Move(PointF(100.5f, 200.2f), moveToDurationMs = 300),
                    RecordedGestureFingerMotion.Wait(waitDurationMs = 150),
                    RecordedGestureFingerMotion.Release,
                ),
            ),
        )

        assertEquals(
            listOf(
                DumbGestureFingerMotion.Press(id = tempId(1), position = Point(10, 21)),
                DumbGestureFingerMotion.Move(id = tempId(2), position = Point(101, 200), durationMs = 300),
                DumbGestureFingerMotion.Wait(id = tempId(3), durationMs = 150),
                DumbGestureFingerMotion.Release(id = tempId(4)),
            ),
            motions,
        )
    }

    @Test
    @Config(sdk = [Build.VERSION_CODES.N])
    fun createNewDumbGestureMotionsFrom_beforeAndroidO_waitsAreDropped() {
        val motions = builder.createNewDumbGestureMotionsFrom(
            RecordedGestureFinger(
                pressedAtMs = 0,
                motions = listOf(
                    RecordedGestureFingerMotion.Press(PointF(10f, 20f)),
                    RecordedGestureFingerMotion.Wait(waitDurationMs = 150),
                    RecordedGestureFingerMotion.Release,
                ),
            ),
        )

        assertEquals(
            listOf(
                DumbGestureFingerMotion.Press(id = tempId(1), position = Point(10, 20)),
                DumbGestureFingerMotion.Release(id = tempId(2)),
            ),
            motions,
        )
    }

    @Test
    fun createNewDumbGestureFinger_pressAtDisplayCenterThenRelease() {
        builder.createNewDumbGestureFinger()

        assertEquals(
            DumbGestureFinger(
                id = tempId(2),
                startTimeMs = 0,
                motions = listOf(
                    DumbGestureFingerMotion.Press(id = tempId(3), position = Point(540, 1200)),
                    DumbGestureFingerMotion.Release(id = tempId(4)),
                ),
            ),
            builder.createNewDumbGestureFinger(),
        )
    }

    @Test
    fun createNewDumbGestureMotionMove_toDisplayCenter() {
        assertEquals(
            DumbGestureFingerMotion.Move(id = tempId(1), position = Point(540, 1200), durationMs = 250),
            builder.createNewDumbGestureMotionMove(),
        )
    }

    @Test
    fun createNewDumbGestureMotionWait_defaultDuration() {
        assertEquals(
            DumbGestureFingerMotion.Wait(id = tempId(1), durationMs = 250),
            builder.createNewDumbGestureMotionWait(),
        )
    }

    @Test
    fun ids_sharedByAllActionTypes() {
        assertEquals(tempId(1), builder.createNewDumbClick(context).id)
        assertEquals(tempId(2), builder.createNewDumbPause(context).id)
        assertEquals(tempId(3), builder.createNewDumbGesture(context).id)
    }

    @Test
    fun ids_motionsIdsSharedWithNewGestureMotionIdentifier() {
        assertEquals(tempId(1), builder.newGestureMotionIdentifier())
        assertEquals(tempId(2), builder.createNewDumbGestureMotionMove().id)
        assertEquals(tempId(3), builder.newGestureMotionIdentifier())
    }

    @Test
    fun ids_resetOnStartEdition() {
        builder.createNewDumbClick(context)
        builder.createNewDumbGestureFinger()

        builder.startEdition(TEST_SCENARIO_ID)

        assertEquals(tempId(1), builder.createNewDumbClick(context).id)
        assertEquals(tempId(1), builder.createNewDumbGestureFinger().id)
        assertEquals(tempId(3), builder.newGestureMotionIdentifier())
    }

    @Test
    fun createNewDumbActionFrom_click_newIdInEditedScenario() {
        val source = testDumbClick(id = 42L).copy(scenarioId = OTHER_SCENARIO_ID, position = Point(1, 2))

        assertEquals(
            source.copy(id = tempId(1), scenarioId = TEST_SCENARIO_ID),
            builder.createNewDumbActionFrom(source),
        )
    }

    @Test
    fun createNewDumbActionFrom_pause_newIdInEditedScenario() {
        val source = testDumbPause(id = 42L).copy(scenarioId = OTHER_SCENARIO_ID)

        assertEquals(
            source.copy(id = tempId(1), scenarioId = TEST_SCENARIO_ID),
            builder.createNewDumbActionFrom(source),
        )
    }

    @Test
    fun createNewDumbActionFrom_gesture_newIdsForFingersAndMotions() {
        val source = testDumbGesture(
            testDumbGestureFinger(id = 1L, testDumbMove(id = 11L), testDumbWait(id = 12L)),
            testDumbGestureFinger(id = 2L, startTimeMs = 100),
            id = 42L,
        ).copy(scenarioId = OTHER_SCENARIO_ID)

        val copy = builder.createNewDumbActionFrom(source) as DumbAction.DumbGesture

        assertEquals(
            source.copy(
                id = tempId(1),
                scenarioId = TEST_SCENARIO_ID,
                fingers = listOf(
                    source.fingers[0].copy(
                        id = tempId(1),
                        motions = listOf(
                            (source.fingers[0].motions[0] as DumbGestureFingerMotion.Press).copy(id = tempId(1)),
                            (source.fingers[0].motions[1] as DumbGestureFingerMotion.Move).copy(id = tempId(2)),
                            (source.fingers[0].motions[2] as DumbGestureFingerMotion.Wait).copy(id = tempId(3)),
                            (source.fingers[0].motions[3] as DumbGestureFingerMotion.Release).copy(id = tempId(4)),
                        ),
                    ),
                    source.fingers[1].copy(
                        id = tempId(2),
                        motions = listOf(
                            (source.fingers[1].motions[0] as DumbGestureFingerMotion.Press).copy(id = tempId(5)),
                            (source.fingers[1].motions[1] as DumbGestureFingerMotion.Release).copy(id = tempId(6)),
                        ),
                    ),
                ),
            ),
            copy,
        )
    }
}

private fun tempId(id: Long): Identifier = Identifier(id = id, asTemporary = true)

private val OTHER_SCENARIO_ID = Identifier(id = 99L)

private val RECORDED_TAP = listOf(
    RecordedGestureFingerMotion.Press(PointF(10f, 20f)),
    RecordedGestureFingerMotion.Release,
)
