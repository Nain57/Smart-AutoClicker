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
package com.buzbuz.smartautoclicker.feature.launcher.ui.settings.permissions

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.core.common.designsystem.components.appbar.AppTopBar
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.Chevron
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.TitleAndDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.ServicePermission
import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.ServicePermissionState

import com.buzbuz.smartautoclicker.core.common.designsystem.R as DesignSystemR
import com.buzbuz.smartautoclicker.core.common.permissions.R as PermissionsR

/** Displays the state of the permissions used by Klick'r, and allows to request them. */
@Composable
fun PermissionsScreen(
    onNavigateUp: () -> Unit,
    viewModel: PermissionsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalActivity.current as? ComponentActivity

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    Permissions(
        permissions = uiState,
        onNavigateUp = dropUnlessResumed(block = onNavigateUp),
        onPermissionClick = { permission ->
            activity?.let { viewModel.requestPermission(it, permission) }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Permissions(
    permissions: List<ServicePermissionState>,
    onNavigateUp: () -> Unit,
    onPermissionClick: (ServicePermission) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.activity_permissions_title),
                onNavigateUp = onNavigateUp,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentPadding ->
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
                permissions.forEachIndexed { index, state ->
                    if (index != 0) HorizontalFieldDivider()
                    PermissionItem(
                        state = state,
                        onClick = dropUnlessResumed { onPermissionClick(state.permission) },
                    )
                }
            }
        }
    }
}

/** A granted permission can't be revoked from Klick'r, there is nothing to request. */
@Composable
private fun PermissionItem(
    state: ServicePermissionState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = KlickrTheme.dimensions.fieldMinHeight)
            .clickable(enabled = !state.isGranted, role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TitleAndDescription(
            title = stringResource(state.permission.titleRes),
            description = FieldDescription.Single(
                stringResource(
                    if (state.isGranted) R.string.field_permission_granted
                    else R.string.field_permission_not_granted
                )
            ),
            isError = !state.isGranted,
            modifier = Modifier.weight(1f),
        )

        if (state.isGranted) {
            Icon(
                painter = painterResource(DesignSystemR.drawable.ds_ic_confirm),
                contentDescription = null,
                tint = KlickrTheme.colors.success,
            )
        } else {
            Chevron()
        }
    }
}

@get:StringRes
private val ServicePermission.titleRes: Int
    get() = when (this) {
        ServicePermission.OVERLAY -> PermissionsR.string.dialog_title_permission_overlay
        ServicePermission.ACCESSIBILITY_SERVICE -> PermissionsR.string.dialog_title_permission_accessibility
        ServicePermission.NOTIFICATION -> PermissionsR.string.dialog_title_permission_notification
    }

private val ContentMaxWidth = 800.dp

@ScreenPreviews
@Composable
private fun PermissionsPreview() {
    KlickrTheme(dynamicColor = false) {
        Permissions(
            permissions = ServicePermission.entries.mapIndexed { index, permission ->
                ServicePermissionState(permission = permission, isGranted = index % 2 == 0)
            },
            onNavigateUp = {},
            onPermissionClick = {},
        )
    }
}

@ComponentPreviews
@Composable
private fun PermissionItemPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column {
                PermissionItem(
                    state = ServicePermissionState(permission = ServicePermission.ACCESSIBILITY_SERVICE, isGranted = false),
                    onClick = {},
                )
                PermissionItem(
                    state = ServicePermissionState(permission = ServicePermission.OVERLAY, isGranted = true),
                    onClick = {},
                )
            }
        }
    }
}
