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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty

import android.graphics.drawable.Drawable

import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyApp
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyAppStatus
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentTarget
import com.buzbuz.smartautoclicker.core.domain.model.condition.BroadcastSource
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.getTexts
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.intent.ThirdPartyAppState

import io.mockk.mockk

import org.junit.Assert.assertEquals
import org.junit.Test

class TargetUiItemTest {

    private val icon: Drawable = mockk()

    @Test
    fun `all targets and sources are listed in their order when all apps are ready`() {
        val states = ThirdPartyApp.entries.associateWith { ThirdPartyAppState(ThirdPartyAppStatus.Ready, icon) }

        assertEquals(IntentTarget.entries, getIntentTargetItems(states, emptySet()).map { it.value })
        assertEquals(BroadcastSource.entries, getBroadcastSourceItems(states, emptySet()).map { it.value })
    }

    @Test
    fun `apps are in the third party apps group`() {
        val states = ThirdPartyApp.entries.associateWith { ThirdPartyAppState(ThirdPartyAppStatus.Ready, icon) }

        getIntentTargetItems(states, emptySet())
            .forEach { item -> assertEquals(item.value.app != null, item.isThirdPartyApp) }
        getBroadcastSourceItems(states, emptySet())
            .forEach { item -> assertEquals(item.value.app != null, item.isThirdPartyApp) }
    }

    @Test
    fun `apps with an unknown state are not listed`() {
        assertEquals(
            IntentTarget.entries.filter { it.app == null },
            getIntentTargetItems(emptyMap(), emptySet()).map { it.value },
        )
        assertEquals(
            BroadcastSource.entries.filter { it.app == null },
            getBroadcastSourceItems(emptyMap(), emptySet()).map { it.value },
        )
    }

    @Test
    fun `apps that are not installed are not listed`() {
        val states = ThirdPartyApp.entries.associateWith { notInstalled() }

        assertEquals(
            IntentTarget.entries.filter { it.app == null },
            getIntentTargetItems(states, emptySet()).map { it.value },
        )
        assertEquals(
            BroadcastSource.entries.filter { it.app == null },
            getBroadcastSourceItems(states, emptySet()).map { it.value },
        )
    }

    @Test
    fun `installed apps that can't be used are listed`() {
        val states = ThirdPartyApp.entries.associateWith {
            ThirdPartyAppState(ThirdPartyAppStatus.ExternalAccessDisabled(mockk()), icon)
        }

        assertEquals(IntentTarget.entries, getIntentTargetItems(states, emptySet()).map { it.value })
        assertEquals(BroadcastSource.entries, getBroadcastSourceItems(states, emptySet()).map { it.value })
    }

    @Test
    fun `kept values are listed even if their app is not installed`() {
        val states = ThirdPartyApp.entries.associateWith { notInstalled() }
        val target = IntentTarget.entries.last { it.app != null }
        val source = BroadcastSource.entries.last { it.app != null }

        assertEquals(
            IntentTarget.entries.filter { it.app == null || it == target },
            getIntentTargetItems(states, setOf(target)).map { it.value },
        )
        assertEquals(
            BroadcastSource.entries.filter { it.app == null || it == source },
            getBroadcastSourceItems(states, setOf(source)).map { it.value },
        )
    }

    @Test
    fun `app item has the texts of its direction`() {
        val states = ThirdPartyApp.entries.associateWith { ThirdPartyAppState(ThirdPartyAppStatus.Ready, icon) }

        getIntentTargetItems(states, emptySet()).filter { it.isThirdPartyApp }.forEach { item ->
            val texts = checkNotNull(item.value.app).getTexts()
            assertEquals(texts.nameRes, item.titleRes)
            assertEquals(texts.sending.descriptionRes, item.descriptionRes)
        }
        getBroadcastSourceItems(states, emptySet()).filter { it.isThirdPartyApp }.forEach { item ->
            val texts = checkNotNull(item.value.app).getTexts()
            assertEquals(texts.nameRes, item.titleRes)
            assertEquals(texts.reception.descriptionRes, item.descriptionRes)
        }
    }

    @Test
    fun `app item has the icon of the installed app, or the fallback one`() {
        val target = IntentTarget.entries.first { it.app != null }
        val app = checkNotNull(target.app)

        val installed = getIntentTargetItems(
            appsState = mapOf(app to ThirdPartyAppState(ThirdPartyAppStatus.Ready, icon)),
            keptTargets = emptySet(),
        ).first { it.value == target }
        val missing = getIntentTargetItems(mapOf(app to notInstalled()), setOf(target)).first { it.value == target }

        assertEquals(TargetIcon.Application(icon), installed.icon)
        assertEquals(TargetIcon.Resource(R.drawable.ic_application_missing), missing.icon)
    }

    private fun notInstalled() =
        ThirdPartyAppState(ThirdPartyAppStatus.NotInstalled("com.example.app"), icon = null)
}
