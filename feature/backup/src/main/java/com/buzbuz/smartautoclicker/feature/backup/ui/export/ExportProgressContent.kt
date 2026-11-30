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
package com.buzbuz.smartautoclicker.feature.backup.ui.export

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider

import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupError
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupFileInfo
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ExportStep
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.countText
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.numberText
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.backup.R
import com.buzbuz.smartautoclicker.feature.backup.ui.common.BackupButtonHeight
import com.buzbuz.smartautoclicker.feature.backup.ui.common.BackupContentMaxWidth
import com.buzbuz.smartautoclicker.feature.backup.ui.common.BackupErrorCard
import com.buzbuz.smartautoclicker.feature.backup.ui.common.BackupFileCard
import com.buzbuz.smartautoclicker.feature.backup.ui.common.BackupNote
import com.buzbuz.smartautoclicker.feature.backup.ui.common.BackupProgressCard
import com.buzbuz.smartautoclicker.feature.backup.ui.common.BackupSuccessHeader
import com.buzbuz.smartautoclicker.feature.backup.ui.common.fileLocationText
import com.buzbuz.smartautoclicker.feature.backup.ui.common.fileSizeText

/**
 * Content of the export screen once the export has started: progress card, then the result (or the error), with the
 * action buttons at the bottom. The buttons are disabled while exporting.
 */
@Composable
internal fun ExportProgressContent(
    state: ExportUiState.Working,
    onShareClick: () -> Unit,
    onDoneClick: () -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = BackupContentMaxWidth)
                .fillMaxSize()
                .padding(horizontal = KlickrTheme.spacing.xl),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(top = KlickrTheme.spacing.l, bottom = KlickrTheme.spacing.xl),
            ) {
                when (state) {
                    is ExportUiState.Exporting -> {
                        ExportProgressCard(state)
                        BackupNote(
                            icon = R.drawable.backup_ic_info,
                            text = stringResource(R.string.backup_keep_open_export),
                            modifier = Modifier.padding(
                                start = KlickrTheme.spacing.xs,
                                end = KlickrTheme.spacing.xs,
                                top = KlickrTheme.spacing.l,
                            ),
                        )
                    }

                    is ExportUiState.Exported -> {
                        ExportProgressCard(state)
                        BackupSuccessHeader(
                            title = stringResource(R.string.backup_export_success),
                            modifier = Modifier.padding(top = KlickrTheme.spacing.xxl, bottom = KlickrTheme.spacing.l),
                        )
                        BackupFileCard(
                            name = state.file.name,
                            details = state.file.location?.let { fileLocationText(it) },
                        )
                    }

                    is ExportUiState.Failed -> BackupErrorCard(
                        title = stringResource(R.string.backup_export_error_title),
                        cause = state.cause,
                    )
                }
            }

            ExportActionButtons(
                state = state,
                onShareClick = onShareClick,
                onDoneClick = onDoneClick,
                onRetryClick = onRetryClick,
                modifier = Modifier.padding(bottom = KlickrTheme.spacing.xxl),
            )
        }
    }
}

@Composable
private fun ExportProgressCard(state: ExportUiState.Working) {
    val (detail, progress) = when (state) {
        is ExportUiState.Exporting -> exportStepText(state.step, state.done, state.total) to state.progress
        is ExportUiState.Exported -> exportDoneText(state.imageCount, state.scenarioCount) to 1f
        is ExportUiState.Failed -> return
    }

    BackupProgressCard(
        title = stringResource(R.string.backup_export_running),
        progress = progress,
        progressDescription = stringResource(R.string.backup_export_progress_desc),
        detail = detail,
        footer = exportSummaryText(state.scenarioCount, state.sizeBytes),
    )
}

/** `[share] [done]` once exported, `[done] [try again]` on error. */
@Composable
private fun ExportActionButtons(
    state: ExportUiState.Working,
    onShareClick: () -> Unit,
    onDoneClick: () -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isEnabled = state !is ExportUiState.Exporting

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
    ) {
        if (state is ExportUiState.Failed) {
            OutlinedButton(onClick = onDoneClick, modifier = ActionButtonModifier.weight(1f)) {
                Text(text = stringResource(R.string.backup_done))
            }
            Button(onClick = onRetryClick, modifier = ActionButtonModifier.weight(1f)) {
                Text(text = stringResource(R.string.backup_try_again))
            }
            return@Row
        }

        OutlinedButton(
            onClick = onShareClick,
            modifier = ActionButtonModifier.weight(1f),
            enabled = isEnabled,
            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
        ) {
            Icon(
                painter = painterResource(R.drawable.backup_ic_share),
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.IconSize),
            )
            Text(
                text = stringResource(R.string.backup_share),
                modifier = Modifier.padding(start = ButtonDefaults.IconSpacing),
            )
        }
        Button(onClick = onDoneClick, modifier = ActionButtonModifier.weight(1f), enabled = isEnabled) {
            Text(text = stringResource(R.string.backup_done))
        }
    }
}

@Composable
private fun exportStepText(step: ExportStep, done: Int, total: Int): String =
    stringResource(
        when (step) {
            ExportStep.WRITING_SCENARIOS -> R.string.backup_export_step_scenarios
            ExportStep.PACKING_IMAGES -> R.string.backup_export_step_images
        },
        numberText(done.toLong()),
        numberText(total.toLong()),
    )

@Composable
private fun exportDoneText(imageCount: Int, scenarioCount: Int): String {
    val (textRes, count) =
        if (imageCount > 0) R.string.backup_export_done_images to imageCount
        else R.string.backup_export_done_scenarios to scenarioCount
    val countText = numberText(count.toLong())

    return stringResource(textRes, countText, countText)
}

/** "3 scenarios · 14 MB", or "3 scenarios" when the size is unknown. */
@Composable
private fun exportSummaryText(scenarioCount: Int, sizeBytes: Long?): String {
    val scenarios = countText(R.plurals.backup_scenario_count, scenarioCount.toLong())
    return if (sizeBytes == null) scenarios
    else stringResource(R.string.backup_export_summary, scenarios, fileSizeText(sizeBytes))
}

private val ActionButtonModifier = Modifier.heightIn(min = BackupButtonHeight)

private class ExportProgressPreviewProvider : PreviewParameterProvider<ExportUiState.Working> {
    override val values: Sequence<ExportUiState.Working> = sequenceOf(
        ExportUiState.Exporting(
            scenarioCount = 3,
            sizeBytes = 14_000_000,
            step = ExportStep.PACKING_IMAGES,
            done = 18,
            total = 31,
            progress = 0.6f,
        ),
        ExportUiState.Exported(
            scenarioCount = 3,
            sizeBytes = 14_000_000,
            imageCount = 31,
            file = BackupFileInfo(
                uri = Uri.EMPTY,
                name = "klickr_backup_2026-11-30.zip",
                sizeBytes = 14_000_000,
                createdAtMs = null,
                location = "Documents/Klickr",
            ),
        ),
        ExportUiState.Failed(scenarioCount = 3, sizeBytes = 14_000_000, cause = BackupError.NO_SPACE),
    )
}

@ScreenPreviews
@Composable
private fun ExportProgressContentPreview(
    @PreviewParameter(ExportProgressPreviewProvider::class) state: ExportUiState.Working,
) {
    KlickrTheme(dynamicColor = false) {
        Surface {
            ExportProgressContent(state = state, onShareClick = {}, onDoneClick = {}, onRetryClick = {})
        }
    }
}
