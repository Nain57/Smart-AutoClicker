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
package com.buzbuz.smartautoclicker.localservice

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.ScenarioRef
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.navigation.navigator.DumbConfigNavigator
import com.buzbuz.smartautoclicker.core.common.navigation.navigator.ScenarioPickerNavigator
import com.buzbuz.smartautoclicker.core.common.navigation.navigator.SmartConfigNavigator
import com.buzbuz.smartautoclicker.core.common.overlays.OverlayWindowsController
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.MenuDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.dumb.domain.IDumbRepository
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.core.dumb.engine.DumbEngine
import com.buzbuz.smartautoclicker.core.processing.domain.SmartProcessingRepository
import com.buzbuz.smartautoclicker.core.ui.navigation.AlertDialogDestination
import com.buzbuz.smartautoclicker.localservice.projection.MediaProjectionConsent

import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import io.mockk.verifyOrder

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q], application = Application::class)
class ScenarioSwitcherTest {

    private val testScope = TestScope(UnconfinedTestDispatcher())

    private val topDestination = MutableStateFlow<OverlayDestination?>(MAIN_MENU)
    private val dumbIsRunning = MutableStateFlow(false)
    private var consentResult = CompletableDeferred<MediaProjectionConsent?>()

    private val pushedDestinations = mutableListOf<OverlayDestination>()
    private val onPicked = slot<(ScenarioRef) -> Unit>()
    private val onDismissed = slot<() -> Unit>()

    private val mockBackStack: OverlayBackStack = mockk(relaxed = true) {
        every { topDestination } returns this@ScenarioSwitcherTest.topDestination
        every { push(capture(pushedDestinations), any()) } answers {
            this@ScenarioSwitcherTest.topDestination.value = firstArg()
        }
    }
    private val mockWindowsController: OverlayWindowsController = mockk(relaxed = true)
    private val mockSmartConfigNavigator: SmartConfigNavigator = mockk(relaxed = true) {
        every { isEditingScenario() } returns false
    }
    private val mockDumbConfigNavigator: DumbConfigNavigator = mockk(relaxed = true) {
        every { isEditingScenario() } returns false
    }
    private val mockPickerNavigator: ScenarioPickerNavigator = mockk {
        every { isShown() } returns false
        every { show(any(), capture(onPicked), capture(onDismissed)) } just Runs
    }
    private val mockSmartProcessingRepository: SmartProcessingRepository = mockk(relaxed = true) {
        every { isRunning() } returns false
    }
    private val mockDumbEngine: DumbEngine = mockk(relaxed = true) {
        every { isRunning } returns dumbIsRunning
    }
    private val mockSmartRepository: SmartRepository = mockk {
        coEvery { getScenario(any()) } returns null
        coEvery { getScenario(OTHER_SMART.id.databaseId) } returns OTHER_SMART
    }
    private val mockDumbRepository: IDumbRepository = mockk {
        coEvery { getDumbScenario(any()) } returns null
        coEvery { getDumbScenario(OTHER_DUMB.id.databaseId) } returns OTHER_DUMB
    }
    private val mockListener: ScenarioSwitcher.Listener = mockk(relaxed = true)

    private lateinit var switcher: ScenarioSwitcher

    @Before
    fun setUp() {
        switcher = ScenarioSwitcher(
            scope = testScope,
            overlayBackStack = mockBackStack,
            overlayWindowsController = mockWindowsController,
            smartConfigNavigator = mockSmartConfigNavigator,
            dumbConfigNavigator = mockDumbConfigNavigator,
            scenarioPickerNavigator = mockPickerNavigator,
            smartProcessingRepository = mockSmartProcessingRepository,
            dumbEngine = mockDumbEngine,
            smartRepository = mockSmartRepository,
            dumbRepository = mockDumbRepository,
            requestMediaProjectionConsent = { consentResult.await() },
            listener = mockListener,
        )
    }

    // --- Show the picker

    @Test
    fun `show picker pauses the dumb scenario, shows the overlay and opens the picker`() {
        switcher.onScenarioLoaded(CURRENT_DUMB)
        dumbIsRunning.value = true

        switcher.showScenarioPicker()

        verifyOrder {
            mockDumbEngine.stopDumbScenario()
            mockWindowsController.setSuspended(false)
            mockPickerNavigator.show(CURRENT_DUMB, any(), any())
        }
    }

    @Test
    fun `show picker pauses the smart detection`() {
        switcher.onScenarioLoaded(CURRENT_SMART)
        every { mockSmartProcessingRepository.isRunning() } returns true

        switcher.showScenarioPicker()

        verify(exactly = 1) { mockSmartProcessingRepository.stopDetection() }
        verify(exactly = 1) { mockPickerNavigator.show(CURRENT_SMART, any(), any()) }
    }

