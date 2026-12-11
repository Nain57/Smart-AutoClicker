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

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.core.common.designsystem.components.appbar.AppTopBar
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.DataDisplayField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SelectorField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SwitchField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.SectionHeader
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.ProPurchase
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.ProStatus
import com.buzbuz.smartautoclicker.feature.launcher.ui.settings.pro.ProCheckState
import com.buzbuz.smartautoclicker.feature.launcher.ui.settings.pro.ProFieldUiState
import com.buzbuz.smartautoclicker.feature.launcher.ui.settings.pro.ProSettingsField

/** Displays the application settings. */
@Composable
fun SettingsScreen(
    onNavigateUp: () -> Unit,
    onPermissionsClick: () -> Unit,
    scrollToPro: Boolean = false,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalActivity.current as? ComponentActivity

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshPermissions() }

    Settings(
        uiState = uiState,
        onNavigateUp = dropUnlessResumed(block = onNavigateUp),
        onSwitchClick = viewModel::toggle,
        onPermissionsClick = dropUnlessResumed(block = onPermissionsClick),
        onPrivacySettingsClick = dropUnlessResumed { activity?.let(viewModel::showPrivacySettings) },
        onTroubleshootingClick = dropUnlessResumed { activity?.let(viewModel::showTroubleshootingDialog) },
        onProCheckAgain = viewModel::checkPurchasesAgain,
        getProPurchaseInfo = viewModel::getPurchaseInfo,
        scrollToPro = scrollToPro,
    )
}

/**
 * @param uiState the state of the settings, null while they are loading.
 * @param scrollToPro true to scroll to the Pro field once it is displayed, the first time only.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Settings(
    uiState: SettingsUiState?,
    onNavigateUp: () -> Unit,
    onSwitchClick: (SettingsSwitch) -> Unit,
    onPermissionsClick: () -> Unit,
    onPrivacySettingsClick: () -> Unit,
    onTroubleshootingClick: () -> Unit,
    onProCheckAgain: () -> Unit,
    getProPurchaseInfo: () -> String?,
    modifier: Modifier = Modifier,
    scrollToPro: Boolean = false,
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val proFieldRequester = remember { BringIntoViewRequester() }
    var isScrolledToPro by rememberSaveable { mutableStateOf(false) }

    val isProShown = uiState?.pro != null
    LaunchedEffect(isProShown) {
        if (!scrollToPro || !isProShown || isScrolledToPro) return@LaunchedEffect
        withFrameNanos {} // The field must be laid out to be brought into view
        proFieldRequester.bringIntoView()
        isScrolledToPro = true
    }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.activity_settings_title),
                onNavigateUp = onNavigateUp,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentPadding ->
        if (uiState == null) return@Scaffold

        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(contentPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = ContentMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.m),
            ) {
                SectionHeader(
                    title = stringResource(R.string.list_header_settings_permissions),
                    icon = R.drawable.ic_settings_section_permissions,
                )
                SelectorField(
                    title = stringResource(R.string.field_permissions_state_title),
                    description = FieldDescription.Single(
                        if (uiState.missingPermissionsCount == 0) {
                            stringResource(R.string.field_permissions_state_all_granted)
                        } else {
                            pluralStringResource(
                                R.plurals.field_permissions_state_missing,
                                uiState.missingPermissionsCount,
                                uiState.missingPermissionsCount,
                            )
                        }
                    ),
                    isError = uiState.missingPermissionsCount != 0,
                    onClick = onPermissionsClick,
                )
                SettingsSwitches(
                    switches = uiState.switches.filter { it.type.section == SettingsSection.PERMISSIONS },
                    onSwitchClick = onSwitchClick,
                    showFirstDivider = true,
                )

                // Scenario filters switch is available on all devices, the section is never empty
                SectionHeader(
                    title = stringResource(R.string.list_header_settings_ui),
                    icon = R.drawable.ic_settings_section_ui,
                )
                SettingsSwitches(
                    switches = uiState.switches.filter { it.type.section == SettingsSection.UI },
                    onSwitchClick = onSwitchClick,
                )

                SectionHeader(
                    title = stringResource(R.string.list_header_settings_app),
                    icon = R.drawable.ic_settings_section_app,
                )
                SelectorField(
                    title = stringResource(R.string.field_troubleshooting),
                    onClick = onTroubleshootingClick,
                )
                if (uiState.showPrivacySettings) {
                    HorizontalFieldDivider()
                    SelectorField(title = stringResource(R.string.field_privacy), onClick = onPrivacySettingsClick)
                }
                HorizontalFieldDivider()
                DataDisplayField(
                    title = stringResource(R.string.field_app_version),
                    description = FieldDescription.Single(uiState.appVersion),
                )
                if (uiState.pro != null) {
                    HorizontalFieldDivider()
                    ProSettingsField(
                        state = uiState.pro,
                        onCheckAgain = onProCheckAgain,
                        getPurchaseInfo = getProPurchaseInfo,
                        modifier = Modifier.bringIntoViewRequester(proFieldRequester),
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitches(
    switches: List<SettingsUiState.Switch>,
    onSwitchClick: (SettingsSwitch) -> Unit,
    showFirstDivider: Boolean = false,
) {
    switches.forEachIndexed { index, switch ->
        if (index != 0 || showFirstDivider) HorizontalFieldDivider()
        SwitchField(
            title = stringResource(switch.type.title),
            description = FieldDescription.Single(stringResource(switch.type.description)),
            checked = switch.checked,
            onCheckedChange = { onSwitchClick(switch.type) },
        )
    }
}

private val ContentMaxWidth = 800.dp

@ScreenPreviews
@Composable
private fun SettingsPreview() {
    KlickrTheme(dynamicColor = false) {
        Settings(
            uiState = SettingsUiState(
                switches = SettingsSwitch.entries.mapIndexed { index, type ->
                    SettingsUiState.Switch(type = type, checked = index % 2 == 0)
                },
                showPrivacySettings = true,
                pro = ProFieldUiState(
                    status = ProStatus.Verified(ProPurchase(orderId = "GPA.1234", purchaseTimeMs = 1_760_000_000_000)),
                    check = ProCheckState.IDLE,
                ),
                missingPermissionsCount = 1,
                appVersion = "4.1.2 - PlayStore - com.buzbuz.smartautoclicker",
            ),
            onNavigateUp = {},
            onSwitchClick = {},
            onPermissionsClick = {},
            onPrivacySettingsClick = {},
            onTroubleshootingClick = {},
            onProCheckAgain = {},
            getProPurchaseInfo = { null },
        )
    }
}
