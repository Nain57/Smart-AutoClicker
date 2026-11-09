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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.extras

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentExtra
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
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
class ExtraConfigViewModelTest {

    private val editedExtraStateFlow =
        MutableStateFlow(EditedElementState<IntentExtra<out Any>>(null, hasChanged = false, canBeSaved = false))
    private val isEditingExtraFlow = MutableStateFlow(true)

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)

    private lateinit var viewModel: ExtraConfigViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionRepository.isEditingIntentExtra } returns isEditingExtraFlow
        every { mockEditionState.editedIntentExtraState } returns editedExtraStateFlow
        every { mockEditionState.getEditedIntentExtra() } answers { editedExtraStateFlow.value.value }
        every { mockEditionRepository.updateEditedIntentExtra(any()) } answers {
            val extra: IntentExtra<out Any> = firstArg()
            editedExtraStateFlow.value = EditedElementState(extra, hasChanged = true, canBeSaved = extra.isComplete())
        }

        viewModel = ExtraConfigViewModel(mockEditionRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ui state is null while no extra is edited`() = runTest {
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `text extra is displayed`() = runTest {
        editExtra(intentExtra(key = "EXTRA_TEXT", value = "Hello"), canBeSaved = true)
        collectUiState()

        assertEquals(
            ExtraConfigUiState(
                canBeSaved = true,
                key = "EXTRA_TEXT",
                keyError = false,
                type = ExtraTypeDropdownItem(ExtraValueType.STRING),
                value = ExtraValueUiState.TextInput(type = ExtraValueType.STRING, value = "Hello"),
                valueError = false,
            ),
            uiState(),
        )
    }

    @Test
    fun `boolean extra is displayed`() = runTest {
        editExtra(intentExtra(value = true))
        collectUiState()

        assertEquals(ExtraTypeDropdownItem(ExtraValueType.BOOLEAN), uiState().type)
        assertEquals(ExtraValueUiState.BooleanSelection(ExtraBooleanDropdownItem(true)), uiState().value)
    }

    @Test
    fun `new extra is a boolean without value, in error`() = runTest {
        editExtra(intentExtra(key = null, value = null))
        collectUiState()

        assertEquals("", uiState().key)
        assertTrue(uiState().keyError)
        assertEquals(ExtraTypeDropdownItem(ExtraValueType.BOOLEAN), uiState().type)
        assertEquals(ExtraValueUiState.BooleanSelection(selected = null), uiState().value)
        assertTrue(uiState().valueError)
    }

    @Test
    fun `numeric extra types are displayed`() = runTest {
        val values = mapOf<Any, ExtraValueType>(
            12.toByte() to ExtraValueType.BYTE,
            'c' to ExtraValueType.CHAR,
            1.5 to ExtraValueType.DOUBLE,
            2.5f to ExtraValueType.FLOAT,
            42 to ExtraValueType.INT,
            7.toShort() to ExtraValueType.SHORT,
        )
        collectUiState()

        values.forEach { (value, type) ->
            editExtra(intentExtra(value = value))

            assertEquals(ExtraTypeDropdownItem(type), uiState().type)
            assertEquals(ExtraValueUiState.TextInput(type = type, value = value.toString()), uiState().value)
        }
    }

    @Test
    fun `empty key is in error`() = runTest {
        editExtra(intentExtra(key = "EXTRA_TEXT"))
        collectUiState()

        viewModel.setKey("")

        assertTrue(uiState().keyError)
        assertEquals("", editedExtra().key)
    }

    @Test
    fun `key is set`() = runTest {
        editExtra(intentExtra(key = null))
        collectUiState()

        viewModel.setKey("EXTRA_TEXT")

        assertEquals("EXTRA_TEXT", uiState().key)
        assertFalse(uiState().keyError)
    }

    @Test
    fun `value is parsed with the extra type`() {
        val inputs = listOf<Pair<Any, Pair<String, Any>>>(
            0.toByte() to ("-12" to (-12).toByte()),
            0.toShort() to ("300" to 300.toShort()),
            0 to ("123456" to 123456),
            0.0 to ("-1.25" to -1.25),
            0f to ("3.5" to 3.5f),
            'a' to ("z" to 'z'),
            "" to ("Hello" to "Hello"),
        )

        inputs.forEach { (initialValue, input) ->
            editExtra(intentExtra(value = initialValue))

            viewModel.setValue(input.first)

            assertEquals(input.second, editedExtra().value)
        }
    }

    @Test
    fun `incomplete numbers are set to 0`() {
        val inputs = listOf<Pair<Any, Any>>(
            1.toByte() to 0.toByte(),
            1.toShort() to 0.toShort(),
            1 to 0,
            1.0 to 0.0,
            1f to 0f,
        )

        inputs.forEach { (initialValue, expected) ->
            listOf("", "-").forEach { input ->
                editExtra(intentExtra(value = initialValue))

                viewModel.setValue(input)

                assertEquals(expected, editedExtra().value)
            }
        }
    }

    @Test
    fun `empty char is set to space`() {
        editExtra(intentExtra(value = 'a'))

        viewModel.setValue("")

        assertEquals(' ', editedExtra().value)
    }

    @Test
    fun `boolean value is set`() = runTest {
        editExtra(intentExtra(value = null))
        collectUiState()

        viewModel.setBooleanValue(ExtraBooleanDropdownItem(false))

        assertEquals(false, editedExtra().value)
        assertEquals(ExtraValueUiState.BooleanSelection(ExtraBooleanDropdownItem(false)), uiState().value)
        assertFalse(uiState().valueError)
        assertTrue(uiState().canBeSaved)
    }

    @Test
    fun `type change sets the default value of the type`() {
        ExtraValueType.entries.forEach { type ->
            editExtra(intentExtra(key = "EXTRA", value = if (type == ExtraValueType.STRING) 1 else "Hello"))

            viewModel.setType(ExtraTypeDropdownItem(type))

            assertEquals(type.defaultValue, editedExtra().value)
            assertEquals("EXTRA", editedExtra().key)
        }
    }

    @Test
    fun `selecting the current type keeps the value`() {
        editExtra(intentExtra(value = 42))

        viewModel.setType(ExtraTypeDropdownItem(ExtraValueType.INT))

        assertEquals(42, editedExtra().value)
    }

    @Test
    fun `selecting boolean type for a new extra sets false`() {
        editExtra(intentExtra(value = null))

        viewModel.setType(ExtraTypeDropdownItem(ExtraValueType.BOOLEAN))

        assertEquals(false, editedExtra().value)
    }

    @Test
    fun `nothing is updated while no extra is edited`() {
        viewModel.setKey("EXTRA")
        viewModel.setValue("1")
        viewModel.setBooleanValue(ExtraBooleanDropdownItem(true))
        viewModel.setType(ExtraTypeDropdownItem(ExtraValueType.INT))

        verify(exactly = 0) { mockEditionRepository.updateEditedIntentExtra(any()) }
    }

    @Test
    fun `save upserts the extra`() {
        viewModel.saveExtra()

        verify { mockEditionRepository.upsertEditedIntentExtra() }
    }

    @Test
    fun `delete deletes the extra`() {
        viewModel.deleteExtra()

        verify { mockEditionRepository.deleteEditedIntentExtra() }
    }

    @Test
    fun `discard stops the extra edition`() {
        viewModel.discardExtra()

        verify { mockEditionRepository.stopIntentExtraEdition() }
    }

    @Test
    fun `end of the extra edition is notified after a delay`() = runTest {
        val values = mutableListOf<Boolean>()
        backgroundScope.launch { viewModel.isEditingExtra.collect(values::add) }

        advanceTimeBy(1_001)
        isEditingExtraFlow.value = false
        advanceTimeBy(500)
        assertEquals(listOf(true), values)

        advanceTimeBy(501)
        assertEquals(listOf(true, false), values)
    }

    private fun editExtra(extra: IntentExtra<out Any>, canBeSaved: Boolean = extra.isComplete()) {
        editedExtraStateFlow.value = EditedElementState(extra, hasChanged = false, canBeSaved = canBeSaved)
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): ExtraConfigUiState =
        checkNotNull(viewModel.uiState.value)

    private fun editedExtra(): IntentExtra<out Any> =
        checkNotNull(editedExtraStateFlow.value.value)

    private fun intentExtra(key: String? = "EXTRA_KEY", value: Any? = "value"): IntentExtra<out Any> =
        IntentExtra(id = Identifier(id = 1L), actionId = Identifier(id = 2L), key = key, value = value)
}
