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
package com.buzbuz.smartautoclicker.localservice.projection

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.util.Log
import android.widget.Toast

import androidx.activity.compose.setContent
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

import com.buzbuz.smartautoclicker.R
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.display.recorder.createScreenCaptureIntentCompat
import com.buzbuz.smartautoclicker.core.settings.domain.SettingsRepository
import com.buzbuz.smartautoclicker.core.ui.errors.NoMediaProjectionDialog

import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Shows the MediaProjection consent for a scenario switch started from the overlay, and gives its result to the
 * [MediaProjectionConsentRequester]. Not exported, it is started with its class: safe with the obfuscated builds.
 */
@AndroidEntryPoint
class MediaProjectionConsentActivity : AppCompatActivity() {

    companion object {
        fun getStartIntent(context: Context): Intent =
            Intent(context, MediaProjectionConsentActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }

    @Inject lateinit var consentRequester: MediaProjectionConsentRequester
    @Inject lateinit var settingsRepository: SettingsRepository

    // Registered on each creation, unlike MediaProjectionRequest listeners: the result reaches a recreated activity.
    private val projectionLauncher: ActivityResultLauncher<Intent> =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult(), ::onProjectionResult)

    private var isUnsupportedDeviceDialogVisible by mutableStateOf(false)
    private var isResultSent: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            KlickrTheme {
                if (isUnsupportedDeviceDialogVisible) NoMediaProjectionDialog(onDismissed = { finishWithResult(null) })
            }
        }

        if (savedInstanceState == null) requestProjection()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) sendResult(null)
    }

    private fun requestProjection() {
        val projectionManager = getSystemService(MediaProjectionManager::class.java)

        // Some devices have an invalid projection dialog component, see MediaProjectionRequest
        try {
            projectionLauncher.launch(
                projectionManager.createScreenCaptureIntentCompat(settingsRepository.isEntireScreenCaptureForced())
            )
        } catch (ex: Exception) {
            Log.e(TAG, "Can't start projection permission screen", ex)
            isUnsupportedDeviceDialogVisible = true
        }
    }

    private fun onProjectionResult(result: ActivityResult) {
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            finishWithResult(MediaProjectionConsent(result.resultCode, data))
        } else {
            Toast.makeText(this, R.string.toast_denied_screen_sharing_permission, Toast.LENGTH_SHORT).show()
            finishWithResult(null)
        }
    }

    private fun finishWithResult(consent: MediaProjectionConsent?) {
        sendResult(consent)
        finish()
    }

    private fun sendResult(consent: MediaProjectionConsent?) {
        if (isResultSent) return
        isResultSent = true
        consentRequester.onConsentResult(consent)
    }
}

private const val TAG = "MediaProjectionConsentActivity"
