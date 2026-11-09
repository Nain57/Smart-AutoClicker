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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.brief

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
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedListState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetImageConditionBitmapUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetScreenConditionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionVisualization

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
    tutorialRepository: TutorialRepository,
) : ViewModel() {

    private val focusedIndex: MutableStateFlow<Int> =
        MutableStateFlow((destination as ScreenConditionsBriefDestination).initialFocusedIndex)

    /** The conditions identifiers of the last list displayed, to detect the new conditions. */
    private var displayedConditionIds: List<Identifier>? = null

    /** Null while loading. */
    val uiState: StateFlow<ScreenConditionsBriefUiState?> = combine(
        editionRepository.editionState.editedEventScreenConditionsState.onEach(::focusNewCondition),
        focusedIndex,
        tutorialRepository.tutorialState.map { it is TutorialState.Started },
    ) { conditionsState, index, isTutorialStarted ->
        val conditions = conditionsState.value.orEmpty()
        val focused = if (conditions.isEmpty()) 0 else index.coerceIn(conditions.indices)
        val items = conditions.mapIndexed { conditionIndex, condition ->
            getScreenConditionUiItem(
                condition = condition,
                isInError = !conditionsState.itemValidity.getOrElse(conditionIndex) { true },
            )
        }

        ScreenConditionsBriefUiState(
            conditions = conditions.zip(items) { condition, item -> condition.toBriefItem(item) },
            focusedIndex = focused,
            visualization = conditions.getOrNull(focused)?.toBriefVisualization(items[focused]),
            isAutoHideEnabled = !isTutorialStarted,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setFocusedIndex(index: Int) {
        focusedIndex.value = index
    }

    /** @return the condition at [index], null if it doesn't exist. */
    fun getCondition(index: Int): ScreenCondition? =
        editionRepository.editionState.getEditedEventScreenConditions()?.getOrNull(index)

    /** Start the edition of [condition], one of the edited event or a newly created one, to configure it. */
    fun startConditionEdition(condition: ScreenCondition) {
        editionRepository.startConditionEdition(condition)
    }

    /** Move the condition at [from] to [to], keeping it focused. */
    fun moveCondition(from: Int, to: Int) {
        if (from == to) return

        val conditions = editionRepository.editionState.getEditedEventScreenConditions()?.toMutableList() ?: return
        if (from !in conditions.indices || to !in conditions.indices) return

        conditions.add(to, conditions.removeAt(from))
        editionRepository.updateScreenConditionsOrder(conditions)
        focusedIndex.value = to
    }

    /**
     * Delete the condition at [index].
     *
     * @param force true to delete it even if actions are referencing it.
     * @return false if it was not deleted because it is referenced by actions, true otherwise.
     */
    fun deleteCondition(index: Int, force: Boolean = false): Boolean {
        val conditions = editionRepository.editionState.getEditedEventScreenConditions() ?: return true
        val condition = conditions.getOrNull(index) ?: return true

        editionRepository.startConditionEdition(condition)
        if (!force && editionRepository.editionState.isEditedConditionReferencedByAction()) {
            editionRepository.stopConditionEdition()
            return false
        }

        editionRepository.deleteEditedCondition()
        return true
    }

    /** Set the threshold of the condition at [index], as selected by the user while trying it. */
    fun updateConditionThreshold(index: Int, threshold: Int) {
        val condition = editionRepository.editionState.getEditedEventScreenConditions()
            ?.getOrNull(index)
            ?: return
        if (condition.threshold == threshold) return

        editionRepository.apply {
            startConditionEdition(condition)
            updateEditedCondition(condition.copyCondition(threshold = threshold))
            upsertEditedCondition()
            stopConditionEdition()
        }
    }

    /** @return the edited scenario and the condition at [index], to try it. Null if it doesn't exist. */
    fun getTryInfo(index: Int): Pair<Scenario, ScreenCondition>? {
        val scenario = editionRepository.editionState.getScenario() ?: return null
        val condition = editionRepository.editionState.getEditedEventScreenConditions()
            ?.getOrNull(index)
            ?: return null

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

    /** Focus the conditions added since the last list, such as a copied or a newly created one. */
    private fun focusNewCondition(state: EditedListState<ScreenCondition>) {
        val conditionIds = state.value?.map { it.id } ?: return
        val previousIds = displayedConditionIds
        displayedConditionIds = conditionIds
        if (previousIds == null) return

        val newConditionIndex = conditionIds.indexOfLast { it !in previousIds }
        if (newConditionIndex != -1) focusedIndex.value = newConditionIndex
    }

    private fun ScreenCondition.toBriefItem(item: ScreenConditionUiItem): ScreenConditionBriefItem =
        ScreenConditionBriefItem(
            id = item.id,
            name = item.name,
            shouldBeDetectedIcon = item.shouldBeDetectedIcon,
            shouldBeDetectedText =
                if (shouldBeDetected) R.string.item_image_condition_visible
                else R.string.item_image_condition_not_visible,
            threshold = threshold,
            icon = when (this) {
                is ScreenCondition.Color -> ScreenConditionBriefIcon.Color(color)
                is ScreenCondition.Image -> ScreenConditionBriefIcon.Drawable(R.drawable.ic_condition_image)
                is ScreenCondition.Number -> ScreenConditionBriefIcon.Drawable(R.drawable.ic_condition_number)
                is ScreenCondition.Text -> ScreenConditionBriefIcon.Drawable(R.drawable.ic_condition_text)
            },
            isInError = item.isInError,
        )

    private fun ScreenCondition.toBriefVisualization(item: ScreenConditionUiItem): ScreenConditionBriefVisualization =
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
                text = (item.visualization as ScreenConditionVisualization.Text).text,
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
