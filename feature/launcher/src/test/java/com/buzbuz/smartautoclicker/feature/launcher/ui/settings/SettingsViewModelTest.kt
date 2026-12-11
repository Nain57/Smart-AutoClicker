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
package com.buzbuz.smartautoclicker.feature.launcher.ui.settings

import android.app.Activity

import androidx.activity.ComponentActivity

import com.buzbuz.smartautoclicker.core.base.workarounds.isImpactedByInputBlock
import com.buzbuz.smartautoclicker.core.common.quality.domain.QualityRepository
import com.buzbuz.smartautoclicker.core.common.revenue.domain.IRevenueRepository
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.ProDiagnostics
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.ProPurchase
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.ProStatus
import com.buzbuz.smartautoclicker.core.settings.domain.SettingsRepository
import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.ServicePermission
import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.ServicePermissionState
import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.ServicePermissionsUseCase
import com.buzbuz.smartautoclicker.feature.launcher.ui.settings.pro.ProCheckState
import com.buzbuz.smartautoclicker.feature.launcher.ui.settings.pro.ProFieldUiState

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val filterScenarioUiFlow = MutableStateFlow(false)
    private val entireScreenCaptureForcedFlow = MutableStateFlow(false)
    private val showOnLockScreenFlow = MutableStateFlow(false)
    private val legacyActionUiFlow = MutableStateFlow(false)
    private val legacyNotificationUiFlow = MutableStateFlow(false)
    private val inputBlockWorkaroundFlow = MutableStateFlow(false)
    private val privacySettingRequiredFlow = MutableStateFlow(false)
    private val proStatusFlow = MutableStateFlow<ProStatus>(ProStatus.NotPurchased(PRICE))

    private val mockQualityRepository: QualityRepository = mockk(relaxed = true)
    private val mockRevenueRepository: IRevenueRepository = mockk(relaxed = true)
    private val mockSettingsRepository: SettingsRepository = mockk(relaxed = true)
    private val mockServicePermissions: ServicePermissionsUseCase = mockk()
    private val mockAppVersionProvider: AppVersionProvider = mockk()

    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        mockkStatic(::isImpactedByInputBlock)
        every { isImpactedByInputBlock() } returns false

        every { mockSettingsRepository.isFilterScenarioUiEnabledFlow } returns filterScenarioUiFlow
        every { mockSettingsRepository.isEntireScreenCaptureForcedFlow } returns entireScreenCaptureForcedFlow
        every { mockSettingsRepository.showOnLockScreenFlow } returns showOnLockScreenFlow
        every { mockSettingsRepository.isLegacyActionUiEnabledFlow } returns legacyActionUiFlow
        every { mockSettingsRepository.isLegacyNotificationUiEnabledFlow } returns legacyNotificationUiFlow
        every { mockSettingsRepository.isInputBlockWorkaroundEnabledFlow } returns inputBlockWorkaroundFlow
        every { mockRevenueRepository.isPrivacySettingRequired } returns privacySettingRequiredFlow
        every { mockRevenueRepository.proStatus } returns proStatusFlow
        mockPermissionsStates(ServicePermission.entries.map { ServicePermissionState(it, isGranted = true) })
        every { mockAppVersionProvider.getAppVersion() } returns APP_VERSION

        viewModel = createViewModel()
    }

    @After
    fun tearDown() {
        unmockkStatic(::isImpactedByInputBlock)
        Dispatchers.resetMain()
    }

    @Test
    fun `uiState is null until collected`() {
        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `switches available on all devices are displayed in order`() = runTest {
        collectUiState()

        assertEquals(
            listOf(
                SettingsSwitch.SCENARIO_FILTERS_UI,
                SettingsSwitch.SHOW_ON_LOCK_SCREEN,
                SettingsSwitch.LEGACY_ACTION_UI,
                SettingsSwitch.LEGACY_NOTIFICATION_UI,
            ),
            requireUiState().switches.map { it.type },
        )
    }

    @Test
    fun `force entire screen switch is hidden before Android 15`() = runTest {
        collectUiState()

        assertFalse(requireUiState().switches.any { it.type == SettingsSwitch.FORCE_ENTIRE_SCREEN })
    }

    @Test
    fun `input block workaround switch is displayed in the permissions section on impacted devices`() = runTest {
        every { isImpactedByInputBlock() } returns true
        viewModel = createViewModel()
        collectUiState()

        val switch = requireUiState().switches.first()
        assertEquals(SettingsSwitch.INPUT_BLOCK_WORKAROUND, switch.type)
        assertEquals(SettingsSection.PERMISSIONS, switch.type.section)
    }

    @Test
    fun `switches are checked according to the settings`() = runTest {
        every { isImpactedByInputBlock() } returns true
        viewModel = createViewModel()
        collectUiState()

        filterScenarioUiFlow.value = true
        legacyNotificationUiFlow.value = true
        inputBlockWorkaroundFlow.value = true

        assertEquals(
            mapOf(
                SettingsSwitch.SCENARIO_FILTERS_UI to true,
                SettingsSwitch.SHOW_ON_LOCK_SCREEN to false,
                SettingsSwitch.LEGACY_ACTION_UI to false,
                SettingsSwitch.LEGACY_NOTIFICATION_UI to true,
                SettingsSwitch.INPUT_BLOCK_WORKAROUND to true,
            ),
            requireUiState().switches.associate { it.type to it.checked },
        )
    }

    @Test
    fun `switch is updated when its setting changes`() = runTest {
        collectUiState()

        showOnLockScreenFlow.value = true

        assertTrue(requireUiState().switches.first { it.type == SettingsSwitch.SHOW_ON_LOCK_SCREEN }.checked)
    }

    @Test
    fun `privacy settings are displayed only when required`() = runTest {
        collectUiState()
        assertFalse(requireUiState().showPrivacySettings)

        privacySettingRequiredFlow.value = true
        assertTrue(requireUiState().showPrivacySettings)
    }

    @Test
    fun `pro field displays the pro status`() = runTest {
        collectUiState()

        assertEquals(
            ProFieldUiState(ProStatus.NotPurchased(PRICE), ProCheckState.IDLE),
            requireUiState().pro,
        )
    }

    @Test
    fun `pro field is updated when the pro status changes`() = runTest {
        collectUiState()

        proStatusFlow.value = ProStatus.Verified(PURCHASE)

        assertEquals(ProStatus.Verified(PURCHASE), requireUiState().pro?.status)
    }

    @Test
    fun `pro field is hidden when billing is not available`() = runTest {
        proStatusFlow.value = ProStatus.NotAvailable
        collectUiState()

        assertNull(requireUiState().pro)
    }

    @Test
    fun `pro check is in progress until Google Play answers`() = runTest {
        val answer = CompletableDeferred<Boolean>()
        coEvery { mockRevenueRepository.checkPurchasesAgain() } coAnswers { answer.await() }
        collectUiState()

        viewModel.checkPurchasesAgain()
        assertEquals(ProCheckState.CHECKING, requireUiState().pro?.check)

        proStatusFlow.value = ProStatus.Verified(PURCHASE)
        answer.complete(true)
        assertEquals(ProCheckState.IDLE, requireUiState().pro?.check)
    }

    @Test
    fun `pro check is not started twice`() = runTest {
        val answer = CompletableDeferred<Boolean>()
        coEvery { mockRevenueRepository.checkPurchasesAgain() } coAnswers { answer.await() }
        collectUiState()

        viewModel.checkPurchasesAgain()
        viewModel.checkPurchasesAgain()
        answer.complete(true)

        coVerify(exactly = 1) { mockRevenueRepository.checkPurchasesAgain() }
    }

    @Test
    fun `pro check reports Google Play as unreachable when it doesn't answer`() = runTest {
        coEvery { mockRevenueRepository.checkPurchasesAgain() } returns false
        proStatusFlow.value = GRACE_PERIOD
        collectUiState()

        viewModel.checkPurchasesAgain()

        assertEquals(ProCheckState.PLAY_UNREACHABLE, requireUiState().pro?.check)
    }

    @Test
    fun `pro check result is cleared when the pro status changes`() = runTest {
        coEvery { mockRevenueRepository.checkPurchasesAgain() } returns false
        proStatusFlow.value = GRACE_PERIOD
        collectUiState()
        viewModel.checkPurchasesAgain()

        proStatusFlow.value = ProStatus.Finalizing(PURCHASE, isAcknowledgeFailing = true)
        assertEquals(ProCheckState.IDLE, requireUiState().pro?.check)

        proStatusFlow.value = GRACE_PERIOD
        assertEquals(ProCheckState.IDLE, requireUiState().pro?.check)
    }

    @Test
    fun `pro check reports the purchase as still missing when Google Play doesn't find it`() = runTest {
        coEvery { mockRevenueRepository.checkPurchasesAgain() } returns true
        collectUiState()

        listOf(
            GRACE_PERIOD,
            ProStatus.Revoked(PURCHASE, revokedAtMs = 3_000L, price = PRICE, isInstalledFromPlay = true),
            ProStatus.OwnedNotDelivered(isInstalledFromPlay = false),
        ).forEach { status ->
            proStatusFlow.value = status
            viewModel.checkPurchasesAgain()

            assertEquals(ProCheckState.STILL_NOT_FOUND, requireUiState().pro?.check)
        }
    }

    @Test
    fun `purchase info contains the diagnostics and the app version`() {
        every { mockRevenueRepository.getProDiagnostics() } returns ProDiagnostics(
            status = "GRACE_PERIOD",
            orderId = "GPA.1234",
            purchaseTimeMs = 0L,
            lastVerifiedMs = 86_400_000L,
            missingSinceMs = null,
            revokedAtMs = null,
            lastBillingIssue = "CACHED_PURCHASE_MISSING/null",
            installerPackageName = "com.android.vending",
        )

        assertEquals(
            """
                Status: GRACE_PERIOD
                Order id: GPA.1234
                Purchase date: 1970-01-01 00:00 UTC
                Last verified: 1970-01-02 00:00 UTC
                Missing since: -
                Revoked at: -
                Last billing issue: CACHED_PURCHASE_MISSING/null
                Installer: com.android.vending
                App version: $APP_VERSION
            """.trimIndent(),
            viewModel.getPurchaseInfo(),
        )
    }

    @Test
    fun `purchase info is null when billing is not available`() {
        every { mockRevenueRepository.getProDiagnostics() } returns null

        assertNull(viewModel.getPurchaseInfo())
    }

    @Test
    fun `no permissions are missing when all are granted`() = runTest {
        collectUiState()

        assertEquals(0, requireUiState().missingPermissionsCount)
    }

    @Test
    fun `missing permissions are counted`() = runTest {
        mockPermissionsStates(
            listOf(
                ServicePermissionState(ServicePermission.OVERLAY, isGranted = false),
                ServicePermissionState(ServicePermission.ACCESSIBILITY_SERVICE, isGranted = false),
                ServicePermissionState(ServicePermission.NOTIFICATION, isGranted = true),
            )
        )
        viewModel = createViewModel()
        collectUiState()

        assertEquals(2, requireUiState().missingPermissionsCount)
    }

    @Test
    fun `refreshPermissions updates the missing permissions count`() = runTest {
        collectUiState()

        mockPermissionsStates(listOf(ServicePermissionState(ServicePermission.OVERLAY, isGranted = false)))
        viewModel.refreshPermissions()

        assertEquals(1, requireUiState().missingPermissionsCount)
    }

    @Test
    fun `toggle updates the matching setting`() {
        SettingsSwitch.entries.forEach(viewModel::toggle)

        verify(exactly = 1) { mockSettingsRepository.toggleFilterScenarioUi() }
        verify(exactly = 1) { mockSettingsRepository.toggleForceEntireScreenCapture() }
        verify(exactly = 1) { mockSettingsRepository.toggleShowOnLockScreenFlow() }
        verify(exactly = 1) { mockSettingsRepository.toggleLegacyActionUi() }
        verify(exactly = 1) { mockSettingsRepository.toggleLegacyNotificationUi() }
        verify(exactly = 1) { mockSettingsRepository.toggleInputBlockWorkaround() }
    }

    @Test
    fun `showPrivacySettings starts the privacy flow`() {
        val activity: Activity = mockk()

        viewModel.showPrivacySettings(activity)

        verify(exactly = 1) { mockRevenueRepository.startPrivacySettingUiFlow(activity) }
    }

    @Test
    fun `showTroubleshootingDialog starts the troubleshooting flow`() {
        val activity: ComponentActivity = mockk()

        viewModel.showTroubleshootingDialog(activity)

        verify(exactly = 1) { mockQualityRepository.startTroubleshootingUiFlow(activity, null) }
    }

    @Test
    fun `app version is provided`() = runTest {
        collectUiState()

        assertEquals(APP_VERSION, requireUiState().appVersion)
    }

    private fun createViewModel(): SettingsViewModel =
        SettingsViewModel(
            qualityRepository = mockQualityRepository,
            revenueRepository = mockRevenueRepository,
            settingsRepository = mockSettingsRepository,
            servicePermissions = mockServicePermissions,
            appVersionProvider = mockAppVersionProvider,
        )

    private fun mockPermissionsStates(states: List<ServicePermissionState>) {
        every { mockServicePermissions.getStates() } returns states
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
    }

    private fun requireUiState(): SettingsUiState =
        checkNotNull(viewModel.uiState.value)

    private companion object {
        const val APP_VERSION = "1.2.3 - FDroid - com.buzbuz.smartautoclicker"
        const val PRICE = "4.99 €"
        val PURCHASE = ProPurchase(orderId = "GPA.1234", purchaseTimeMs = 1_000L)
        val GRACE_PERIOD = ProStatus.GracePeriod(
            purchase = PURCHASE,
            lastVerifiedMs = 1_000L,
            missingSinceMs = 2_000L,
            graceEndMs = 3_000L,
            isInstalledFromPlay = true,
        )
    }
}
