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
package com.buzbuz.smartautoclicker.feature.revenue.ui.paywall

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.OutlinedLoadableButton
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.ui.composable.pro.ProHelpDialog
import com.buzbuz.smartautoclicker.feature.revenue.R
import com.buzbuz.smartautoclicker.feature.revenue.domain.ProModePurchaseState
import com.buzbuz.smartautoclicker.feature.revenue.ui.common.BillingBanner
import com.buzbuz.smartautoclicker.feature.revenue.ui.common.BillingSheetLayout
import com.buzbuz.smartautoclicker.feature.revenue.ui.common.OwnedNotDeliveredNotice
import com.buzbuz.smartautoclicker.feature.revenue.ui.common.PurchaseProButton

/**
 * Displayed when starting a scenario without the pro mode: the user can start a trial, watch an ad or buy the pro mode.
 *
 * @param onDismiss hides the sheet, once the user made a choice or the paywall isn't required.
 */
@Composable
internal fun PaywallScreen(
    onDismiss: () -> Unit,
    viewModel: PaywallViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val context = LocalContext.current
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    var showProHelp by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.loadAdIfNeeded(context) }
    LaunchedEffect(uiState) {
        if (uiState == PaywallUiState.Finished) currentOnDismiss()
    }

    PaywallSheet(
        uiState = uiState,
        onTrialClicked = viewModel::requestTrial,
        onWatchAdClicked = { activity?.let(viewModel::showAd) },
        onBuyClicked = { activity?.let(viewModel::launchPlayStoreBillingFlow) },
        onUnderstoodClicked = onDismiss,
        onHelpClicked = { showProHelp = true },
    )

    if (showProHelp) {
        ProHelpDialog(onDismiss = { showProHelp = false })
    }
}

@Composable
internal fun PaywallSheet(
    uiState: PaywallUiState,
    onTrialClicked: () -> Unit,
    onWatchAdClicked: () -> Unit,
    onBuyClicked: () -> Unit,
    onUnderstoodClicked: () -> Unit,
    onHelpClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        is PaywallUiState.NotPurchased -> BillingSheetLayout(
            isPurchased = false,
            modifier = modifier,
            notice = (uiState.purchase as? ProModePurchaseState.OwnedNotDelivered)?.let { state ->
                { OwnedNotDeliveredNotice(isInstalledFromPlay = state.isInstalledFromPlay, checkResult = null) }
            },
        ) {
            OutlinedLoadableButton(
                text = stringResource(R.string.button_text_trial, uiState.trial.durationMinutes),
                onClick = onTrialClicked,
                modifier = Modifier.fillMaxWidth(),
                enabled = uiState.trial.enabled,
            )
            OutlinedLoadableButton(
                text = stringResource(
                    when (uiState.ad) {
                        AdButtonUiState.LOADING -> R.string.button_text_watch_ad_loading
                        AdButtonUiState.ERROR -> R.string.button_text_watch_ad_error
                        AdButtonUiState.READY,
                        AdButtonUiState.DISABLED -> R.string.button_text_watch_ad
                    }
                ),
                onClick = onWatchAdClicked,
                modifier = Modifier.fillMaxWidth(),
                enabled = uiState.ad == AdButtonUiState.READY || uiState.ad == AdButtonUiState.LOADING,
                loading = uiState.ad == AdButtonUiState.LOADING,
            )
            PurchaseProButton(
                state = uiState.purchase,
                onBuyClicked = onBuyClicked,
                onUnderstoodClicked = onUnderstoodClicked,
                onHelpClicked = onHelpClicked,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        PaywallUiState.Purchased -> BillingSheetLayout(isPurchased = true, modifier = modifier) {
            PurchaseProButton(
                state = ProModePurchaseState.Purchased,
                onBuyClicked = onBuyClicked,
                onUnderstoodClicked = onUnderstoodClicked,
                onHelpClicked = onHelpClicked,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        PaywallUiState.Loading,
        PaywallUiState.AdWatched,
        PaywallUiState.Finished -> PaywallProgress(
            isAdWatched = uiState == PaywallUiState.AdWatched,
            modifier = modifier,
        )
    }
}

@Composable
private fun PaywallProgress(isAdWatched: Boolean, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        BillingBanner()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = PROGRESS_MIN_HEIGHT)
                .padding(KlickrTheme.spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xl, Alignment.CenterVertically),
        ) {
            AnimatedVisibility(visible = isAdWatched, enter = fadeIn()) {
                Text(
                    text = stringResource(R.string.header_starting_detection),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                )
            }
            CircularProgressIndicator()
        }
    }
}

private val PROGRESS_MIN_HEIGHT = 240.dp

@ComponentPreviews
@Composable
private fun PaywallSheetPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            PaywallSheet(
                uiState = PaywallUiState.NotPurchased(
                    trial = TrialButtonUiState(durationMinutes = 30, enabled = true),
                    ad = AdButtonUiState.LOADING,
                    purchase = ProModePurchaseState.Available(price = "4,99 €"),
                ),
                onTrialClicked = {},
                onWatchAdClicked = {},
                onBuyClicked = {},
                onUnderstoodClicked = {},
                onHelpClicked = {},
            )
        }
    }
}
