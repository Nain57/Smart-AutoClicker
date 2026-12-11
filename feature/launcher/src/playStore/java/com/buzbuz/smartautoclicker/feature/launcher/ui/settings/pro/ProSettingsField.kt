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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.core.common.navigation.navigator.getRevenueNavigator
import com.buzbuz.smartautoclicker.core.ui.composable.pro.ProHelpDialog
import com.buzbuz.smartautoclicker.core.ui.composable.pro.openPlayStoreOrderHistory

/** The Pro field of the settings, wired to the purchase screens, Google Play and the help dialog. */
@Composable
internal fun ProSettingsField(
    state: ProFieldUiState,
    onCheckAgain: () -> Unit,
    getPurchaseInfo: () -> String?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showHelp by rememberSaveable { mutableStateOf(false) }

    val onBuy = dropUnlessResumed { context.getRevenueNavigator().startPurchaseActivity(context) }
    val onManage = dropUnlessResumed { context.openPlayStoreOrderHistory() }
    val actions = remember(context, onBuy, onManage, onCheckAgain, getPurchaseInfo) {
        ProFieldActions(
            onBuy = onBuy,
            onCheckAgain = onCheckAgain,
            onShowHelp = { showHelp = true },
            onManage = onManage,
            onCopyInfo = { context.copyPurchaseInfo(getPurchaseInfo()) },
        )
    }

    ProStatusField(state = state, actions = actions, modifier = modifier)

    if (showHelp) {
        ProHelpDialog(onDismiss = { showHelp = false })
    }
}
