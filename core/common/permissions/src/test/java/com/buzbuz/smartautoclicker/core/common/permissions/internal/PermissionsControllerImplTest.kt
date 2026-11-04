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
package com.buzbuz.smartautoclicker.core.common.permissions.internal

import android.content.Context
import android.os.Build

import androidx.activity.ComponentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleObserver

import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.Permission
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.PermissionFlowStep
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.PermissionOverlay

import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot
import io.mockk.verify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class PermissionsControllerImplTest {

    private val mockContext: Context = mockk()
    private val activityObserver = slot<LifecycleObserver>()
    private val mockLifecycle: Lifecycle = mockk {
        every { addObserver(capture(activityObserver)) } just runs
        every { removeObserver(any()) } just runs
    }
    private val mockActivity: ComponentActivity = mockk {
        every { lifecycle } returns mockLifecycle
        every { isChangingConfigurations } returns false
    }

    private var allGrantedCount = 0
    private var mandatoryDeniedCount = 0

    private lateinit var controller: PermissionsControllerImpl

    @Before
    fun setUp() {
        controller = PermissionsControllerImpl(mockContext)
    }

    private fun mockPermission(
        isGranted: Boolean = false,
        isOptional: Boolean = false,
        isRequestedBefore: Boolean = false,
    ): Permission = mockk<PermissionOverlay> {
        every { checkIfGranted(any()) } returns isGranted
        every { this@mockk.isOptional } returns isOptional
        every { isOptionalAndRequestedBefore(any()) } returns (isOptional && isRequestedBefore)
    }

    private fun Permission.grant() {
        every { checkIfGranted(any()) } returns true
    }

    private fun recreateActivity() {
        every { mockActivity.isChangingConfigurations } returns true
        (activityObserver.captured as DefaultLifecycleObserver).onDestroy(mockActivity)
    }

    private fun startFlow(vararg permissions: Permission) {
        controller.startPermissionsUiFlow(
            activity = mockActivity,
            permissions = permissions.toList(),
            onAllGranted = { allGrantedCount++ },
            onMandatoryDenied = { mandatoryDeniedCount++ },
        )
    }

    @Test
    fun `nothing happens without permissions`() {
        startFlow()

        assertNull(controller.currentStep.value)
        assertEquals(0, allGrantedCount)
    }

    @Test
    fun `all granted is notified without any dialog when nothing is missing`() {
        startFlow(mockPermission(isGranted = true), mockPermission(isGranted = true))

        assertNull(controller.currentStep.value)
        assertEquals(1, allGrantedCount)
    }

    @Test
    fun `first missing permission is requested`() {
        val missing = mockPermission()

        startFlow(mockPermission(isGranted = true), missing)

        assertEquals(PermissionFlowStep.Request(missing), controller.currentStep.value)
        assertEquals(0, allGrantedCount)
    }

    @Test
    fun `next permission is requested once the current one is granted`() {
        val first = mockPermission()
        val second = mockPermission()
        startFlow(first, second)

        first.grant()
        controller.onPermissionDialogClosed()

        assertEquals(PermissionFlowStep.Request(second), controller.currentStep.value)
    }

    @Test
    fun `all granted is notified once the last permission is granted`() {
        val permission = mockPermission()
        startFlow(permission)

        permission.grant()
        controller.onPermissionDialogClosed()

        assertNull(controller.currentStep.value)
        assertEquals(1, allGrantedCount)
        assertEquals(0, mandatoryDeniedCount)
    }

    @Test
    fun `denied optional permission does not stop the flow`() {
        val optional = mockPermission(isOptional = true)
        val mandatory = mockPermission()
        startFlow(optional, mandatory)

        controller.onPermissionDialogClosed()

        assertEquals(PermissionFlowStep.Request(mandatory), controller.currentStep.value)
    }

    @Test
    fun `all granted is notified when the last optional permission is denied`() {
        startFlow(mockPermission(isOptional = true))

        controller.onPermissionDialogClosed()

        assertEquals(1, allGrantedCount)
    }

    @Test
    fun `optional permission already requested is skipped`() {
        val mandatory = mockPermission()

        startFlow(mockPermission(isOptional = true, isRequestedBefore = true), mandatory)

        assertEquals(PermissionFlowStep.Request(mandatory), controller.currentStep.value)
    }

    @Test
    fun `denied mandatory permission must be acknowledged`() {
        startFlow(mockPermission(), mockPermission())

        controller.onPermissionDialogClosed()

        assertEquals(PermissionFlowStep.MandatoryDenied, controller.currentStep.value)
        assertEquals(0, mandatoryDeniedCount)
    }

    @Test
    fun `acknowledging the denied mandatory permission ends the flow`() {
        startFlow(mockPermission(), mockPermission())
        controller.onPermissionDialogClosed()

        controller.onMandatoryDeniedAcknowledged()

        assertNull(controller.currentStep.value)
        assertEquals(1, mandatoryDeniedCount)
        assertEquals(0, allGrantedCount)
    }

    @Test
    fun `acknowledge is ignored while a permission is requested`() {
        val permission = mockPermission()
        startFlow(permission)

        controller.onMandatoryDeniedAcknowledged()

        assertEquals(PermissionFlowStep.Request(permission), controller.currentStep.value)
        assertEquals(0, mandatoryDeniedCount)
    }

    @Test
    fun `dialog closed is ignored without a requested permission`() {
        controller.onPermissionDialogClosed()

        assertNull(controller.currentStep.value)
    }

    @Test
    fun `destroying the activity cancels the flow without any callback`() {
        startFlow(mockPermission())

        (activityObserver.captured as DefaultLifecycleObserver).onDestroy(mockActivity)
        controller.onPermissionDialogClosed()

        assertNull(controller.currentStep.value)
        assertEquals(0, allGrantedCount)
        assertEquals(0, mandatoryDeniedCount)
    }

    @Test
    fun `recreating the activity keeps the current dialog`() {
        val permission = mockPermission()
        startFlow(permission)

        recreateActivity()

        assertEquals(PermissionFlowStep.Request(permission), controller.currentStep.value)
        verify { mockLifecycle.removeObserver(activityObserver.captured) }
    }

    @Test
    fun `flow continues without callback once the activity is recreated`() {
        val first = mockPermission()
        val second = mockPermission()
        startFlow(first, second)
        recreateActivity()

        first.grant()
        controller.onPermissionDialogClosed()
        assertEquals(PermissionFlowStep.Request(second), controller.currentStep.value)

        second.grant()
        controller.onPermissionDialogClosed()

        assertNull(controller.currentStep.value)
        assertEquals(0, allGrantedCount)
    }

    @Test
    fun `mandatory denial does not notify once the activity is recreated`() {
        startFlow(mockPermission())
        recreateActivity()

        controller.onPermissionDialogClosed()
        controller.onMandatoryDeniedAcknowledged()

        assertNull(controller.currentStep.value)
        assertEquals(0, mandatoryDeniedCount)
    }

    @Test
    fun `activity is not observed anymore once the flow is over`() {
        startFlow(mockPermission(isGranted = true))

        verify { mockLifecycle.removeObserver(activityObserver.captured) }
    }

    @Test
    fun `starting a new flow replaces the running one`() {
        val second = mockPermission()
        startFlow(mockPermission())

        var isSecondFlowGranted = false
        controller.startPermissionsUiFlow(mockActivity, listOf(second), onAllGranted = { isSecondFlowGranted = true })
        second.grant()
        controller.onPermissionDialogClosed()

        assertEquals(0, allGrantedCount)
        assertEquals(true, isSecondFlowGranted)
    }

    @Test
    fun `a new flow can be started from the result callback`() {
        val first = mockPermission()
        val second = mockPermission()
        controller.startPermissionsUiFlow(
            activity = mockActivity,
            permissions = listOf(first),
            onAllGranted = { startFlow(second) },
        )

        first.grant()
        controller.onPermissionDialogClosed()

        assertEquals(PermissionFlowStep.Request(second), controller.currentStep.value)
    }
}
