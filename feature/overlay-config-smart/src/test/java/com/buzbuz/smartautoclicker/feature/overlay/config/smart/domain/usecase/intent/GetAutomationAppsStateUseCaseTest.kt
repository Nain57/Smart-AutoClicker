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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.intent

import android.content.Context
import android.content.pm.PackageInfo
import android.graphics.drawable.ColorDrawable
import android.os.Build

import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationApp
import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationAppStatus
import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationMessage
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.intent.AutomationAppState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.TestAutomationRepository

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class GetAutomationAppsStateUseCaseTest {

    private val context: Context = RuntimeEnvironment.getApplication()
    private val automationRepository = TestAutomationRepository()
    private val useCase = GetAutomationAppsStateUseCase(context, UnconfinedTestDispatcher(), automationRepository)

    @Test
    fun `no state is known before the first refresh`() {
        assertTrue(useCase().value.isEmpty())
    }

    @Test
    fun `refresh gets the state of all apps`() = runTest {
        val status = AutomationAppStatus.NotInstalled(PACKAGE_NAME)
        automationRepository.getConnector(APP).testStatus = status

        useCase.refresh(withMessages = true)

        assertEquals(AutomationApp.entries.toSet(), useCase().value.keys)
        assertEquals(AutomationAppState(status = status, icon = null, messages = null), state())
    }

    @Test
    fun `refresh updates the known states`() = runTest {
        useCase.refresh(withMessages = false)
        assertEquals(AutomationAppStatus.Ready, state().status)

        automationRepository.getConnector(APP).testStatus = AutomationAppStatus.NotInstalled(PACKAGE_NAME)
        useCase.refresh(withMessages = false)

        assertEquals(AutomationAppStatus.NotInstalled(PACKAGE_NAME), state().status)
    }

    @Test
    fun `icon of the installed package is provided`() = runTest {
        val icon = ColorDrawable()
        shadowOf(context.packageManager).installPackage(PackageInfo().apply { packageName = PACKAGE_NAME })
        shadowOf(context.packageManager).setApplicationIcon(PACKAGE_NAME, icon)
        automationRepository.getConnector(APP).testPackage = PACKAGE_NAME

        useCase.refresh(withMessages = false)

        assertSame(icon, state().icon)
    }

    @Test
    fun `there is no icon for a package that is not visible any more`() = runTest {
        automationRepository.getConnector(APP).testPackage = PACKAGE_NAME

        useCase.refresh(withMessages = false)

        assertNull(state().icon)
    }

    @Test
    fun `messages are only requested when needed`() = runTest {
        val messages = listOf(AutomationMessage("Morning routine", "Home"))
        automationRepository.getConnector(APP).testMessages = messages

        useCase.refresh(withMessages = false)
        assertNull(state().messages)
        assertEquals(0, automationRepository.getConnector(APP).messagesRequestCount)

        useCase.refresh(withMessages = true)
        assertEquals(messages, state().messages)
    }

    private fun state(): AutomationAppState =
        useCase().value.getValue(APP)
}

private val APP = AutomationApp.entries.first()
private const val PACKAGE_NAME = "com.example.app"
