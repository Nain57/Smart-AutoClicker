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
package com.buzbuz.smartautoclicker.feature.launcher.ui.settings.permissions

import androidx.activity.ComponentActivity

import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.ServicePermission
import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.ServicePermissionState
import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.ServicePermissionsUseCase

import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class PermissionsViewModelTest {

    private val mockServicePermissions: ServicePermissionsUseCase = mockk()

    private lateinit var viewModel: PermissionsViewModel

    @Before
    fun setUp() {
        every { mockServicePermissions.getStates() } returns allGranted
        viewModel = PermissionsViewModel(mockServicePermissions)
    }

    @Test
    fun `uiState contains the permissions states`() {
        assertEquals(allGranted, viewModel.uiState.value)
    }

    @Test
    fun `refresh reads the permissions states again`() {
        val states = listOf(ServicePermissionState(ServicePermission.OVERLAY, isGranted = false))
        every { mockServicePermissions.getStates() } returns states

        viewModel.refresh()

        assertEquals(states, viewModel.uiState.value)
    }

    @Test
    fun `requestPermission starts the request of the permission`() {
        val activity: ComponentActivity = mockk()
        justRun { mockServicePermissions.request(any(), any()) }

        viewModel.requestPermission(activity, ServicePermission.NOTIFICATION)

        verify(exactly = 1) { mockServicePermissions.request(activity, ServicePermission.NOTIFICATION) }
    }

    private val allGranted: List<ServicePermissionState> =
        ServicePermission.entries.map { ServicePermissionState(it, isGranted = true) }
}
