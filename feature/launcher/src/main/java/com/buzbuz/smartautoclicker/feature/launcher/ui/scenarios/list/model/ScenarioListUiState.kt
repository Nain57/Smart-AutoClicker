/*
 * Copyright (C) 2024 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model

import com.buzbuz.smartautoclicker.core.base.interfaces.Identifiable
import com.buzbuz.smartautoclicker.core.common.qstile.domain.model.TileBinding
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroupSummary
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortType

/**
 * Ui State for the [com.buzbuz.smartautoclicker.feature.launcher.scenarios.list.ScenarioListScreen].
 *
 * @param type the current ui type.
 * @param isSearchAvailable true if the user can search for a scenario.
 * @param canExport true if at least one scenario is selected for the export.
 * @param listContent the content of the scenario list.
 * @param dialog the dialog displayed above the list, null if there is none.
 * @param needsConditionMigration true if the legacy image conditions must be migrated.
 * @param unboundTile the tile binding just removed by the user, that can still be restored. Null if there is none.
 */
data class ScenarioListUiState(
    val type: Type,
    val isSearchAvailable: Boolean,
    val canExport: Boolean,
    val listContent: List<Item>,
    val dialog: Dialog?,
    val needsConditionMigration: Boolean,
    val unboundTile: TileBinding? = null,
) {

    /** True when there is no scenario at all, the user can only create one. */
    val isEmpty: Boolean
        get() = listContent.isEmpty() && type == Type.SELECTION

    /** Possible states for the ScenarioListScreen. */
    enum class Type {
        /** The user can select a scenario to be played/edited.*/
        SELECTION,
        /** The user is searching for a scenario. */
        SEARCH,
        /** The user is selecting the scenarios to export. */
        EXPORT,
    }

    /** The dialogs displayed by the ScenarioListScreen. */
    sealed class Dialog {
        /** Ask the user to confirm the deletion of [item]. */
        data class DeleteScenario(val item: Item.ScenarioItem) : Dialog()
        /** Let the user choose between importing and exporting scenarios. */
        data object ImportExport : Dialog()
    }

    sealed class Item {

        /** Unique identifier of the item in the list, stable across its updates. */
        abstract val key: String

        data class SortItem(
            val sortType: ScenarioSortType,
            val smartVisible: Boolean,
            val dumbVisible: Boolean,
            val changeOrderChecked: Boolean,
        ) : Item() {
            override val key: String = "sort"
        }

        /** Tells the user how to select the scenarios to backup. */
        data object BackupHint : Item() {
            override val key: String = "backup_hint"
        }

        sealed class ScenarioItem : Item() {

            abstract val scenario: Identifiable
            abstract val displayName: String
            /** Timestamp of the last start of the scenario, 0 if it was never started. */
            abstract val lastStartTimestamp: Long
            abstract val startCount: Long
            /** True if the details of the scenario are displayed. */
            abstract val expanded: Boolean
            /** The Quick Settings tile slot bound to this scenario, null if there is none. */
            abstract val tileSlot: Int?
            /** True if the scenario has no content yet, it can't be part of a backup. */
            abstract val isEmpty: Boolean
            /** True if selected for the backup, false if not. Null when the user isn't selecting scenarios to backup. */
            abstract val backupSelection: Boolean?

            /** @param groups the event groups of the scenario, ordered by priority. */
            data class Smart(
                override val scenario: Scenario,
                override val lastStartTimestamp: Long,
                override val startCount: Long,
                override val expanded: Boolean = false,
                override val tileSlot: Int? = null,
                override val backupSelection: Boolean? = null,
                val groups: List<EventGroupSummary>,
                val eventCount: Int,
            ) : ScenarioItem() {
                override val key: String = "smart/${scenario.id.databaseId}"
                override val displayName: String = scenario.name
                override val isEmpty: Boolean = eventCount == 0
            }

            /**
             * @param repeatCount the number of times the actions are executed, null if infinite.
             * @param maxDurationMin the maximum duration of the scenario in minutes, null if infinite.
             */
            data class Dumb(
                override val scenario: DumbScenario,
                override val lastStartTimestamp: Long,
                override val startCount: Long,
                override val expanded: Boolean = false,
                override val tileSlot: Int? = null,
                override val backupSelection: Boolean? = null,
                val clickCount: Int,
                val swipeCount: Int,
                val pauseCount: Int,
                val repeatCount: Int?,
                val maxDurationMin: Int?,
            ) : ScenarioItem() {
                override val key: String = "dumb/${scenario.id.databaseId}"
                override val displayName: String = scenario.name
                val actionCount: Int = clickCount + swipeCount + pauseCount
                override val isEmpty: Boolean = actionCount == 0
            }
        }
    }
}

/** A request for the backup of scenarios, handled by the backup dialog. */
sealed class BackupRequest {
    data object Import : BackupRequest()
    data class Export(
        val smartScenarioIds: Collection<Long>,
        val dumbScenarioIds: Collection<Long>,
    ) : BackupRequest()
}
