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
package com.buzbuz.smartautoclicker.feature.revenue.navigation

import android.content.Context
import com.buzbuz.smartautoclicker.core.common.navigation.navigator.RevenueNavigator
import com.buzbuz.smartautoclicker.feature.revenue.ui.BillingActivity
import com.buzbuz.smartautoclicker.feature.revenue.ui.BillingSheet
import javax.inject.Inject

internal class RevenueNavigatorImpl @Inject constructor(): RevenueNavigator {

    override fun startPaywallActivity(context: Context) {
        context.startActivity(BillingActivity.getStartIntent(context, BillingSheet.PAYWALL))
    }

    override fun startPurchaseActivity(context: Context) {
        context.startActivity(BillingActivity.getStartIntent(context, BillingSheet.PURCHASE))
    }
}