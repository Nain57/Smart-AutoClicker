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
package com.buzbuz.smartautoclicker.feature.revenue.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope

import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.revenue.ui.paywall.PaywallScreen
import com.buzbuz.smartautoclicker.feature.revenue.ui.purchase.PurchaseProModeScreen

import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/** The sheets displayed by the [BillingActivity]. */
internal enum class BillingSheet {
    /** Asks the user to watch an ad, start a trial or buy the pro mode before starting a scenario. */
    PAYWALL,
    /** Purchase of the pro mode. */
    PURCHASE,
}

@AndroidEntryPoint
internal class BillingActivity : ComponentActivity() {

    companion object {

        private const val EXTRA_SHEET =
            "com.buzbuz.smartautoclicker.feature.revenue.ui.EXTRA_BILLING_SHEET"

        fun getStartIntent(context: Context, sheet: BillingSheet): Intent =
            Intent(context, BillingActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(EXTRA_SHEET, sheet.name)
    }

    private val viewModel: BillingActivityViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val extra = intent?.getStringExtra(EXTRA_SHEET)
        val sheet = BillingSheet.entries.find { it.name == extra }
        if (sheet == null) {
            Log.e(TAG, "Invalid sheet $extra")
            finish()
            return
        }

        setContent {
            KlickrTheme {
                BillingBottomSheet(
                    // The paywall blocks the scenario start, it shouldn't be dismissed by mistake
                    dismissOnClickOutside = sheet != BillingSheet.PAYWALL,
                    onDismissed = ::finish,
                ) { dismiss ->
                    when (sheet) {
                        BillingSheet.PAYWALL -> PaywallScreen(onDismiss = dismiss)
                        BillingSheet.PURCHASE -> PurchaseProModeScreen(onDismiss = dismiss)
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPurchaseState()
    }
}

/**
 * Expanded, non draggable sheet, as the content scrolls.
 *
 * @param dismissOnClickOutside true to dismiss the sheet when the scrim is clicked.
 * @param onDismissed called once the sheet is hidden.
 * @param content the content of the sheet, with the method hiding it with an animation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BillingBottomSheet(
    dismissOnClickOutside: Boolean,
    onDismissed: () -> Unit,
    content: @Composable (dismiss: () -> Unit) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val dismiss: () -> Unit = {
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismissed() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissed,
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        dragHandle = null,
        properties = ModalBottomSheetProperties(
            shouldDismissOnBackPress = true,
            shouldDismissOnClickOutside = dismissOnClickOutside,
        ),
    ) {
        content(dismiss)
    }
}

private const val TAG = "BillingActivity"
