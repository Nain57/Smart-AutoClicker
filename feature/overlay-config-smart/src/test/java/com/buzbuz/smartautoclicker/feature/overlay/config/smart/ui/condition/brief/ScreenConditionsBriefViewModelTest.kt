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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.brief

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Point
import android.graphics.Rect
import android.os.Build

import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRAlphabet
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.TutorialRepository
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.state.TutorialState
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.EXACT
import com.buzbuz.smartautoclicker.core.domain.model.IN_AREA
import com.buzbuz.smartautoclicker.core.domain.model.OR
import com.buzbuz.smartautoclicker.core.domain.model.WHOLE_SCREEN
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ConditionLink
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedListState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ConditionConnectorUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.EditConditionExpressionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetConditionExpressionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetImageConditionBitmapUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.testLinkedCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetScreenConditionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetTriggerConditionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionVisualization

import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder

import kotlinx.coroutines.Dispatchers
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
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class ScreenConditionsBriefViewModelTest {

    private val conditionsStateFlow = MutableStateFlow(conditionsState(emptyList()))
    private val tutorialStateFlow = MutableStateFlow<TutorialState>(TutorialState.Stopped)

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)
    private val mockDisplayConfigManager: DisplayConfigManager = mockk()
    private val mockGetImageConditionBitmap: GetImageConditionBitmapUseCase = mockk()
    private val mockTutorialRepository: TutorialRepository = mockk()

    private lateinit var context: Context
    private lateinit var viewModel: ScreenConditionsBriefViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = RuntimeEnvironment.getApplication()

        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionState.editedEventConditionsState } returns conditionsStateFlow
        every { mockEditionState.getEditedEventConditions<Condition>() } answers { conditionsStateFlow.value.value }
        every { mockEditionRepository.updateConditionsOrder(any()) } answers {
            conditionsStateFlow.value = conditionsState(firstArg())
        }
        every { mockEditionRepository.updateEditedEventConditions(any()) } answers {
            conditionsStateFlow.value = conditionsState(firstArg())
        }
        every { mockTutorialRepository.tutorialState } returns tutorialStateFlow
        every { mockDisplayConfigManager.displayConfig } returns mockk { every { sizePx } returns SCREEN_SIZE }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `conditions are displayed with the initial focused one`() = runTest {
        val conditions = listOf(colorCondition(id = 1), textCondition(id = 2))
        createViewModel(conditions, initialFocusedIndex = 1)
        collectUiState()

        val uiState = uiState()
        assertEquals(conditions.map { it.id }, uiState.conditions.map { it.id })
        assertEquals(1, uiState.focusedIndex)
        assertEquals(ScreenConditionBriefVisualization.Text(TEXT, TEXT_AREA), uiState.visualization)
    }

    @Test
    fun `initial focused index is kept in the conditions bounds`() = runTest {
        createViewModel(listOf(colorCondition(id = 1), textCondition(id = 2)), initialFocusedIndex = 5)
        collectUiState()

        assertEquals(1, uiState().focusedIndex)
    }

    @Test
    fun `no conditions have no visualization`() = runTest {
        createViewModel(emptyList(), initialFocusedIndex = 3)
        collectUiState()

        assertTrue(uiState().conditions.isEmpty())
        assertEquals(0, uiState().focusedIndex)
        assertNull(uiState().visualization)
    }

    @Test
    fun `invalid conditions are in error`() = runTest {
        createViewModel(emptyList())
        conditionsStateFlow.value = conditionsState(
            conditions = listOf(colorCondition(id = 1), colorCondition(id = 2)),
            itemValidity = listOf(true, false),
        )
        collectUiState()

        assertEquals(listOf(false, true), uiState().conditions.map { it.isInError })
    }

    @Test
    fun `auto hide is disabled while a tutorial is running`() = runTest {
        createViewModel(listOf(colorCondition(id = 1)))
        collectUiState()
        assertTrue(uiState().isAutoHideEnabled)

        tutorialStateFlow.value = TutorialState.Started(
            tutorial = mockk(),
            isCompleted = false,
            isCurrentStepStarted = true,
            currentStep = null,
        )

        assertFalse(uiState().isAutoHideEnabled)
    }

    @Test
    fun `focused condition is visualized`() = runTest {
        createViewModel(listOf(colorCondition(id = 1), textCondition(id = 2)))
        collectUiState()
        assertEquals(ScreenConditionBriefVisualization.Color(Point(COLOR_AREA.left, COLOR_AREA.top)), uiState().visualization)

        viewModel.setFocusedIndex(1)

        assertEquals(1, uiState().focusedIndex)
        assertEquals(ScreenConditionBriefVisualization.Text(TEXT, TEXT_AREA), uiState().visualization)
    }

    @Test
    fun `exact image condition is visualized at its position`() = runTest {
        val condition = imageCondition(detectionType = EXACT)
        createViewModel(listOf(condition))
        collectUiState()

        assertEquals(
            ScreenConditionBriefVisualization.Image(condition, imageArea = IMAGE_AREA, detectionArea = IMAGE_AREA),
            uiState().visualization,
        )
    }

    @Test
    fun `in area image condition is visualized centered in its detection area`() = runTest {
        val condition = imageCondition(detectionType = IN_AREA, detectionArea = Rect(100, 200, 300, 600))
        createViewModel(listOf(condition))
        collectUiState()

        assertEquals(
            ScreenConditionBriefVisualization.Image(
                condition = condition,
                imageArea = Rect(180, 390, 220, 410),
                detectionArea = Rect(100, 200, 300, 600),
            ),
            uiState().visualization,
        )
    }

    @Test
    fun `whole screen image condition is visualized centered on the screen`() = runTest {
        val condition = imageCondition(detectionType = WHOLE_SCREEN)
        createViewModel(listOf(condition))
        collectUiState()

        assertEquals(
            ScreenConditionBriefVisualization.Image(
                condition = condition,
                imageArea = Rect(520, 950, 560, 970),
                detectionArea = null,
            ),
            uiState().visualization,
        )
    }

    @Test
    fun `number condition is visualized with its comparison`() = runTest {
        val condition = numberCondition(id = 1)
        createViewModel(listOf(condition))
        collectUiState()

        val expectedText = (GetScreenConditionUiItemUseCase(context)(condition).visualization
                as ScreenConditionVisualization.Text).text
        assertEquals(ScreenConditionBriefVisualization.Text(expectedText, TEXT_AREA), uiState().visualization)
    }

    @Test
    fun `conditions are displayed with their detection values`() = runTest {
        createViewModel(listOf(colorCondition(id = 1).copy(shouldBeDetected = false), textCondition(id = 2)))
        collectUiState()

        assertEquals(
            listOf(
                ScreenConditionBriefItem(
                    id = Identifier(id = 1L),
                    name = "Color 1",
                    details = ScreenConditionBriefDetails.Screen(
                        shouldBeDetectedIcon = R.drawable.ds_ic_cancel,
                        shouldBeDetectedText = R.string.item_image_condition_not_visible,
                        threshold = THRESHOLD,
                    ),
                    icon = ScreenConditionBriefIcon.Color(0xFFFF0000.toInt()),
                    isInError = false,
                ),
                ScreenConditionBriefItem(
                    id = Identifier(id = 2L),
                    name = "Text 2",
                    details = ScreenConditionBriefDetails.Screen(
                        shouldBeDetectedIcon = R.drawable.ds_ic_confirm,
                        shouldBeDetectedText = R.string.item_image_condition_visible,
                        threshold = THRESHOLD,
                    ),
                    icon = ScreenConditionBriefIcon.Drawable(R.drawable.ic_condition_text),
                    isInError = false,
                ),
            ),
            uiState().conditions,
        )
    }

    @Test
    fun `image condition icon is the image condition type`() = runTest {
        createViewModel(listOf(imageCondition(detectionType = WHOLE_SCREEN)))
        collectUiState()

        assertEquals(
            ScreenConditionBriefIcon.Drawable(R.drawable.ic_condition_image),
            uiState().conditions.single().icon,
        )
    }

    @Test
    fun `trigger condition is displayed with its type icon and description`() = runTest {
        val condition = timerCondition(id = 5)
        createViewModel(listOf(condition))
        collectUiState()

        val expected = GetTriggerConditionUiItemUseCase(context)(condition)
        assertEquals(
            ScreenConditionBriefItem(
                id = Identifier(id = 5L),
                name = "Timer 5",
                icon = ScreenConditionBriefIcon.Drawable(R.drawable.ic_condition_timer_reached),
                details = ScreenConditionBriefDetails.Trigger(expected.description),
                isInError = false,
            ),
            uiState().conditions.single(),
        )
    }

    @Test
    fun `trigger condition is visualized with its type icon`() = runTest {
        createViewModel(listOf(colorCondition(id = 1), timerCondition(id = 2)), initialFocusedIndex = 1)
        collectUiState()

        assertEquals(
            ScreenConditionBriefVisualization.Trigger(R.drawable.ic_condition_timer_reached),
            uiState().visualization,
        )
    }

    @Test
    fun `trigger condition can't be tried`() = runTest {
        every { mockEditionState.getScenario() } returns mockk()
        createViewModel(listOf(timerCondition(id = 1)))

        assertNull(viewModel.getTryInfo(0))
    }

    @Test
    fun `trigger condition threshold is not updated`() = runTest {
        createViewModel(listOf(timerCondition(id = 1)))

        viewModel.updateConditionThreshold(0, threshold = 20)

        verify(exactly = 0) { mockEditionRepository.startConditionEdition(any()) }
    }

    @Test
    fun `screen and trigger conditions are moved together`() = runTest {
        val conditions = listOf(colorCondition(id = 1), timerCondition(id = 2))
        createViewModel(conditions)
        collectUiState()

        viewModel.moveCondition(from = 1, to = 0)

        verify { mockEditionRepository.updateConditionsOrder(listOf(conditions[1], conditions[0])) }
    }

    @Test
    fun `new condition is focused`() = runTest {
        val conditions = listOf(colorCondition(id = 1), colorCondition(id = 2))
        createViewModel(conditions)
        collectUiState()

        conditionsStateFlow.value = conditionsState(conditions + textCondition(id = 3))

        assertEquals(2, uiState().focusedIndex)
        assertEquals(ScreenConditionBriefVisualization.Text(TEXT, TEXT_AREA), uiState().visualization)
    }

    @Test
    fun `new condition inserted in the middle is focused`() = runTest {
        val conditions = listOf(colorCondition(id = 1), colorCondition(id = 2))
        createViewModel(conditions)
        collectUiState()

        conditionsStateFlow.value = conditionsState(listOf(conditions[0], textCondition(id = 3), conditions[1]))

        assertEquals(1, uiState().focusedIndex)
    }

    @Test
    fun `edited condition keeps the focus`() = runTest {
        val conditions = listOf(colorCondition(id = 1), colorCondition(id = 2))
        createViewModel(conditions)
        collectUiState()
        viewModel.setFocusedIndex(1)

        conditionsStateFlow.value = conditionsState(listOf(conditions[0], conditions[1].copy(name = "Renamed")))

        assertEquals(1, uiState().focusedIndex)
    }

    @Test
    fun `moved condition is reordered and stays focused`() = runTest {
        val conditions = listOf(colorCondition(id = 1), colorCondition(id = 2), colorCondition(id = 3))
        createViewModel(conditions)
        collectUiState()

        viewModel.moveCondition(from = 0, to = 2)

        verify { mockEditionRepository.updateConditionsOrder(listOf(conditions[1], conditions[2], conditions[0])) }
        assertEquals(2, uiState().focusedIndex)
    }

    @Test
    fun `move out of the conditions bounds is ignored`() = runTest {
        createViewModel(listOf(colorCondition(id = 1), colorCondition(id = 2)))
        collectUiState()

        viewModel.moveCondition(from = 1, to = 2)
        viewModel.moveCondition(from = -1, to = 0)

        verify(exactly = 0) { mockEditionRepository.updateConditionsOrder(any()) }
    }

    @Test
    fun `condition is found by its index`() = runTest {
        val conditions = listOf(colorCondition(id = 1), colorCondition(id = 2))
        createViewModel(conditions)

        assertSame(conditions[1], viewModel.getCondition(1))
        assertNull(viewModel.getCondition(2))
    }

    @Test
    fun `condition edition is started`() = runTest {
        val condition = imageCondition(detectionType = EXACT)
        createViewModel(listOf(condition))

        viewModel.startConditionEdition(condition)

        verify { mockEditionRepository.startConditionEdition(condition) }
    }

    @Test
    fun `new condition is inserted after the focused one`() = runTest {
        val conditions = listOf(colorCondition(id = 1), colorCondition(id = 2), colorCondition(id = 3))
        val newCondition = textCondition(id = 4)
        createViewModel(conditions, initialFocusedIndex = 1)

        viewModel.startConditionEdition(newCondition)

        verify { mockEditionRepository.startConditionEdition(newCondition, 2) }
        assertEquals(2, viewModel.getNewConditionInsertionIndex())
    }

    @Test
    fun `new condition is inserted first when there are no conditions`() = runTest {
        val newCondition = textCondition(id = 1)
        createViewModel(emptyList())

        viewModel.startConditionEdition(newCondition)

        verify { mockEditionRepository.startConditionEdition(newCondition, 0) }
    }

    @Test
    fun `condition without references is deleted`() = runTest {
        val conditions = listOf(colorCondition(id = 1), colorCondition(id = 2))
        createViewModel(conditions)
        every { mockEditionState.isEditedConditionReferencedByAction() } returns false

        assertTrue(viewModel.deleteCondition(1))

        verifyOrder {
            mockEditionRepository.startConditionEdition(conditions[1])
            mockEditionRepository.deleteEditedCondition()
        }
    }

    @Test
    fun `condition referenced by actions is not deleted`() = runTest {
        val conditions = listOf(colorCondition(id = 1))
        createViewModel(conditions)
        every { mockEditionState.isEditedConditionReferencedByAction() } returns true

        assertFalse(viewModel.deleteCondition(0))

        verify { mockEditionRepository.stopConditionEdition() }
        verify(exactly = 0) { mockEditionRepository.deleteEditedCondition() }
    }

    @Test
    fun `condition referenced by actions is deleted when forced`() = runTest {
        createViewModel(listOf(colorCondition(id = 1)))
        every { mockEditionState.isEditedConditionReferencedByAction() } returns true

        assertTrue(viewModel.deleteCondition(0, force = true))

        verify { mockEditionRepository.deleteEditedCondition() }
    }

    @Test
    fun `new threshold is saved in the condition`() = runTest {
        val condition = colorCondition(id = 1)
        createViewModel(listOf(condition))

        viewModel.updateConditionThreshold(0, threshold = 20)

        verifyOrder {
            mockEditionRepository.startConditionEdition(condition)
            mockEditionRepository.updateEditedCondition(condition.copy(threshold = 20))
            mockEditionRepository.upsertEditedCondition()
            mockEditionRepository.stopConditionEdition()
        }
    }

    @Test
    fun `same threshold is not saved`() = runTest {
        createViewModel(listOf(colorCondition(id = 1)))

        viewModel.updateConditionThreshold(0, threshold = THRESHOLD)

        verify(exactly = 0) { mockEditionRepository.startConditionEdition(any()) }
    }

    @Test
    fun `try info contains the scenario and the condition`() = runTest {
        val scenario = mockk<Scenario>()
        val condition = colorCondition(id = 1)
        every { mockEditionState.getScenario() } returns scenario
        createViewModel(listOf(condition))

        assertEquals(scenario to condition, viewModel.getTryInfo(0))
        assertNull(viewModel.getTryInfo(1))
    }

    @Test
    fun `condition bitmap is loaded by the use case`() = runTest {
        val bitmap = mockk<Bitmap>()
        val condition = imageCondition(detectionType = EXACT)
        coEvery { mockGetImageConditionBitmap(condition) } returns bitmap
        createViewModel(listOf(condition))

        assertSame(bitmap, viewModel.getConditionBitmap(condition))
    }

    @Test
    fun `color condition is created on the selected pixel`() = runTest {
        val condition = colorCondition(id = 3)
        every {
            mockEditionRepository.editedItemsBuilder.createNewColorCondition(context, 0xFF00FF00.toInt(), Rect(5, 8, 6, 9))
        } returns condition
        createViewModel(emptyList())

        assertSame(condition, viewModel.createColorCondition(context, Point(5, 8), 0xFF00FF00.toInt()))
    }

    @Test
    fun `number condition is created with the default values`() = runTest {
        val condition = numberCondition(id = 3)
        every { mockEditionRepository.editedItemsBuilder.createNewNumberCondition(context) } returns condition
        createViewModel(emptyList())

        assertSame(condition, viewModel.createNumberCondition(context))
    }

    @Test
    fun `text condition is created with the default values`() = runTest {
        val condition = textCondition(id = 3)
        every { mockEditionRepository.editedItemsBuilder.createNewTextCondition(context) } returns condition
        createViewModel(emptyList())

        assertSame(condition, viewModel.createTextCondition(context))
    }

    @Test
    fun `expression of the conditions is displayed`() = runTest {
        createViewModel(listOf(testLinkedCondition(1L), testLinkedCondition(2L, operator = OR)))
        collectUiState()

        val expression = uiState().expression!!
        assertTrue(expression.isValid)
        assertEquals(3, expression.connectors.size)
        assertEquals(
            ConditionConnectorUiState.Between(0, closingParentheses = 0, operator = OR, openingParentheses = 0, isInError = false),
            expression.connectors[1],
        )
    }

    @Test
    fun `expression is invalid with an unclosed parenthesis`() = runTest {
        createViewModel(listOf(testLinkedCondition(1L, opening = 1), testLinkedCondition(2L)))
        collectUiState()

        assertFalse(viewModel.isExpressionValid())
        assertFalse(uiState().expression!!.isValid)
        assertTrue(uiState().expression!!.connectors.first().isInError)
    }

    @Test
    fun `connector is set on the conditions around it`() = runTest {
        createViewModel(listOf(testLinkedCondition(1L, opening = 1), testLinkedCondition(2L), testLinkedCondition(3L)))

        viewModel.setConnector(index = 0, closing = 0, operator = OR, opening = 0)
        viewModel.setConnector(index = 1, closing = 1, operator = AND, opening = 0)

        val links = conditionsStateFlow.value.value!!.map { it.link }
        assertEquals(ConditionLink(AND, openingParentheses = 1, closingParentheses = 0), links[0])
        assertEquals(ConditionLink(OR, openingParentheses = 0, closingParentheses = 1), links[1])
        assertEquals(ConditionLink(AND, openingParentheses = 0, closingParentheses = 0), links[2])
        assertTrue(viewModel.isExpressionValid())
    }

    @Test
    fun `start and end parentheses are set on the first and last conditions`() = runTest {
        createViewModel(listOf(testLinkedCondition(1L), testLinkedCondition(2L)))

        viewModel.setStartParentheses(2)
        viewModel.setEndParentheses(2)

        val links = conditionsStateFlow.value.value!!.map { it.link }
        assertEquals(2, links.first().openingParentheses)
        assertEquals(2, links.last().closingParentheses)
    }

    @Test
    fun `discarding the changes restores the conditions and actions of the brief opening`() = runTest {
        val initialConditions = listOf(testLinkedCondition(1L, opening = 1, closing = 1))
        val initialActions = emptyList<Action>()
        every { mockEditionState.getEditedEventActions<Action>() } returns initialActions
        createViewModel(initialConditions)

        viewModel.setStartParentheses(3)
        viewModel.discardChanges()

        verify { mockEditionRepository.restoreEditedEventChildren(initialConditions, initialActions) }
    }

    private fun createViewModel(conditions: List<Condition>, initialFocusedIndex: Int = 0) {
        conditionsStateFlow.value = conditionsState(conditions)
        viewModel = ScreenConditionsBriefViewModel(
            destination = ScreenConditionsBriefDestination(initialFocusedIndex),
            editionRepository = mockEditionRepository,
            displayConfigManager = mockDisplayConfigManager,
            getImageConditionBitmap = mockGetImageConditionBitmap,
            getScreenConditionUiItem = GetScreenConditionUiItemUseCase(context),
            getTriggerConditionUiItem = GetTriggerConditionUiItemUseCase(context),
            getConditionExpression = GetConditionExpressionUseCase(),
            editConditionExpression = EditConditionExpressionUseCase(mockEditionRepository),
            tutorialRepository = mockTutorialRepository,
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): ScreenConditionsBriefUiState =
        checkNotNull(viewModel.uiState.value)

    private fun conditionsState(
        conditions: List<Condition>,
        itemValidity: List<Boolean> = conditions.map { true },
    ) = EditedListState(value = conditions, itemValidity = itemValidity, hasChanged = false, canBeSaved = true)

    private fun colorCondition(id: Long) = ScreenCondition.Color(
        id = Identifier(id = id),
        eventId = EVENT_ID,
        name = "Color $id",
        threshold = THRESHOLD,
        shouldBeDetected = true,
        priority = 0,
        color = 0xFFFF0000.toInt(),
        detectionArea = COLOR_AREA,
    )

    private fun imageCondition(detectionType: Int, detectionArea: Rect? = null) = ScreenCondition.Image(
        id = Identifier(id = 10L),
        eventId = EVENT_ID,
        name = "Image",
        threshold = THRESHOLD,
        shouldBeDetected = true,
        priority = 0,
        path = "/path/condition.png",
        area = IMAGE_AREA,
        detectionType = detectionType,
        detectionArea = detectionArea,
    )

    private fun textCondition(id: Long) = ScreenCondition.Text(
        id = Identifier(id = id),
        eventId = EVENT_ID,
        name = "Text $id",
        threshold = THRESHOLD,
        shouldBeDetected = true,
        priority = 0,
        text = TEXT,
        detectionArea = TEXT_AREA,
        alphabet = OCRAlphabet.LATIN,
    )

    private fun timerCondition(id: Long) = TriggerCondition.OnTimerReached(
        id = Identifier(id = id),
        eventId = EVENT_ID,
        name = "Timer $id",
        priority = 0,
        durationMs = 10_000L,
        restartWhenReached = false,
    )

    private fun numberCondition(id: Long) = ScreenCondition.Number(
        id = Identifier(id = id),
        eventId = EVENT_ID,
        name = "Number $id",
        threshold = THRESHOLD,
        shouldBeDetected = true,
        priority = 0,
        detectionArea = TEXT_AREA,
        comparisonOperation = ComparisonOperation.EQUALS,
        counterValue = CounterOperationValue.Number(42.0),
    )
}

private val EVENT_ID = Identifier(id = 1L)
private val SCREEN_SIZE = Point(1080, 1920)
private val COLOR_AREA = Rect(50, 60, 51, 61)
private val IMAGE_AREA = Rect(10, 20, 50, 40)
private val TEXT_AREA = Rect(0, 100, 400, 200)
private const val THRESHOLD = 4
private const val TEXT = "Victory"