    @Test
    fun `show picker does nothing without a loaded scenario`() {
        switcher.showScenarioPicker()

        verify(exactly = 0) { mockWindowsController.setSuspended(any()) }
        verify(exactly = 0) { mockPickerNavigator.show(any(), any(), any()) }
    }

    @Test
    fun `show picker does nothing before the main menu is shown`() {
        switcher.onScenarioLoaded(CURRENT_DUMB)
        topDestination.value = null

        switcher.showScenarioPicker()

        verify(exactly = 0) { mockPickerNavigator.show(any(), any(), any()) }
    }

    @Test
    fun `show picker doesn't open a second picker`() {
        switcher.onScenarioLoaded(CURRENT_DUMB)
        every { mockPickerNavigator.isShown() } returns true

        switcher.showScenarioPicker()

        verify(exactly = 1) { mockWindowsController.setSuspended(false) }
        verify(exactly = 0) { mockPickerNavigator.show(any(), any(), any()) }
    }

    @Test
    fun `picker dismissed changes nothing`() {
        switcher.onScenarioLoaded(CURRENT_SMART)
        switcher.showScenarioPicker()

        onDismissed.captured()

        assertEquals(CURRENT_SMART, switcher.loadedScenario)
        verify(exactly = 0) { mockListener.onScenarioSwitched(any(), any(), any()) }
        verify(exactly = 0) { mockSmartProcessingRepository.setScenarioId(any(), any()) }
    }

    // --- Discard alert

    @Test
    fun `smart main menu covered without edition is closed without alert, then the picker opens`() {
        switcher.onScenarioLoaded(CURRENT_SMART)

        switcher.showScenarioPicker()

        assertTrue(pushedDestinations.none { it is AlertDialogDestination })
        verifyOrder {
            mockSmartConfigNavigator.closeOverMainMenu()
            mockPickerNavigator.show(CURRENT_SMART, any(), any())
        }
    }

    @Test
    fun `dumb main menu covered without edition is closed without alert, then the picker opens`() {
        switcher.onScenarioLoaded(CURRENT_DUMB)

        switcher.showScenarioPicker()

        assertTrue(pushedDestinations.none { it is AlertDialogDestination })
        verifyOrder {
            mockDumbConfigNavigator.closeOverMainMenu()
            mockPickerNavigator.show(CURRENT_DUMB, any(), any())
        }
    }

    @Test
    fun `smart edition shows the discard alert instead of the picker`() {
        switcher.onScenarioLoaded(CURRENT_SMART)
        every { mockSmartConfigNavigator.isEditingScenario() } returns true

        switcher.showScenarioPicker()

        assertTrue(pushedDestinations.single() is AlertDialogDestination)
        verify(exactly = 0) { mockPickerNavigator.show(any(), any(), any()) }
    }

    @Test
    fun `discard confirmed closes the smart edition then opens the picker`() {
        switcher.onScenarioLoaded(CURRENT_SMART)
        every { mockSmartConfigNavigator.isEditingScenario() } returns true
        switcher.showScenarioPicker()

        (pushedDestinations.single() as AlertDialogDestination).confirmButton.onClick()

        verifyOrder {
            mockSmartConfigNavigator.closeOverMainMenu()
            mockPickerNavigator.show(CURRENT_SMART, any(), any())
        }
    }

    @Test
    fun `discard confirmed closes the dumb edition then opens the picker`() {
        switcher.onScenarioLoaded(CURRENT_DUMB)
        every { mockDumbConfigNavigator.isEditingScenario() } returns true
        switcher.showScenarioPicker()

        (pushedDestinations.single() as AlertDialogDestination).confirmButton.onClick()

        verifyOrder {
            mockDumbConfigNavigator.closeOverMainMenu()
            mockPickerNavigator.show(CURRENT_DUMB, any(), any())
        }
    }

    @Test
    fun `dumb edition shows the discard alert instead of the picker`() {
        switcher.onScenarioLoaded(CURRENT_DUMB)
        every { mockDumbConfigNavigator.isEditingScenario() } returns true

        switcher.showScenarioPicker()

        assertTrue(pushedDestinations.single() is AlertDialogDestination)
        verify(exactly = 0) { mockDumbConfigNavigator.closeOverMainMenu() }
        verify(exactly = 0) { mockPickerNavigator.show(any(), any(), any()) }
    }

