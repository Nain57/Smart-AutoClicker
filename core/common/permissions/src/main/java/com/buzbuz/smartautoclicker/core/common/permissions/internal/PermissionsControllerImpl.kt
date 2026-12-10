/*
 * Copyright (C) 2024 Kevin Buzeau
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
import android.util.Log

import androidx.activity.ComponentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner

import com.buzbuz.smartautoclicker.core.common.permissions.domain.PermissionsController
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.Permission
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.PermissionFlowStep

import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.scopes.ActivityRetainedScoped

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

/**
 * Requests a list of permissions to the user, one by one.
 * The steps of the flow are displayed by the PermissionDialogHost, that must be in the content of the activity.
 */
@ActivityRetainedScoped
internal class PermissionsControllerImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : PermissionsController {

    private val permissionsRequestedLeft: MutableSet<Permission> =
        mutableSetOf()

    private val _currentStep: MutableStateFlow<PermissionFlowStep?> =
        MutableStateFlow(null)
    internal val currentStep: StateFlow<PermissionFlowStep?> = _currentStep.asStateFlow()

    /** True when the user has explicitly asked for the permissions: none of them can be skipped. */
    private var isUserRequest: Boolean = false

    private var allGrantedCallback: (() -> Unit)? = null
    private var mandatoryDeniedCallback: (() -> Unit)? = null

    /**
     * The callbacks reference the activity starting the flow: they can't be called once it is destroyed.
     * The dialogs survive a configuration change, but the flow then ends without notifying its result.
     */
    private val activityObserver = object : DefaultLifecycleObserver {
        override fun onDestroy(owner: LifecycleOwner) {
            if ((owner as? ComponentActivity)?.isChangingConfigurations == true) {
                Log.i(TAG, "Activity is recreated, keeping permissions flow without its callbacks")
                clearCallbacks()
            } else {
                Log.i(TAG, "Activity is destroyed, cancelling permissions flow")
                clear()
            }
        }
    }
    private var activityLifecycle: Lifecycle? = null

    override fun startPermissionsUiFlow(
        activity: ComponentActivity,
        permissions: List<Permission>,
        onAllGranted: () -> Unit,
        onMandatoryDenied: (() -> Unit)?,
    ) {
        startFlow(activity, permissions, onAllGranted, onMandatoryDenied, isUserRequest = false)
    }

    override fun startPermissionUiFlow(activity: ComponentActivity, permission: Permission) {
        startFlow(activity, listOf(permission), onAllGranted = {}, onMandatoryDenied = null, isUserRequest = true)
    }

    private fun startFlow(
        activity: ComponentActivity,
        permissions: List<Permission>,
        onAllGranted: () -> Unit,
        onMandatoryDenied: (() -> Unit)?,
        isUserRequest: Boolean,
    ) {
        if (permissions.isEmpty()) return

        clear()
        this.isUserRequest = isUserRequest
        allGrantedCallback = onAllGranted
        mandatoryDeniedCallback = onMandatoryDenied
        activityLifecycle = activity.lifecycle.also { it.addObserver(activityObserver) }

        permissions.forEach { permission ->
            if (!permission.checkIfGranted(context)) permissionsRequestedLeft.add(permission)
        }

        Log.i(TAG, "Requesting missing permissions $permissions")

        handleNextPermission()
    }

    /** The dialog of the current permission is closed, by the user or because it isn't required any more. */
    internal fun onPermissionDialogClosed() {
        val permission = (_currentStep.value as? PermissionFlowStep.Request)?.permission ?: return

        val isGranted = permission.checkIfGranted(context)
        Log.i(TAG, "onPermissionDialogClosed: $permission isGranted=$isGranted")

        if (isGranted || permission.isOptional) handleNextPermission()
        else _currentStep.value = PermissionFlowStep.MandatoryDenied
    }

    /** The user has acknowledged the denial of a mandatory permission. */
    internal fun onMandatoryDeniedAcknowledged() {
        if (_currentStep.value != PermissionFlowStep.MandatoryDenied) return
        notifyMandatoryDenied()
    }

    private fun handleNextPermission() {
        // All granted ? We are good
        if (permissionsRequestedLeft.isEmpty()) {
            Log.i(TAG, "All permission are granted !")
            notifyAllGranted()
            return
        }

        // Take the next permission on the list
        val nextPermission = permissionsRequestedLeft.popFirst()

        // This permission is optional and has already been requested, skip it
        if (!isUserRequest && nextPermission.isOptionalAndRequestedBefore(context)) {
            Log.d(TAG, "Skipping already requested permission $nextPermission")
            handleNextPermission()
            return
        }

        // Show the dialog, its result is provided by onPermissionDialogClosed
        Log.i(TAG, "show permission dialog for $nextPermission")
        _currentStep.value = PermissionFlowStep.Request(nextPermission)
    }

    private fun notifyAllGranted() {
        val callback = allGrantedCallback
        clear()
        callback?.invoke()
    }

    private fun notifyMandatoryDenied() {
        val callback = mandatoryDeniedCallback
        clear()
        callback?.invoke()
    }

    private fun clear() {
        clearCallbacks()
        _currentStep.value = null
        permissionsRequestedLeft.clear()
        isUserRequest = false
    }

    private fun clearCallbacks() {
        activityLifecycle?.removeObserver(activityObserver)
        activityLifecycle = null
        allGrantedCallback = null
        mandatoryDeniedCallback = null
    }

    private fun MutableSet<Permission>.popFirst() : Permission =
        first().also(::remove)
}

private const val TAG = "PermissionsController"
