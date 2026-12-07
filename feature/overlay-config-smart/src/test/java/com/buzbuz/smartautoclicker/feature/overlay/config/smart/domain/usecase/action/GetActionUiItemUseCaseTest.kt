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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action

import android.content.Context
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.core.domain.model.action.SystemAction
import com.buzbuz.smartautoclicker.core.ui.utils.formatDuration
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.action.ActionUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.TestAndroidApplicationsRepository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class GetActionUiItemUseCaseTest {

    private lateinit var context: Context
    private lateinit var useCase: GetActionUiItemUseCase

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        useCase = GetActionUiItemUseCase(context, TestAndroidApplicationsRepository())
    }

    @Test
    fun `complete action is displayed with its icon and description`() {
        assertEquals(
            ActionUiItem(
                id = ACTION_ID,
                icon = R.drawable.ic_action_pause,
                name = ACTION_NAME,
                description = context.getString(R.string.item_pause_details, formatDuration(PAUSE_DURATION_MS)),
                isInError = false,
            ),
            useCase(pause(), parent = null),
        )
    }

    @Test
    fun `incomplete action is in error by default`() {
        val item = useCase(pause(durationMs = null), parent = null)

        assertTrue(item.isInError)
        assertEquals(context.getString(R.string.item_error_action_invalid_generic), item.description)
    }

    @Test
    fun `error state can be forced`() {
        val item = useCase(pause(), parent = null, isInError = true)

        assertTrue(item.isInError)
        assertEquals(context.getString(R.string.item_error_action_invalid_generic), item.description)
    }

    @Test
    fun `complete action can be displayed as valid`() {
        assertFalse(useCase(pause(durationMs = null), parent = null, isInError = false).isInError)
    }

    @Test
    fun `action icon depends on its type`() {
        val action = SystemAction(
            id = ACTION_ID,
            eventId = EVENT_ID,
            name = ACTION_NAME,
            priority = 0,
            type = SystemAction.Type.BACK,
        )

        assertEquals(R.drawable.ic_action_system, useCase(action, parent = null).icon)
    }

    @Test
    fun `action without name is displayed with an empty name`() {
        assertEquals("", useCase(pause(name = null), parent = null).name)
    }

    private fun pause(name: String? = ACTION_NAME, durationMs: Long? = PAUSE_DURATION_MS) = Pause(
        id = ACTION_ID,
        eventId = EVENT_ID,
        name = name,
        priority = 0,
        pauseDuration = durationMs,
    )
}

private val ACTION_ID = Identifier(id = 1L)
private val EVENT_ID = Identifier(id = 10L)
private const val ACTION_NAME = "Wait for the popup"
private const val PAUSE_DURATION_MS = 1_500L
