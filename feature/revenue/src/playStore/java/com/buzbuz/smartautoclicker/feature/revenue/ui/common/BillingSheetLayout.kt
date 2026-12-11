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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.revenue.R
import com.buzbuz.smartautoclicker.feature.revenue.domain.ProModePurchaseState

/**
 * Scrollable content of a billing sheet: the banner, the billing message and the buttons.
 *
 * @param isPurchased true to thank the user instead of explaining the pro mode.
 * @param notice displayed in place of the billing message, to warn the user about a purchase issue.
 * @param buttons the actions of the sheet, stacked under the message.
 */
@Composable
internal fun BillingSheetLayout(
    isPurchased: Boolean,
    modifier: Modifier = Modifier,
    notice: (@Composable () -> Unit)? = null,
    buttons: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = KlickrTheme.spacing.l),
    ) {
        BillingBanner()

        if (notice != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = KlickrTheme.spacing.xxl, vertical = KlickrTheme.spacing.xl),
            ) {
                notice()
            }
        } else {
            Text(
                text = stringResource(if (isPurchased) R.string.message_billing_success else R.string.message_billing),
                style = if (isPurchased) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.xl),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KlickrTheme.spacing.xxl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
            content = buttons,
        )
    }
}

@ComponentPreviews
@Composable
private fun BillingSheetLayoutPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            BillingSheetLayout(isPurchased = false) {
                OutlinedButton(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                    Text(text = stringResource(R.string.button_text_visit_github))
                }
                PurchaseProButton(
                    state = ProModePurchaseState.Available(price = "4,99 €"),
                    onBuyClicked = {},
                    onUnderstoodClicked = {},
                    onHelpClicked = {},
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
