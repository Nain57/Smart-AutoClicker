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

import android.content.Context
import android.os.Build

import com.buzbuz.smartautoclicker.core.domain.model.action.ChangeCounter
import com.buzbuz.smartautoclicker.core.domain.model.action.Click
import com.buzbuz.smartautoclicker.core.domain.model.action.Gesture
import com.buzbuz.smartautoclicker.core.domain.model.action.Intent
import com.buzbuz.smartautoclicker.core.domain.model.action.Notification
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.core.domain.model.action.SetText
import com.buzbuz.smartautoclicker.core.domain.model.action.SystemAction
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditedItemsBuilder
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.selection.ActionType

import io.mockk.every
import io.mockk.mockk

import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class CreateNewActionUseCaseTest {

    private val context: Context = mockk()
    private val mockBuilder: EditedItemsBuilder = mockk()
    private val mockEditionRepository: EditionRepository = mockk()

    private val click: Click = mockk()
    private val gesture: Gesture = mockk()
    private val pause: Pause = mockk()
    private val setText: SetText = mockk()
    private val systemAction: SystemAction = mockk()
    private val changeCounter: ChangeCounter = mockk()
    private val toggleEvent: ToggleEvent = mockk()
    private val notification: Notification = mockk()
    private val intent: Intent = mockk()

    private lateinit var useCase: CreateNewActionUseCase

    @Before
    fun setUp() {
        every { mockEditionRepository.editedItemsBuilder } returns mockBuilder
        every { mockBuilder.createNewClick(context) } returns click
        every { mockBuilder.createNewGesture(context) } returns gesture
        every { mockBuilder.createNewPause(context) } returns pause
        every { mockBuilder.createNewSetText(context) } returns setText
        every { mockBuilder.createNewSystemAction(context) } returns systemAction
        every { mockBuilder.createNewChangeCounter(context) } returns changeCounter
        every { mockBuilder.createNewToggleEvent(context) } returns toggleEvent
        every { mockBuilder.createNewNotification(context) } returns notification
        every { mockBuilder.createNewIntent(context) } returns intent

        useCase = CreateNewActionUseCase(mockEditionRepository)
    }

    @Test
    fun `click is created`() = assertSame(click, useCase(context, ActionType.CLICK))

    @Test
    fun `gesture is created`() = assertSame(gesture, useCase(context, ActionType.GESTURE))

    @Test
    fun `pause is created`() = assertSame(pause, useCase(context, ActionType.PAUSE))

    @Test
    fun `set text is created`() = assertSame(setText, useCase(context, ActionType.SET_TEXT))

    @Test
    fun `system action is created`() = assertSame(systemAction, useCase(context, ActionType.SYSTEM))

    @Test
    fun `change counter is created`() = assertSame(changeCounter, useCase(context, ActionType.CHANGE_COUNTER))

    @Test
    fun `toggle event is created`() = assertSame(toggleEvent, useCase(context, ActionType.TOGGLE_EVENT))

    @Test
    fun `notification is created`() = assertSame(notification, useCase(context, ActionType.NOTIFICATION))

    @Test
    fun `intent is created`() = assertSame(intent, useCase(context, ActionType.INTENT))
}
