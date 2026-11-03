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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.core.base.extensions.safeStartWebBrowserActivity
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.revenue.R
import com.buzbuz.smartautoclicker.feature.revenue.domain.ProModePurchaseState
import com.buzbuz.smartautoclicker.feature.revenue.ui.common.BillingSheetLayout
import com.buzbuz.smartautoclicker.feature.revenue.ui.common.PurchaseProButton

/**
 * Purchase of the pro mode, requested by the user from the settings.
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

    PurchaseProModeSheet(
        uiState = uiState,
        onGitHubClicked = dropUnlessResumed { context.safeStartWebBrowserActivity(GITHUB_URL) },
        onBuyClicked = { activity?.let(viewModel::launchPlayStoreBillingFlow) },
        onUnderstoodClicked = onDismiss,
    )
}

@Composable
internal fun PurchaseProModeSheet(
    uiState: ProModePurchaseState,
    onGitHubClicked: () -> Unit,
    onBuyClicked: () -> Unit,
    onUnderstoodClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BillingSheetLayout(
        isPurchased = uiState == ProModePurchaseState.Purchased,
        modifier = modifier,
    ) {
        OutlinedButton(onClick = onGitHubClicked, modifier = Modifier.fillMaxWidth()) {
            Text(text = stringResource(R.string.button_text_visit_github))
        }
        PurchaseProButton(
            state = uiState,
            onBuyClicked = onBuyClicked,
            onUnderstoodClicked = onUnderstoodClicked,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private const val GITHUB_URL = "https://github.com/Nain57/Smart-AutoClicker"

@ComponentPreviews
@Composable
private fun PurchaseProModeSheetPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            PurchaseProModeSheet(
                uiState = ProModePurchaseState.Purchased,
                onGitHubClicked = {},
                onBuyClicked = {},
                onUnderstoodClicked = {},
            )
        }
    }
}
