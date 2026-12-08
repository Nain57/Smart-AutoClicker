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
package com.buzbuz.smartautoclicker.core.common.tutorial.impl.monitoring

import android.graphics.Rect
import android.os.Build

import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.common.tutorial.internal.monitoring.MonitoredViewsManagerImpl

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class MonitoredViewsManagerImplTest {

    private val type = MonitoredViewType.CLICK_DIALOG_BUTTON_SAVE
    private lateinit var manager: MonitoredViewsManagerImpl

    @Before
    fun setUp() {
        manager = MonitoredViewsManagerImpl(UnconfinedTestDispatcher())
    }

    @Test
    fun `position is not monitored while no tutorial is running`() {
        assertFalse(manager.attach(type, Rect(10, 20, 30, 40)))
        assertNull(manager.getViewPosition(type))
    }

    @Test
    fun `position updates are published`() {
        manager.setViewMonitoringState(true)

        assertTrue(manager.attach(type, Rect(10, 20, 30, 40)))
        assertTrue(manager.attach(type, Rect(50, 60, 70, 80)))

        assertEquals(Rect(50, 60, 70, 80), manager.getViewPosition(type)?.value)
    }

    @Test
    fun `position flow is kept, the expected views are collected before being attached`() {
        manager.setViewMonitoringState(true)
        manager.setExpectedViews(setOf(type))
        val position = manager.getViewPosition(type)

        manager.attach(type, Rect(10, 20, 30, 40))

        assertEquals(Rect(10, 20, 30, 40), position?.value)
    }

    @Test
    fun `detach resets the position`() {
        manager.setViewMonitoringState(true)
        manager.attach(type, Rect(10, 20, 30, 40))

        manager.detach(type)

        assertEquals(Rect(), manager.getViewPosition(type)?.value)
    }

    @Test
    fun `click is notified once`() {
        manager.setViewMonitoringState(true)
        manager.attach(type, Rect(10, 20, 30, 40))
        var clickCount = 0
        manager.monitorNextClick(type) { clickCount++ }

        manager.notifyClick(type)
        manager.notifyClick(type)

        assertEquals(1, clickCount)
    }

    @Test
    fun `expected text is reached once reported`() {
        manager.setViewMonitoringState(true)
        manager.setExpectedViews(setOf(textType))
        var isReached = false
        manager.monitorText(textType, "Hello") { isReached = true }

        manager.attach(textType, Rect(10, 20, 30, 40))
        manager.notifyTextChanged(textType, "Hell")
        assertFalse(isReached)

        manager.notifyTextChanged(textType, "Hello")
        assertTrue(isReached)
    }

    @Test
    fun `expected number is reached whatever its format`() {
        manager.setViewMonitoringState(true)
        manager.setExpectedViews(setOf(textType))
        var isReached = false
        manager.monitorNumber(textType, 9000.0) { isReached = true }

        manager.notifyTextChanged(textType, "9000.0")

        assertTrue(isReached)
    }

    @Test
    fun `text of an element that is not monitored is ignored`() {
        manager.notifyTextChanged(textType, "Hello")

        assertNull(manager.getViewPosition(textType))
    }
}

private val textType = MonitoredViewType.TEXT_CONDITION_DIALOG_FIELD_TEXT_TO_DETECT
