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

import androidx.annotation.DrawableRes

import com.buzbuz.smartautoclicker.core.base.interfaces.Identifiable
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionVisualization

/**
 * Ui State for the [com.buzbuz.smartautoclicker.feature.launcher.scenarios.list.ScenarioListScreen].
 *
 * @param type the current ui type.
 * @param isSearchAvailable true if the user can search for a scenario.
 * @param canExport true if at least one scenario is selected for the export.
 * @param listContent the content of the scenario list.
 * @param dialog the dialog displayed above the list, null if there is none.
 * @param needsConditionMigration true if the legacy image conditions must be migrated.
 */
data class ScenarioListUiState(
    val type: Type,
    val isSearchAvailable: Boolean,
    val canExport: Boolean,
    val listContent: List<Item>,
    val dialog: Dialog?,
    val needsConditionMigration: Boolean,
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

        data class SortItem(
            val sortType: ScenarioSortType,
            val smartVisible: Boolean,
            val dumbVisible: Boolean,
            val changeOrderChecked: Boolean,
        ): Item()

        sealed class ScenarioItem(val displayName: String): Item() {

            abstract val scenario: Identifiable
            abstract val lastStartTimestamp: Long
            abstract val startCount: Long

            sealed class Empty(displayName: String) : ScenarioItem(displayName) {
                data class Dumb(
                    override val scenario: DumbScenario,
                    override val lastStartTimestamp: Long,
                    override val startCount: Long,
                ) : Empty(displayName = scenario.name)

                data class Smart(
                    override val scenario: Scenario,
                    override val lastStartTimestamp: Long,
                    override val startCount: Long,
                ) : Empty(displayName = scenario.name)
            }

            sealed class Valid(displayName: String) : ScenarioItem(displayName) {

                abstract val showExportCheckbox: Boolean
                abstract val checkedForExport: Boolean
                abstract val expanded: Boolean

                abstract fun getScenarioId(): Long

                data class Dumb(
                    override val scenario: DumbScenario,
                    override val showExportCheckbox: Boolean = false,
                    override val checkedForExport: Boolean = false,
                    override val expanded: Boolean = false,
                    override val lastStartTimestamp: Long,
                    override val startCount: Long,
                    val clickCount: Int,
                    val gestureCount: Int,
                    val pauseCount: Int,
                    val repeatText: String,
                    val maxDurationText: String,
                ) : Valid(displayName = scenario.name) {
                    override fun getScenarioId(): Long = scenario.id.databaseId
                }

                data class Smart(
                    override val scenario: Scenario,
                    override val showExportCheckbox: Boolean = false,
                    override val checkedForExport: Boolean = false,
                    override val expanded: Boolean = false,
                    override val lastStartTimestamp: Long,
                    override val startCount: Long,
                    val eventsItems: List<EventItem>,
                    val eventCount: Int,
                    val detectionQuality: Int,
                ) : Valid(displayName = scenario.name) {

                    override fun getScenarioId(): Long = scenario.id.databaseId

                    /** @param visualization the visualization of the event, null if it has no conditions. */
                    data class EventItem(
                        val id: Long,
                        val eventName: String,
                        val actionsCount: Int,
                        val conditionsCount: Int,
                        val visualization: EventVisualization?,
                    )

                    /** How an event is represented in its card. */
                    sealed interface EventVisualization {
                        /** The event has at least one screen condition: the first one is displayed. */
                        data class Screen(val condition: ScreenConditionVisualization) : EventVisualization
                        /** The event only has trigger conditions: the type icon of the first one is displayed. */
                        data class Trigger(@param:DrawableRes val icon: Int) : EventVisualization
                    }
                }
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
