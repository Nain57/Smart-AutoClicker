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
package com.buzbuz.smartautoclicker.feature.revenue.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.LoadableButton
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.ui.R as UiR
import com.buzbuz.smartautoclicker.feature.revenue.R
import com.buzbuz.smartautoclicker.feature.revenue.domain.ProModePurchaseState

/**
 * Starts the purchase of the pro mode, or closes the sheet once it is purchased.
 *
 * @param onBuyClicked called when the pro mode is available and the user wants to buy it.
 * @param onUnderstoodClicked called when the pro mode is purchased and the user acknowledged it.
 * @param onHelpClicked called when the pro mode is owned but not delivered, to explain how to get it.
 */
@Composable
internal fun PurchaseProButton(
    state: ProModePurchaseState,
    onBuyClicked: () -> Unit,
    onUnderstoodClicked: () -> Unit,
    onHelpClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        ProModePurchaseState.Loading -> LoadableButton(
            text = stringResource(R.string.button_text_buy_pro_loading),
            onClick = {},
            modifier = modifier,
            loading = true,
        )

        is ProModePurchaseState.Available -> LoadableButton(
            text = stringResource(R.string.button_text_buy_pro, state.price),
            onClick = onBuyClicked,
            modifier = modifier,
        )

        ProModePurchaseState.Pending -> LoadableButton(
            text = stringResource(R.string.button_text_buy_pro_pending),
            onClick = {},
            modifier = modifier,
            enabled = false,
        )

        is ProModePurchaseState.OwnedNotDelivered -> LoadableButton(
            text = stringResource(UiR.string.button_pro_help),
            onClick = onHelpClicked,
            modifier = modifier,
        )

        ProModePurchaseState.Unavailable -> LoadableButton(
            text = stringResource(R.string.button_text_buy_pro_error),
            onClick = {},
            modifier = modifier,
            enabled = false,
        )

        ProModePurchaseState.Purchased -> LoadableButton(
            text = stringResource(R.string.button_text_understood),
            onClick = onUnderstoodClicked,
            modifier = modifier,
        )
    }
}

@ComponentPreviews
@Composable
private fun PurchaseProButtonPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
            ) {
                listOf(
                    ProModePurchaseState.Loading,
                    ProModePurchaseState.Available(price = "4,99 €"),
                    ProModePurchaseState.Pending,
                    ProModePurchaseState.OwnedNotDelivered(isInstalledFromPlay = true),
                    ProModePurchaseState.Unavailable,
                    ProModePurchaseState.Purchased,
                ).forEach { state ->
                    PurchaseProButton(
                        state = state,
                        onBuyClicked = {},
                        onUnderstoodClicked = {},
                        onHelpClicked = {},
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
