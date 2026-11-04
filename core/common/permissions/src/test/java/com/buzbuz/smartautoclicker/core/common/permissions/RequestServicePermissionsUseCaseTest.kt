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
package com.buzbuz.smartautoclicker.core.common.permissions

import android.content.ComponentName
import androidx.activity.ComponentActivity

import com.buzbuz.smartautoclicker.core.base.data.AppComponentsProvider
import com.buzbuz.smartautoclicker.core.common.permissions.domain.PermissionsController
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.Permission
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.PermissionAccessibilityService
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.PermissionOverlay
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.PermissionPostNotification
import com.buzbuz.smartautoclicker.core.common.permissions.domain.usecase.RequestServicePermissionsUseCase

import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test

class RequestServicePermissionsUseCaseTest {

    private val serviceComponentName: ComponentName = mockk()
    private val mockAppComponentsProvider: AppComponentsProvider = mockk {
        every { klickrServiceComponentName } returns serviceComponentName
    }
    private val mockPermissionsController: PermissionsController = mockk()
    private val mockActivity: ComponentActivity = mockk()

    private val permissions = slot<List<Permission>>()
    private val onAllGranted = slot<() -> Unit>()
    private var onMandatoryDenied: (() -> Unit)? = null

    private lateinit var useCase: RequestServicePermissionsUseCase

    @Before
    fun setUp() {
        every {
            mockPermissionsController.startPermissionsUiFlow(
                activity = any(),
                permissions = capture(permissions),
                onAllGranted = capture(onAllGranted),
                onMandatoryDenied = any(),
            )
        } answers {
            onMandatoryDenied = arg(3)
        }

        useCase = RequestServicePermissionsUseCase(mockAppComponentsProvider, mockPermissionsController)
    }

    @Test
    fun `requests overlay, accessibility service and optional notification permissions`() {
        val isServiceRunning = { true }

        useCase(mockActivity, isServiceRunning, onAllGranted = {})

        assertEquals(
            listOf(
                PermissionOverlay(),
                PermissionAccessibilityService(serviceComponentName, isServiceRunning),
                PermissionPostNotification(optional = true),
            ),
            permissions.captured,
        )
    }

    @Test
    fun `starts the flow from the activity`() {
        useCase(mockActivity, isServiceRunning = { true }, onAllGranted = {})

        verify { mockPermissionsController.startPermissionsUiFlow(mockActivity, any(), any(), any()) }
    }

    @Test
    fun `forwards the result callbacks`() {
        val allGranted: () -> Unit = {}
        val mandatoryDenied: () -> Unit = {}

        useCase(mockActivity, isServiceRunning = { true }, onAllGranted = allGranted, onMandatoryDenied = mandatoryDenied)

        assertSame(allGranted, onAllGranted.captured)
        assertSame(mandatoryDenied, onMandatoryDenied)
    }

    @Test
    fun `mandatory denied callback is optional`() {
        useCase(mockActivity, isServiceRunning = { true }, onAllGranted = {})

        assertNull(onMandatoryDenied)
    }
}
