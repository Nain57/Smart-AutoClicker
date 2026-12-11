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
package com.buzbuz.smartautoclicker.core.common.quality.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProcessAnrReasonTest {

    @Test
    fun `input dispatching keeps the type only`() {
        assertEquals(
            "Input dispatching timed out",
            ("Input dispatching timed out (8a3c1f2 com.buzbuz.smartautoclicker/com.buzbuz.Overlay (server) is not " +
                    "responding. Waited 5001ms for FocusEvent(hasFocus=false))").toAnrType(),
        )
    }

    @Test
    fun `input dispatching without focused window has the same type`() {
        assertEquals(
            "Input dispatching timed out",
            "Input dispatching timed out (Application does not have a focused window)".toAnrType(),
        )
    }

    @Test
    fun `executing service drops the component`() {
        assertEquals(
            "executing service",
            "executing service com.buzbuz.smartautoclicker/com.buzbuz.smartautoclicker.A1b2C3".toAnrType(),
        )
    }

    @Test
    fun `broadcast drops the intent`() {
        assertEquals(
            "Broadcast of Intent",
            "Broadcast of Intent { act=android.intent.action.SCREEN_OFF flg=0x50200010 }".toAnrType(),
        )
    }

    @Test
    fun `foreground service start keeps the calls`() {
        assertEquals(
            "Context.startForegroundService() did not then call Service.startForeground()",
            ("Context.startForegroundService() did not then call Service.startForeground(): " +
                    "ServiceRecord{2a1b3c u0 com.buzbuz.smartautoclicker/.A1b2C3}").toAnrType(),
        )
    }

    @Test
    fun `process startup drops the process record`() {
        assertEquals(
            "Process failed to complete startup",
            "Process ProcessRecord{a1b2c3 12345:com.buzbuz.smartautoclicker/u0a123} failed to complete startup"
                .toAnrType(),
        )
    }

    @Test
    fun `reason without details is kept`() {
        assertEquals("ContentProvider not responding", "ContentProvider not responding".toAnrType())
    }

    @Test
    fun `missing reason is unknown`() {
        assertEquals(ANR_TYPE_UNKNOWN, null.toAnrType())
        assertEquals(ANR_TYPE_UNKNOWN, "".toAnrType())
        assertEquals(ANR_TYPE_UNKNOWN, "   ".toAnrType())
    }

    @Test
    fun `reason made of identifiers only is unknown`() {
        assertEquals(ANR_TYPE_UNKNOWN, "com.buzbuz.smartautoclicker/.A1b2C3 12345".toAnrType())
    }

    @Test
    fun `type length is capped`() {
        assertEquals(100, List(60) { "word" }.joinToString(" ").toAnrType().length)
    }

    @Test
    fun `trace subject is read from the header`() {
        val trace = sequenceOf(
            "Subject: Input dispatching timed out (Application does not have a focused window)",
            "RssHwmKb: 123456",
            "",
            "----- pid 12345 at 2026-12-10 23:30:13.123 -----",
            "\"main\" prio=5 tid=1 Native",
        )

        assertEquals(
            "Input dispatching timed out (Application does not have a focused window)",
            trace.findTraceSubject(),
        )
    }

    @Test
    fun `trace subject after other header lines is found`() {
        val trace = sequenceOf(
            "--- CriticalEventLog ---",
            "capacity: 20",
            "Subject: executing service com.buzbuz.smartautoclicker/.A1b2C3",
        )

        assertEquals("executing service com.buzbuz.smartautoclicker/.A1b2C3", trace.findTraceSubject())
    }

    @Test
    fun `trace without subject has none`() {
        val trace = sequenceOf(
            "----- pid 12345 at 2026-12-10 23:30:13.123 -----",
            "\"main\" prio=5 tid=1 Native",
        )

        assertNull(trace.findTraceSubject())
    }

    @Test
    fun `blank trace subject is none`() {
        assertNull(sequenceOf("Subject:   ").findTraceSubject())
    }

    @Test
    fun `subject in the threads dumps is ignored`() {
        val trace = List(60) { "\"thread-$it\" prio=5" }.asSequence() + sequenceOf("Subject: not a header")

        assertNull(trace.findTraceSubject())
    }
}
