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
package com.buzbuz.smartautoclicker.feature.launcher.ui.settings.pro

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.OutlinedLoadableButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SelectorField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.TitleAndDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.ProPurchase
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.ProStatus
import com.buzbuz.smartautoclicker.core.ui.composable.pro.proMissingPurchaseCauseText
import com.buzbuz.smartautoclicker.core.ui.R as UiR
import com.buzbuz.smartautoclicker.feature.launcher.R

import java.text.DateFormat
import java.util.Date

@Immutable
internal class ProFieldActions(
    val onBuy: () -> Unit,
    val onCheckAgain: () -> Unit,
    val onShowHelp: () -> Unit,
    val onManage: () -> Unit,
    val onCopyInfo: () -> Unit,
)

/** Displays the state of the Pro purchase, with the actions available to the user for this state. */
@Composable
internal fun ProStatusField(
    state: ProFieldUiState,
    actions: ProFieldActions,
    modifier: Modifier = Modifier,
) {
    val status = state.status
    if (status is ProStatus.NotPurchased) {
        SelectorField(
            title = stringResource(R.string.field_remove_ads),
            description = FieldDescription.Single(status.price),
            onClick = actions.onBuy,
            modifier = modifier,
        )
        return
    }

    val dateFormat = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }
    val content = status.toContent { timeMs -> dateFormat.format(Date(timeMs)) }
    val isCheckable = ProAction.CHECK_AGAIN in content.actions || ProAction.RETRY in content.actions

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = KlickrTheme.spacing.m),
        verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs),
    ) {
        TitleAndDescription(
            title = content.title,
            description = content.description?.let(FieldDescription::Single),
            isError = content.isWarning,
        )

        val checkResult = if (isCheckable) state.check.toResultText() else null
        if (checkResult != null) {
            Text(
                text = checkResult,
                style = KlickrTheme.typography.fieldDescription,
                color = MaterialTheme.colorScheme.error,
            )
        }

        if (content.actions.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s)) {
                content.actions.forEach { action ->
                    ProActionButton(
                        action = action,
                        price = (status as? ProStatus.Revoked)?.price,
                        isChecking = state.check == ProCheckState.CHECKING,
                        actions = actions,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProActionButton(action: ProAction, price: String?, isChecking: Boolean, actions: ProFieldActions) {
    when (action) {
        ProAction.CHECK_AGAIN, ProAction.RETRY -> OutlinedLoadableButton(
            text = stringResource(
                if (action == ProAction.RETRY) R.string.button_pro_retry else UiR.string.button_pro_check_again
            ),
            onClick = actions.onCheckAgain,
            loading = isChecking,
        )
        ProAction.BUY -> TextButton(onClick = actions.onBuy) {
            Text(
                if (price != null) stringResource(R.string.button_pro_buy_with_price, price)
                else stringResource(R.string.button_pro_buy)
            )
        }
        ProAction.HELP -> TextButton(onClick = actions.onShowHelp) {
            Text(stringResource(UiR.string.button_pro_help))
        }
        ProAction.MANAGE -> TextButton(onClick = actions.onManage) { Text(stringResource(R.string.button_pro_manage)) }
        ProAction.COPY_INFO -> TextButton(onClick = actions.onCopyInfo) {
            Text(stringResource(R.string.button_pro_copy_info))
        }
    }
}

private enum class ProAction { CHECK_AGAIN, RETRY, HELP, MANAGE, COPY_INFO, BUY }

private class ProFieldContent(
    val title: String,
    val description: String?,
    val isWarning: Boolean = false,
    val actions: List<ProAction> = emptyList(),
)

@Composable
private fun ProStatus.toContent(formatDate: (Long) -> String): ProFieldContent {
    val proTitle = stringResource(R.string.field_pro_title)

    return when (this) {
        is ProStatus.Verified -> ProFieldContent(
            title = proTitle,
            description = lines(
                stringResource(R.string.field_pro_verified),
                purchase?.purchaseTimeMs?.let { stringResource(R.string.field_pro_purchase_date, formatDate(it)) },
            ),
            actions = listOf(ProAction.MANAGE, ProAction.COPY_INFO),
        )

        is ProStatus.Cached -> ProFieldContent(
            title = proTitle,
            description = lines(
                purchase?.purchaseTimeMs?.let { stringResource(R.string.field_pro_purchase_date, formatDate(it)) },
                lastVerifiedMs?.let { stringResource(R.string.field_pro_last_verified, formatDate(it)) }
                    ?: stringResource(R.string.field_pro_not_verified_yet),
            ),
            actions = listOf(ProAction.COPY_INFO),
        )

        is ProStatus.GracePeriod -> ProFieldContent(
            title = stringResource(R.string.field_pro_grace_period_title),
            description = lines(
                stringResource(R.string.field_pro_grace_period_desc, formatDate(graceEndMs)),
                proMissingPurchaseCauseText(isInstalledFromPlay),
            ),
            isWarning = true,
            actions = listOf(ProAction.CHECK_AGAIN, ProAction.HELP, ProAction.COPY_INFO),
        )

        is ProStatus.Revoked -> ProFieldContent(
            title = stringResource(R.string.field_pro_revoked_title),
            description = lines(
                stringResource(R.string.field_pro_revoked_desc),
                proMissingPurchaseCauseText(isInstalledFromPlay),
            ),
            isWarning = true,
            actions = buildList {
                addAll(listOf(ProAction.CHECK_AGAIN, ProAction.HELP))
                if (price != null) add(ProAction.BUY)
            },
        )

        ProStatus.PaymentPending -> ProFieldContent(
            title = proTitle,
            description = stringResource(R.string.field_pro_payment_pending),
        )

        is ProStatus.Finalizing -> ProFieldContent(
            title = proTitle,
            description = stringResource(
                if (isAcknowledgeFailing) R.string.field_pro_finalizing_failing else R.string.field_pro_finalizing
            ),
            isWarning = isAcknowledgeFailing,
            actions = listOf(ProAction.RETRY),
        )

        is ProStatus.OwnedNotDelivered -> ProFieldContent(
            title = stringResource(UiR.string.field_pro_owned_not_delivered_title),
            description = lines(
                stringResource(UiR.string.field_pro_owned_not_delivered_desc),
                proMissingPurchaseCauseText(isInstalledFromPlay),
            ),
            isWarning = true,
            actions = listOf(ProAction.CHECK_AGAIN, ProAction.HELP),
        )

        is ProStatus.BillingUnavailable -> ProFieldContent(
            title = proTitle,
            description = stringResource(
                if (isVerifying) R.string.field_pro_checking else R.string.field_pro_billing_unavailable
            ),
            actions = if (isVerifying) emptyList() else listOf(ProAction.CHECK_AGAIN),
        )

        ProStatus.Error -> ProFieldContent(
            title = proTitle,
            description = stringResource(R.string.field_pro_error),
            isWarning = true,
            actions = listOf(ProAction.CHECK_AGAIN, ProAction.COPY_INFO),
        )

        is ProStatus.NotPurchased,
        ProStatus.NotAvailable -> throw IllegalArgumentException("$this has no Pro field content")
    }
}

@Composable
private fun ProCheckState.toResultText(): String? =
    when (this) {
        ProCheckState.PLAY_UNREACHABLE -> stringResource(UiR.string.field_pro_check_play_unreachable)
        ProCheckState.STILL_NOT_FOUND -> stringResource(UiR.string.field_pro_check_still_not_found)
        ProCheckState.IDLE, ProCheckState.CHECKING -> null
    }

private fun lines(vararg lines: String?): String? =
    lines.filterNotNull().joinToString(separator = "\n").ifEmpty { null }

@ComponentPreviews
@Composable
private fun ProStatusFieldPreview() {
    val purchase = ProPurchase(orderId = "GPA.1234-5678-9012-34567", purchaseTimeMs = 1_760_000_000_000)
    val actions = ProFieldActions({}, {}, {}, {}, {})

    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(modifier = Modifier.padding(KlickrTheme.spacing.l)) {
                listOf(
                    ProFieldUiState(ProStatus.Verified(purchase), ProCheckState.IDLE),
                    ProFieldUiState(
                        status = ProStatus.GracePeriod(
                            purchase = purchase,
                            lastVerifiedMs = 1_762_000_000_000,
                            missingSinceMs = 1_764_000_000_000,
                            graceEndMs = 1_766_592_000_000,
                            isInstalledFromPlay = true,
                        ),
                        check = ProCheckState.STILL_NOT_FOUND,
                    ),
                    ProFieldUiState(ProStatus.Finalizing(purchase, isAcknowledgeFailing = true), ProCheckState.CHECKING),
                    ProFieldUiState(ProStatus.NotPurchased(price = "4,99 €"), ProCheckState.IDLE),
                ).forEachIndexed { index, state ->
                    if (index != 0) HorizontalFieldDivider()
                    ProStatusField(state = state, actions = actions)
                }
            }
        }
    }
}
