/*
 * Copyright (C) 2025 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.application

import android.app.Application
import android.content.ComponentName
import com.buzbuz.smartautoclicker.ComponentConfig
import com.buzbuz.smartautoclicker.core.base.data.AppComponentsManager
import com.buzbuz.smartautoclicker.core.base.lifecycle.ActivityLifecycleTracker
import com.buzbuz.smartautoclicker.core.common.qstile.QSTileComponentsSync
import com.buzbuz.smartautoclicker.feature.tutorial.ui.TutorialActivity
import com.google.android.material.color.DynamicColors
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class SmartAutoClickerApplication : Application() {

    @Inject lateinit var appComponentsManager: AppComponentsManager
    @Inject lateinit var activityLifecycleTracker: ActivityLifecycleTracker
    @Inject lateinit var qsTileComponentsSync: QSTileComponentsSync

    override fun onCreate() {
        super.onCreate()
        activityLifecycleTracker.register(this)

        val componentConfig = ComponentConfig
        val context = this
        appComponentsManager.apply {
            registerOriginalAppId(componentConfig.ORIGINAL_APP_ID)
            registerSmartAutoClickerService(componentConfig.smartAutoClickerService(context))
            registerScenarioActivity(componentConfig.scenarioActivity(context))
            registerTutorialActivity(ComponentName(context, TutorialActivity::class.java))
            registerTileServices(
                listOf(
                    componentConfig.qSTileSlot1Service(context),
                    componentConfig.qSTileSlot2Service(context),
                    componentConfig.qSTileSlot3Service(context),
                    componentConfig.qSTileSlot4Service(context),
                )
            )
        }
        qsTileComponentsSync.start()

        DynamicColors.applyToActivitiesIfAvailable(this)
    }
}