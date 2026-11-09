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
package com.buzbuz.smartautoclicker.feature.launcher.domain.usecase

import android.net.Uri

import com.buzbuz.smartautoclicker.core.base.di.Dispatcher
import com.buzbuz.smartautoclicker.core.base.di.HiltCoroutineDispatchers.IO
import com.buzbuz.smartautoclicker.core.common.backup.domain.Backup
import com.buzbuz.smartautoclicker.core.common.backup.domain.BackupRepository
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn

import javax.inject.Inject

/** Imports or exports scenarios from/to a backup file, adapting them to the current screen size. */
class BackupScenariosUseCase @Inject constructor(
    @param:Dispatcher(IO) private val ioDispatcher: CoroutineDispatcher,
    private val repository: BackupRepository,
    private val displayConfigManager: DisplayConfigManager,
) {

    /**
     * @param zipFileUri the uri of the backup file to read, provided by the DocumentProvider.
     * @return the progress of the import.
     */
    fun import(zipFileUri: Uri): Flow<Backup> =
        repository.restoreScenarioBackup(zipFileUri, displayConfigManager.displayConfig.sizePx)
            .flowOn(ioDispatcher)

    /**
     * @param zipFileUri the uri of the backup file to write, provided by the DocumentProvider.
     * @param dumbScenarioIds the database identifiers of the dumb scenarios to export.
     * @param smartScenarioIds the database identifiers of the smart scenarios to export.
     * @return the progress of the export.
     */
    fun export(zipFileUri: Uri, dumbScenarioIds: List<Long>, smartScenarioIds: List<Long>): Flow<Backup> =
        repository.createScenarioBackup(
            zipFileUri = zipFileUri,
            dumbScenarios = dumbScenarioIds,
            smartScenarios = smartScenarioIds,
            screenSize = displayConfigManager.displayConfig.sizePx,
        ).flowOn(ioDispatcher)
}
