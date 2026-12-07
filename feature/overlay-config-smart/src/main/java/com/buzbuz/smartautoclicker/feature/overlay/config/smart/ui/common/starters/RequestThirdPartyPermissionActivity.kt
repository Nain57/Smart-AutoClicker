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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.starters

import android.content.Context
import android.content.Intent
import android.os.Bundle

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope

import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyApp
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyAppStatus
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyRepository
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.permissions.domain.PermissionsController
import com.buzbuz.smartautoclicker.core.common.permissions.ui.PermissionDialogHost
import com.buzbuz.smartautoclicker.core.ui.navigation.ActivityStarterDestination

import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Requests the permission missing to use a third party app, if there is one. */
@AndroidEntryPoint
class RequestThirdPartyPermissionActivity : ComponentActivity() {

    companion object {

        private const val EXTRA_APP = "com.buzbuz.smartautoclicker.feature.overlay.config.smart.EXTRA_THIRD_PARTY_APP"

        internal fun getStartIntent(context: Context, app: ThirdPartyApp): Intent =
            Intent(context, RequestThirdPartyPermissionActivity::class.java)
                .putExtra(EXTRA_APP, app.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }

    @Inject lateinit var permissionController: PermissionsController
    @Inject lateinit var thirdPartyRepository: ThirdPartyRepository
    @Inject lateinit var overlayBackStack: OverlayBackStack

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val appName = intent.getStringExtra(EXTRA_APP)
        val app = ThirdPartyApp.entries.find { it.name == appName }
        if (app == null) {
            finishActivity()
            return
        }

        setContent {
            KlickrTheme {
                PermissionDialogHost()
            }
        }

        lifecycleScope.launch { requestPermission(app) }
    }

    private suspend fun requestPermission(app: ThirdPartyApp) {
        val status = thirdPartyRepository.getConnector(app).getStatus()
        if (status !is ThirdPartyAppStatus.MissingPermission) {
            finishActivity()
            return
        }

        permissionController.startPermissionsUiFlow(
            this,
            listOf(status.permission),
            onAllGranted = ::finishActivity,
            onMandatoryDenied = ::finishActivity,
        )
    }

    private fun finishActivity() {
        // Nothing is popped if the user already went back with the menu
        overlayBackStack.popUpTo(inclusive = true) { it is ActivityStarterDestination }
        finish()
    }
}