    @Test
    fun `discard cancelled keeps the edition and opens nothing`() {
        switcher.onScenarioLoaded(CURRENT_DUMB)
        every { mockDumbConfigNavigator.isEditingScenario() } returns true
        switcher.showScenarioPicker()

        (pushedDestinations.single() as AlertDialogDestination).dismissButton!!.onClick()

        verify(exactly = 0) { mockDumbConfigNavigator.closeOverMainMenu() }
        verify(exactly = 0) { mockPickerNavigator.show(any(), any(), any()) }
    }

    @Test
    fun `show picker while the discard alert is shown doesn't push a second alert`() {
        switcher.onScenarioLoaded(CURRENT_DUMB)
        every { mockDumbConfigNavigator.isEditingScenario() } returns true

        switcher.showScenarioPicker()
        switcher.showScenarioPicker()

        assertEquals(1, pushedDestinations.size)
    }

    @Test
    fun `discard confirmed after a stop does nothing`() {
        switcher.onScenarioLoaded(CURRENT_DUMB)
        every { mockDumbConfigNavigator.isEditingScenario() } returns true
        switcher.showScenarioPicker()
        switcher.release()

        (pushedDestinations.single() as AlertDialogDestination).confirmButton.onClick()

        verify(exactly = 0) { mockPickerNavigator.show(any(), any(), any()) }
    }

    // --- Smart to smart

    @Test
    fun `smart to smart keeps the screen record and only changes the scenario id`() {
        openPickerAndPick(CURRENT_SMART, OTHER_SMART_REF)

        verify(exactly = 1) { mockSmartProcessingRepository.setScenarioId(OTHER_SMART.id, true) }
        verify(exactly = 0) { mockSmartProcessingRepository.stopScreenRecord() }
        verify(exactly = 0) { mockSmartProcessingRepository.startScreenRecord(any(), any()) }
        verify(exactly = 0) { mockBackStack.clear() }
        verify(exactly = 1) { mockListener.onScenarioSwitched(OTHER_SMART.name, isSmart = true, isTypeChanged = false) }
        assertEquals(OTHER_SMART_REF, switcher.loadedScenario)
    }

    @Test
    fun `smart to smart stops a detection started while the picker was shown`() {
        switcher.onScenarioLoaded(CURRENT_SMART)
        switcher.showScenarioPicker()
        every { mockSmartProcessingRepository.isRunning() } returns true

        onPicked.captured(OTHER_SMART_REF)

        verifyOrder {
            mockSmartProcessingRepository.stopDetection()
            mockSmartProcessingRepository.setScenarioId(OTHER_SMART.id, true)
        }
    }

    @Test
    fun `switch to a deleted scenario changes nothing`() {
        openPickerAndPick(CURRENT_SMART, ScenarioRef.Smart(UNKNOWN_ID))

        verify(exactly = 0) { mockSmartProcessingRepository.setScenarioId(any(), any()) }
        verify(exactly = 0) { mockListener.onScenarioSwitched(any(), any(), any()) }
        assertEquals(CURRENT_SMART, switcher.loadedScenario)
    }

    // --- Dumb to dumb

    @Test
    fun `dumb to dumb reloads the engine with the new scenario`() {
        openPickerAndPick(CURRENT_DUMB, OTHER_DUMB_REF)

        verifyOrder {
            mockDumbEngine.release()
            mockDumbEngine.init(OTHER_DUMB)
            mockListener.onScenarioSwitched(OTHER_DUMB.name, isSmart = false, isTypeChanged = false)
        }
        verify(exactly = 0) { mockBackStack.clear() }
        verify(exactly = 0) { mockDumbConfigNavigator.showMainMenu(any()) }
        assertEquals(OTHER_DUMB_REF, switcher.loadedScenario)
    }

    // --- Smart to dumb

    @Test
    fun `smart to dumb stops the screen record and shows the dumb main menu`() {
        openPickerAndPick(CURRENT_SMART, OTHER_DUMB_REF)

        verifyOrder {
            mockSmartProcessingRepository.stopScreenRecord()
            mockBackStack.clear()
            mockDumbEngine.init(OTHER_DUMB)
            mockListener.onScenarioSwitched(OTHER_DUMB.name, isSmart = false, isTypeChanged = true)
            mockDumbConfigNavigator.showMainMenu(any())
        }
        assertEquals(OTHER_DUMB_REF, switcher.loadedScenario)
    }

