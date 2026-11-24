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
package com.buzbuz.smartautoclicker.core.common.permissions.ui

import android.content.Context

import androidx.activity.result.ActivityResultLauncher

import com.buzbuz.smartautoclicker.core.common.permissions.R
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.Permission
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.PermissionAccessibilityService
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.PermissionFlowStep
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.PermissionOverlay
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.PermissionPostNotification
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.PermissionTaskerRunTasks
import com.buzbuz.smartautoclicker.core.common.permissions.internal.PermissionsControllerImpl

import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PermissionDialogViewModelTest {

    private val mockContext: Context = mockk()
    private val mockLauncher: ActivityResultLauncher<String> = mockk()

    private val currentStep = MutableStateFlow<PermissionFlowStep?>(null)
    private val mockPermissionsController: PermissionsControllerImpl = mockk {
        every { this@mockk.currentStep } returns this@PermissionDialogViewModelTest.currentStep
        every { onPermissionDialogClosed() } just runs
        every { onMandatoryDeniedAcknowledged() } just runs
    }

    private lateinit var viewModel: PermissionDialogViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = PermissionDialogViewModel(mockPermissionsController)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun requestPermission(
        isGranted: Boolean = false,
        isOptional: Boolean = false,
        isOptionalAndRequestedBefore: Boolean = false,
    ): Permission {
        val permission = mockk<PermissionOverlay> {
            every { checkIfGranted(any()) } returns isGranted
            every { this@mockk.isOptional } returns isOptional
            every { isOptionalAndRequestedBefore(any()) } returns isOptionalAndRequestedBefore
            every { startRequestFlowIfNeeded(any(), any()) } returns true
        }
        currentStep.value = PermissionFlowStep.Request(permission)
        return permission
    }

    @Test
    fun `hidden without a running flow`() {
        assertEquals(PermissionDialogUiState.Hidden, viewModel.uiState.value)
    }

    @Test
    fun `overlay permission request`() {
        currentStep.value = PermissionFlowStep.Request(mockk<PermissionOverlay>())

        assertEquals(
            PermissionDialogUiState.Request(
                titleRes = R.string.dialog_title_permission_overlay,
                descriptionRes = R.string.message_permission_desc_overlay,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `tasker permission request`() {
        currentStep.value = PermissionFlowStep.Request(mockk<PermissionTaskerRunTasks>())

        assertEquals(
            PermissionDialogUiState.Request(
                titleRes = R.string.dialog_title_permission_tasker,
                descriptionRes = R.string.message_permission_desc_tasker,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `accessibility permission request`() {
        currentStep.value = PermissionFlowStep.Request(mockk<PermissionAccessibilityService>())

        assertEquals(
            PermissionDialogUiState.Request(
                titleRes = R.string.dialog_title_permission_accessibility,
                descriptionRes = R.string.message_permission_desc_accessibility,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `notification permission request`() {
        currentStep.value = PermissionFlowStep.Request(mockk<PermissionPostNotification>())

        assertEquals(
            PermissionDialogUiState.Request(
                titleRes = R.string.dialog_title_permission_notification,
                descriptionRes = R.string.message_permission_desc_notification,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `mandatory permission denied`() {
        currentStep.value = PermissionFlowStep.MandatoryDenied

        assertEquals(PermissionDialogUiState.MandatoryDenied, viewModel.uiState.value)
    }

    @Test
    fun `hidden again once the flow is over`() {
        requestPermission()

        currentStep.value = null

        assertEquals(PermissionDialogUiState.Hidden, viewModel.uiState.value)
    }

    @Test
    fun `request click starts the request flow of the current permission`() {
        val permission = requestPermission()

        viewModel.onRequestPermissionClicked(mockContext, mockLauncher)

        verify { permission.startRequestFlowIfNeeded(mockContext, mockLauncher) }
        verify(exactly = 0) { mockPermissionsController.onPermissionDialogClosed() }
    }

    @Test
    fun `deny click closes the dialog`() {
        requestPermission()

        viewModel.onDenyPermissionClicked()

        verify { mockPermissionsController.onPermissionDialogClosed() }
    }

    @Test
    fun `android permission granted closes the dialog`() {
        requestPermission()

        viewModel.onAndroidPermissionResult(isGranted = true)

        verify { mockPermissionsController.onPermissionDialogClosed() }
    }

    @Test
    fun `android permission denied closes the dialog of an optional permission`() {
        requestPermission(isOptional = true)

        viewModel.onAndroidPermissionResult(isGranted = false)

        verify { mockPermissionsController.onPermissionDialogClosed() }
    }

    @Test
    fun `android permission denied keeps the dialog of a mandatory permission`() {
        requestPermission()

        viewModel.onAndroidPermissionResult(isGranted = false)

        verify(exactly = 0) { mockPermissionsController.onPermissionDialogClosed() }
    }

    @Test
    fun `resuming with the permission granted closes the dialog`() {
        requestPermission(isGranted = true)

        viewModel.onResumed(mockContext)

        verify { mockPermissionsController.onPermissionDialogClosed() }
    }

    @Test
    fun `resuming after requesting an optional permission closes the dialog`() {
        requestPermission(isOptional = true, isOptionalAndRequestedBefore = true)

        viewModel.onResumed(mockContext)

        verify { mockPermissionsController.onPermissionDialogClosed() }
    }

    @Test
    fun `resuming with the permission still missing keeps the dialog`() {
        requestPermission()

        viewModel.onResumed(mockContext)

        verify(exactly = 0) { mockPermissionsController.onPermissionDialogClosed() }
    }

    @Test
    fun `resuming without a requested permission does nothing`() {
        currentStep.value = PermissionFlowStep.MandatoryDenied

        viewModel.onResumed(mockContext)

        verify(exactly = 0) { mockPermissionsController.onPermissionDialogClosed() }
    }

    @Test
    fun `mandatory denied acknowledge is forwarded`() {
        currentStep.value = PermissionFlowStep.MandatoryDenied

        viewModel.onMandatoryDeniedAcknowledged()

        verify { mockPermissionsController.onMandatoryDeniedAcknowledged() }
    }
}
