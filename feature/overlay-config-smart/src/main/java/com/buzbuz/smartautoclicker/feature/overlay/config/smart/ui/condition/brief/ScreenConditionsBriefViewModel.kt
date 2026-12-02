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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.brief

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Point
import android.graphics.Rect

import androidx.annotation.ColorInt
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.TutorialRepository
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.state.TutorialState
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager
import com.buzbuz.smartautoclicker.core.domain.model.EXACT
import com.buzbuz.smartautoclicker.core.domain.model.IN_AREA
import com.buzbuz.smartautoclicker.core.domain.model.ConditionOperator
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.isConditionExpressionValid
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.getConditionIconRes
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedListState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ConditionExpressionUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.EditConditionExpressionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetConditionExpressionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetImageConditionBitmapUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetScreenConditionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetTriggerConditionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionVisualization
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.TriggerConditionUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.selection.TriggerConditionType

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [ScreenConditionsBriefScreen]. The event edition must be started before creating it. */
@OverlayViewModel
class ScreenConditionsBriefViewModel @Inject constructor(
    destination: OverlayDestination,
    private val editionRepository: EditionRepository,
    private val displayConfigManager: DisplayConfigManager,
    private val getImageConditionBitmap: GetImageConditionBitmapUseCase,
    private val getScreenConditionUiItem: GetScreenConditionUiItemUseCase,
    private val getTriggerConditionUiItem: GetTriggerConditionUiItemUseCase,
    private val getConditionExpression: GetConditionExpressionUseCase,
    private val editConditionExpression: EditConditionExpressionUseCase,
    tutorialRepository: TutorialRepository,
) : ViewModel() {

    /** The conditions and actions of the edited event when this brief was opened, restored to discard the changes. */
    private val initialConditions: List<Condition>? = editionRepository.editionState.getEditedEventConditions()
    private val initialActions: List<Action>? = editionRepository.editionState.getEditedEventActions()

    private val focusedIndex: MutableStateFlow<Int> =
        MutableStateFlow((destination as ScreenConditionsBriefDestination).initialFocusedIndex)

    /** The conditions identifiers of the last list displayed, to detect the new conditions. */
    private var displayedConditionIds: List<Identifier>? = null

    /** Null while loading. */
    val uiState: StateFlow<ScreenConditionsBriefUiState?> = combine(
        editionRepository.editionState.editedEventConditionsState.onEach(::focusNewCondition),
        focusedIndex,
        tutorialRepository.tutorialState.map { it is TutorialState.Started },
    ) { conditionsState, index, isTutorialStarted ->
        val conditions = conditionsState.value.orEmpty()
        val focused = if (conditions.isEmpty()) 0 else index.coerceIn(conditions.indices)
        val items = conditions.mapIndexed { conditionIndex, condition ->
            val isInError = !conditionsState.itemValidity.getOrElse(conditionIndex) { true }
            when (condition) {
                is ScreenCondition -> condition.toBriefItem(getScreenConditionUiItem(condition, isInError))
                is TriggerCondition -> getTriggerConditionUiItem(condition, isInError).toBriefItem()
            }
        }

        ScreenConditionsBriefUiState(
            conditions = items,
            focusedIndex = focused,
            visualization = conditions.getOrNull(focused)?.toBriefVisualization(),
            isAutoHideEnabled = !isTutorialStarted,
            expression = conditions.takeIf { it.isNotEmpty() }?.let(getConditionExpression::invoke),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setFocusedIndex(index: Int) {
        focusedIndex.value = index
    }

    /** @return the condition at [index], null if it doesn't exist. */
    fun getCondition(index: Int): Condition? =
        getEditedConditions()?.getOrNull(index)

    /**
     * Start the edition of [condition], one of the edited event or a newly created one, to configure it. A new one is
     * inserted after the focused condition by its dialog.
     */
    fun startConditionEdition(condition: Condition) {
        val conditions = getEditedConditions()
        if (conditions == null || conditions.any { it.id == condition.id }) {
            editionRepository.startConditionEdition(condition)
            return
        }

        editionRepository.startConditionEdition(condition, getNewConditionInsertionIndex(conditions))
    }

    /** @return the index of a new condition, right after the focused one. Null if no event is edited. */
    fun getNewConditionInsertionIndex(): Int? =
        getEditedConditions()?.let(::getNewConditionInsertionIndex)

    private fun getNewConditionInsertionIndex(conditions: List<Condition>): Int =
        if (conditions.isEmpty()) 0 else focusedIndex.value.coerceIn(conditions.indices) + 1

    /** Move the condition at [from] to [to], keeping it focused. */
    fun moveCondition(from: Int, to: Int) {
        if (from == to) return

        val conditions = getEditedConditions()?.toMutableList() ?: return
        if (from !in conditions.indices || to !in conditions.indices) return

        conditions.add(to, conditions.removeAt(from))
        editionRepository.updateConditionsOrder(conditions)
        focusedIndex.value = to
    }

    /**
     * Delete the condition at [index].
     *
     * @param force true to delete it even if actions are referencing it.
     * @return false if it was not deleted because it is referenced by actions, true otherwise.
     */
    fun deleteCondition(index: Int, force: Boolean = false): Boolean {
        val condition = getEditedConditions()?.getOrNull(index) ?: return true

        editionRepository.startConditionEdition(condition)
        if (!force && editionRepository.editionState.isEditedConditionReferencedByAction()) {
            editionRepository.stopConditionEdition()
            return false
        }

        editionRepository.deleteEditedCondition()
        return true
    }

    /** @return true if the conditions expression can be saved, false if the user must fix it or discard it. */
    fun isExpressionValid(): Boolean =
        getEditedConditions()?.isConditionExpressionValid() ?: true

    /** @return the expression of the edited conditions, null if there is none. */
    fun getExpression(): ConditionExpressionUiState? =
        getEditedConditions()?.takeIf { it.isNotEmpty() }?.let(getConditionExpression::invoke)

    /** @return the names of the edited conditions, in their order. */
    fun getConditionNames(): List<String> =
        getEditedConditions()?.map { it.name }.orEmpty()

    fun setStartParentheses(opening: Int) {
        editConditionExpression.setStartParentheses(opening)
    }

    fun setConnector(index: Int, closing: Int, @ConditionOperator operator: Int, opening: Int) {
        editConditionExpression.setConnector(index, closing, operator, opening)
    }

    fun setEndParentheses(closing: Int) {
        editConditionExpression.setEndParentheses(closing)
    }

    /** Restore the conditions and the actions of the edited event as they were when this brief was opened. */
    fun discardChanges() {
        val conditions = initialConditions ?: return
        val actions = initialActions ?: return
        editionRepository.restoreEditedEventChildren(conditions, actions)
    }

    /** Set the threshold of the screen condition at [index], as selected by the user while trying it. */
    fun updateConditionThreshold(index: Int, threshold: Int) {
        val condition = getEditedConditions()?.getOrNull(index) as? ScreenCondition ?: return
        if (condition.threshold == threshold) return

        editionRepository.apply {
            startConditionEdition(condition)
            updateEditedCondition(condition.copyCondition(threshold = threshold))
            upsertEditedCondition()
            stopConditionEdition()
        }
    }

    /**
     * @return the edited scenario and the screen condition at [index], to try it. Null if it doesn't exist, or if it is
     * a trigger condition, as those can't be tried.
     */
    fun getTryInfo(index: Int): Pair<Scenario, ScreenCondition>? {
        val scenario = editionRepository.editionState.getScenario() ?: return null
        val condition = getEditedConditions()?.getOrNull(index) as? ScreenCondition ?: return null

        return scenario to condition
    }

    suspend fun getConditionBitmap(condition: ScreenCondition.Image): Bitmap? =
        getImageConditionBitmap(condition)

    /**
     * Create a new color condition detecting the [color] on the pixel at [position], with the default values from the
     * configuration.
     *
     * @param context the Android Context, for the default condition name.
     */
    fun createColorCondition(context: Context, position: Point, @ColorInt color: Int): ScreenCondition.Color =
        editionRepository.editedItemsBuilder.createNewColorCondition(
            context = context,
            color = color,
            detectionArea = Rect(position.x, position.y, position.x + 1, position.y + 1),
        )

    /**
     * Create a new number condition, with the default values from the configuration.
     *
     * @param context the Android Context, for the default condition name.
     */
    fun createNumberCondition(context: Context): ScreenCondition.Number =
        editionRepository.editedItemsBuilder.createNewNumberCondition(context)

    /**
     * Create a new text condition, with the default values from the configuration.
     *
     * @param context the Android Context, for the default condition name.
     */
    fun createTextCondition(context: Context): ScreenCondition.Text =
        editionRepository.editedItemsBuilder.createNewTextCondition(context)

    /**
     * Create a new trigger condition of the selected [type], with the default values from the configuration.
     *
     * @param context the Android Context, for the default condition name.
     */
    fun createTriggerCondition(context: Context, type: TriggerConditionType): TriggerCondition =
        when (type) {
            TriggerConditionType.ON_BROADCAST_RECEIVED ->
                editionRepository.editedItemsBuilder.createNewOnBroadcastReceived(context)
            TriggerConditionType.ON_COUNTER_REACHED ->
                editionRepository.editedItemsBuilder.createNewOnCounterReached(context)
            TriggerConditionType.ON_TIMER_REACHED ->
                editionRepository.editedItemsBuilder.createNewOnTimerReached(context)
        }

    /** Focus the conditions added since the last list, such as a copied or a newly created one. */
    private fun focusNewCondition(state: EditedListState<Condition>) {
        val conditionIds = state.value?.map { it.id } ?: return
        val previousIds = displayedConditionIds
        displayedConditionIds = conditionIds
        if (previousIds == null) return

        val newConditionIndex = conditionIds.indexOfLast { it !in previousIds }
        if (newConditionIndex != -1) focusedIndex.value = newConditionIndex
    }

    private fun getEditedConditions(): List<Condition>? =
        editionRepository.editionState.getEditedEventConditions()

    private fun ScreenCondition.toBriefItem(item: ScreenConditionUiItem): ScreenConditionBriefItem =
        ScreenConditionBriefItem(
            id = item.id,
            name = item.name,
            details = ScreenConditionBriefDetails.Screen(
                shouldBeDetectedIcon = item.shouldBeDetectedIcon,
                shouldBeDetectedText =
                    if (shouldBeDetected) R.string.item_image_condition_visible
                    else R.string.item_image_condition_not_visible,
                threshold = threshold,
            ),
            icon = when (this) {
                is ScreenCondition.Color -> ScreenConditionBriefIcon.Color(color)
                is ScreenCondition.Image -> ScreenConditionBriefIcon.Drawable(R.drawable.ic_condition_image)
                is ScreenCondition.Number -> ScreenConditionBriefIcon.Drawable(R.drawable.ic_condition_number)
                is ScreenCondition.Text -> ScreenConditionBriefIcon.Drawable(R.drawable.ic_condition_text)
            },
            isInError = item.isInError,
        )

    private fun TriggerConditionUiItem.toBriefItem(): ScreenConditionBriefItem =
        ScreenConditionBriefItem(
            id = id,
            name = name,
            icon = ScreenConditionBriefIcon.Drawable(icon),
            details = ScreenConditionBriefDetails.Trigger(description),
            isInError = isInError,
        )

    private fun Condition.toBriefVisualization(): ScreenConditionBriefVisualization =
        when (this) {
            is ScreenCondition -> toScreenBriefVisualization()
            is TriggerCondition -> ScreenConditionBriefVisualization.Trigger(getConditionIconRes())
        }

    private fun ScreenCondition.toScreenBriefVisualization(): ScreenConditionBriefVisualization =
        when (this) {
            is ScreenCondition.Color ->
                ScreenConditionBriefVisualization.Color(Point(detectionArea.left, detectionArea.top))

            is ScreenCondition.Image -> {
                val inAreaDetection = detectionArea.takeIf { detectionType == IN_AREA }
                when {
                    detectionType == EXACT ->
                        ScreenConditionBriefVisualization.Image(this, imageArea = area, detectionArea = area)

                    inAreaDetection != null -> ScreenConditionBriefVisualization.Image(
                        condition = this,
                        imageArea = area.centeredIn(inAreaDetection),
                        detectionArea = inAreaDetection,
                    )

                    else -> {
                        val screenSize = displayConfigManager.displayConfig.sizePx
                        ScreenConditionBriefVisualization.Image(
                            condition = this,
                            imageArea = area.centeredIn(Rect(0, 0, screenSize.x, screenSize.y)),
                            detectionArea = null,
                        )
                    }
                }
            }

            is ScreenCondition.Number -> ScreenConditionBriefVisualization.Text(
                // The description of the comparison expected by the condition
                text = (getScreenConditionUiItem(this).visualization as ScreenConditionVisualization.Text).text,
                detectionArea = detectionArea,
            )

            is ScreenCondition.Text -> ScreenConditionBriefVisualization.Text(text, detectionArea)
        }
}

/** @return a rectangle of the same size, centered in [container]. */
private fun Rect.centeredIn(container: Rect): Rect {
    val left = container.left + (container.width() - width()) / 2
    val top = container.top + (container.height() - height()) / 2
    return Rect(left, top, left + width(), top + height())
}
