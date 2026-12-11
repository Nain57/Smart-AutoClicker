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
package com.buzbuz.smartautoclicker.feature.revenue.ui.purchase

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.core.base.extensions.safeStartWebBrowserActivity
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.OutlinedLoadableButton
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.ui.R as UiR
import com.buzbuz.smartautoclicker.core.ui.composable.pro.ProHelpDialog
import com.buzbuz.smartautoclicker.feature.revenue.R
import com.buzbuz.smartautoclicker.feature.revenue.domain.ProModePurchaseState
import com.buzbuz.smartautoclicker.feature.revenue.ui.common.BillingSheetLayout
import com.buzbuz.smartautoclicker.feature.revenue.ui.common.OwnedNotDeliveredNotice
import com.buzbuz.smartautoclicker.feature.revenue.ui.common.PurchaseProButton

/**
 * Purchase of the pro mode, requested by the user from the settings.
 * When Google Play says it is already owned but doesn't deliver it, explains how to get it instead of buying again.
 *
 * @param onDismiss hides the sheet, once the user acknowledged the purchase.
 */
@Composable
internal fun PurchaseProModeScreen(
    onDismiss: () -> Unit,
    viewModel: PurchaseProModeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val context = LocalContext.current

    var showProHelp by rememberSaveable { mutableStateOf(false) }

    PurchaseProModeSheet(
        uiState = uiState,
        onGitHubClicked = dropUnlessResumed { context.safeStartWebBrowserActivity(GITHUB_URL) },
        onBuyClicked = { activity?.let(viewModel::launchPlayStoreBillingFlow) },
        onUnderstoodClicked = onDismiss,
        onHelpClicked = { showProHelp = true },
        onCheckAgainClicked = viewModel::checkPurchasesAgain,
    )

    if (showProHelp) {
        ProHelpDialog(onDismiss = { showProHelp = false })
    }
}

@Composable
internal fun PurchaseProModeSheet(
    uiState: PurchaseProModeUiState,
    onGitHubClicked: () -> Unit,
    onBuyClicked: () -> Unit,
    onUnderstoodClicked: () -> Unit,
    onHelpClicked: () -> Unit,
    onCheckAgainClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ownedNotDelivered = uiState.purchase as? ProModePurchaseState.OwnedNotDelivered

    BillingSheetLayout(
        isPurchased = uiState.purchase == ProModePurchaseState.Purchased,
        modifier = modifier,
        notice = ownedNotDelivered?.let { state ->
            {
                OwnedNotDeliveredNotice(
                    isInstalledFromPlay = state.isInstalledFromPlay,
                    checkResult = uiState.check.toResultText(),
                )
            }
        },
    ) {
        if (ownedNotDelivered != null) {
            OutlinedLoadableButton(
                text = stringResource(UiR.string.button_pro_check_again),
                onClick = onCheckAgainClicked,
                modifier = Modifier.fillMaxWidth(),
                loading = uiState.check == PurchaseCheckState.CHECKING,
            )
        } else {
            OutlinedButton(onClick = onGitHubClicked, modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(R.string.button_text_visit_github))
            }
        }
        PurchaseProButton(
            state = uiState.purchase,
            onBuyClicked = onBuyClicked,
            onUnderstoodClicked = onUnderstoodClicked,
            onHelpClicked = onHelpClicked,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PurchaseCheckState.toResultText(): String? =
    when (this) {
        PurchaseCheckState.PLAY_UNREACHABLE -> stringResource(UiR.string.field_pro_check_play_unreachable)
        PurchaseCheckState.STILL_NOT_DELIVERED -> stringResource(UiR.string.field_pro_check_still_not_found)
        PurchaseCheckState.IDLE, PurchaseCheckState.CHECKING -> null
    }

private const val GITHUB_URL = "https://github.com/Nain57/Smart-AutoClicker"

@ComponentPreviews
@Composable
private fun PurchaseProModeSheetPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            PurchaseProModeSheet(
                uiState = PurchaseProModeUiState(
                    purchase = ProModePurchaseState.OwnedNotDelivered(isInstalledFromPlay = true),
                    check = PurchaseCheckState.STILL_NOT_DELIVERED,
                ),
                onGitHubClicked = {},
                onBuyClicked = {},
                onUnderstoodClicked = {},
                onHelpClicked = {},
                onCheckAgainClicked = {},
            )
        }
    }
}
