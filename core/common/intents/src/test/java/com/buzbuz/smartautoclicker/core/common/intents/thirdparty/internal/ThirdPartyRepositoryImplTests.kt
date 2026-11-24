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
package com.buzbuz.smartautoclicker.core.common.intents.thirdparty.internal

import android.os.Build

import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyApp
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyRepository

import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.inject.Inject

/** Tests the [ThirdPartyRepositoryImpl] with its real bindings, as an app without connector only fails at runtime. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q], application = HiltTestApplication::class)
class ThirdPartyRepositoryImplTests {

    @get:Rule val hiltRule = HiltAndroidRule(this)

    @Inject lateinit var repository: ThirdPartyRepository
    @Inject lateinit var otherRepository: ThirdPartyRepository

    @Before
    fun setUp() {
        hiltRule.inject()
    }

    @Test
    fun `each app has its connector`() = ThirdPartyApp.entries.forEach { app ->
        assertEquals(app, repository.getConnector(app).app)
    }

    @Test
    fun `tasker uses its own protocol`() {
        assertTrue(repository.getConnector(ThirdPartyApp.TASKER) is TaskerConnector)
    }

    @Test
    fun `connectors are kept`() {
        assertSame(repository, otherRepository)
        assertSame(
            repository.getConnector(ThirdPartyApp.MACRODROID),
            otherRepository.getConnector(ThirdPartyApp.MACRODROID),
        )
    }
}