    @Test
    fun `stop from the new dumb main menu is given to the listener`() {
        val onStopClicked = slot<() -> Unit>()
        every { mockDumbConfigNavigator.showMainMenu(capture(onStopClicked)) } just Runs
        openPickerAndPick(CURRENT_SMART, OTHER_DUMB_REF)

        onStopClicked.captured()

        verify(exactly = 1) { mockListener.onStopClicked() }
    }

    // --- Dumb to smart

    @Test
    fun `dumb to smart asks the consent with the overlay hidden`() {
        openPickerAndPick(CURRENT_DUMB, OTHER_SMART_REF)

        verify(exactly = 1) { mockWindowsController.setSuspended(true) }
        verify(exactly = 0) { mockDumbEngine.release() }
        assertEquals(CURRENT_DUMB, switcher.loadedScenario)
    }

    @Test
    fun `dumb to smart consent granted starts the foreground before the screen record`() {
        val consentData = Intent()
        openPickerAndPick(CURRENT_DUMB, OTHER_SMART_REF)

        consentResult.complete(MediaProjectionConsent(Activity.RESULT_OK, consentData))

        verifyOrder {
            mockWindowsController.setSuspended(false)
            mockDumbEngine.release()
            mockBackStack.clear()
            mockListener.onScenarioSwitched(OTHER_SMART.name, isSmart = true, isTypeChanged = true)
            mockSmartProcessingRepository.setScenarioId(OTHER_SMART.id, true)
            mockSmartProcessingRepository.setProjectionErrorHandler(any())
            mockSmartConfigNavigator.showMainMenu(any())
            mockSmartProcessingRepository.startScreenRecord(Activity.RESULT_OK, consentData)
        }
        assertEquals(OTHER_SMART_REF, switcher.loadedScenario)
    }

    @Test
    fun `dumb to smart consent refused keeps the dumb scenario`() {
        openPickerAndPick(CURRENT_DUMB, OTHER_SMART_REF)

        consentResult.complete(null)

        verifyOrder {
            mockWindowsController.setSuspended(true)
            mockWindowsController.setSuspended(false)
        }
        verify(exactly = 0) { mockDumbEngine.release() }
        verify(exactly = 0) { mockBackStack.clear() }
        verify(exactly = 0) { mockListener.onScenarioSwitched(any(), any(), any()) }
        verify(exactly = 0) { mockSmartProcessingRepository.startScreenRecord(any(), any()) }
        assertEquals(CURRENT_DUMB, switcher.loadedScenario)
    }

    @Test
    fun `show picker while the consent is asked is ignored`() {
        openPickerAndPick(CURRENT_DUMB, OTHER_SMART_REF)

        switcher.showScenarioPicker()

        verify(exactly = 1) { mockPickerNavigator.show(any(), any(), any()) }
    }

    @Test
    fun `release while the consent is asked cancels the switch`() {
        openPickerAndPick(CURRENT_DUMB, OTHER_SMART_REF)

        switcher.release()
        consentResult.complete(MediaProjectionConsent(Activity.RESULT_OK, Intent()))

        verify(exactly = 0) { mockListener.onScenarioSwitched(any(), any(), any()) }
        verify(exactly = 0) { mockSmartProcessingRepository.startScreenRecord(any(), any()) }
        assertEquals(null, switcher.loadedScenario)
    }

    @Test
    fun `picker usable again after a refused consent`() {
        openPickerAndPick(CURRENT_DUMB, OTHER_SMART_REF)
        consentResult.complete(null)

        switcher.showScenarioPicker()

        verify(exactly = 2) { mockPickerNavigator.show(CURRENT_DUMB, any(), any()) }
    }

    private fun openPickerAndPick(current: ScenarioRef, picked: ScenarioRef) {
        switcher.onScenarioLoaded(current)
        switcher.showScenarioPicker()
        onPicked.captured(picked)
    }
}

private val MAIN_MENU = object : MenuDestination {
    override val menuPositionKey: String = "TestMainMenu"
}

private const val UNKNOWN_ID = 404L

private val CURRENT_SMART = ScenarioRef.Smart(1L)
private val CURRENT_DUMB = ScenarioRef.Dumb(1L)

private val OTHER_SMART = Scenario(id = Identifier(databaseId = 2L), name = "Other smart", detectionQuality = 1200)
private val OTHER_SMART_REF = ScenarioRef.Smart(2L)

private val OTHER_DUMB = DumbScenario(
    id = Identifier(databaseId = 3L),
    name = "Other dumb",
    repeatCount = 1,
    isRepeatInfinite = false,
    maxDurationMin = 1,
    isDurationInfinite = true,
    randomize = false,
)
private val OTHER_DUMB_REF = ScenarioRef.Dumb(3L)
