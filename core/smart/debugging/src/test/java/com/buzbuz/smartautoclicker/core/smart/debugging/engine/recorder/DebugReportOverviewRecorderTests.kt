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
package com.buzbuz.smartautoclicker.core.smart.debugging.engine.recorder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DebugReportOverviewRecorderTests {

    private lateinit var recorder: DebugReportOverviewRecorder

    @Before
    fun setUp() {
        recorder = DebugReportOverviewRecorder()
    }

    private fun processFrame() {
        recorder.onFrameProcessingStarted()
        recorder.onFrameProcessingStopped()
    }

    @Test
    fun `each processed frame is counted`() {
        repeat(3) { processFrame() }

        assertEquals(3L, recorder.frameCount)
    }

    @Test
    fun `frame is processing between start and stop`() {
        recorder.onFrameProcessingStarted()
        assertTrue(recorder.isProcessingFrame)

        recorder.onFrameProcessingStopped()
        assertFalse(recorder.isProcessingFrame)
    }

    @Test
    fun `each executed event is counted as fulfilled`() {
        repeat(4) { recorder.onActionsExecuted() }

        assertEquals(4, recorder.eventFulfilledCount)
    }

    @Test
    fun `reset clears the counts`() {
        processFrame()
        recorder.onActionsExecuted()

        recorder.reset()

        assertEquals(0L, recorder.frameCount)
        assertEquals(0, recorder.eventFulfilledCount)
    }
}
