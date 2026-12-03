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
package com.buzbuz.smartautoclicker.core.common.backup.utils

import android.graphics.Rect

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartBackupScenario
import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartScenarioBackup
import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartScenarioBackupDecodeResult
import com.buzbuz.smartautoclicker.core.domain.SmartScenarioBackupCodec
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventExecutionFlow
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.domain.model.scenario.ScenarioContent
import com.buzbuz.smartautoclicker.core.dumb.data.database.DumbActionEntity
import com.buzbuz.smartautoclicker.core.dumb.data.database.DumbActionType
import com.buzbuz.smartautoclicker.core.dumb.data.database.DumbActionWithFingers
import com.buzbuz.smartautoclicker.core.dumb.data.database.DumbScenarioEntity
import com.buzbuz.smartautoclicker.core.dumb.data.database.DumbScenarioWithActions

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream

/* ------- Dumb scenarios ------- */

internal fun dumbScenario(
    id: Long = 1L,
    actions: List<DumbActionWithFingers> = listOf(dumbClick(scenarioId = id)),
): DumbScenarioWithActions =
    DumbScenarioWithActions(
        scenario = DumbScenarioEntity(
            id = id,
            name = "Dumb scenario $id",
            repeatCount = 3,
            isRepeatInfinite = false,
            maxDurationMin = 10,
            isDurationInfinite = true,
            randomize = false,
        ),
        dumbActions = actions,
        stats = null,
    )

internal fun dumbClick(id: Long = 1L, scenarioId: Long = 1L): DumbActionWithFingers =
    DumbActionWithFingers(
        action = DumbActionEntity(
            id = id,
            dumbScenarioId = scenarioId,
            name = "Click $id",
            type = DumbActionType.CLICK,
            repeatCount = 1,
            isRepeatInfinite = false,
            repeatDelay = 0,
            pressDuration = 1,
            x = 10,
            y = 20,
        ),
        gestureFingers = emptyList(),
    )

/* ------- Smart scenarios ------- */

internal fun smartScenario(
    id: Long = 1L,
    events: List<Event> = listOf(event()),
): FakeSmartBackupScenario =
    FakeSmartBackupScenario(
        scenarioId = id,
        content = ScenarioContent(
            scenario = Scenario(id = Identifier(databaseId = id), name = "Smart scenario $id", detectionQuality = 600),
            eventGroups = listOf(eventGroup(scenarioId = id, events = events)),
            counters = emptyList(),
        ),
    )

internal fun eventGroup(
    id: Long = 1L,
    scenarioId: Long = 1L,
    events: List<Event> = listOf(event(groupId = id)),
): EventGroup =
    EventGroup(
        id = Identifier(databaseId = id),
        scenarioId = Identifier(databaseId = scenarioId),
        name = "Group $id",
        enabledOnStart = true,
        priority = 0,
        events = events,
    )

internal fun event(
    id: Long = 1L,
    groupId: Long = 1L,
    conditions: List<Condition> = listOf(imageCondition(eventId = id)),
    actions: List<Action> = listOf(pauseAction(eventId = id)),
): Event =
    Event(
        id = Identifier(databaseId = id),
        groupId = Identifier(databaseId = groupId),
        name = "Event $id",
        enabledOnStart = true,
        actions = actions,
        conditions = conditions,
        executionFlow = EventExecutionFlow.BREAK_FRAME,
        cooldownMs = 0L,
        priority = 0,
    )

internal fun imageCondition(id: Long = 1L, eventId: Long = 1L, path: String = conditionFileName(id)): ScreenCondition.Image =
    ScreenCondition.Image(
        id = Identifier(databaseId = id),
        eventId = Identifier(databaseId = eventId),
        name = "Image condition $id",
        threshold = 5,
        shouldBeDetected = true,
        priority = 0,
        path = path,
        area = Rect(1, 2, 3, 4),
        detectionType = 1,
    )

internal fun timerCondition(id: Long = 1L, eventId: Long = 1L): TriggerCondition.OnTimerReached =
    TriggerCondition.OnTimerReached(
        id = Identifier(databaseId = id),
        eventId = Identifier(databaseId = eventId),
        name = "Timer condition $id",
        priority = 0,
        durationMs = 1_000,
        restartWhenReached = false,
    )

internal fun pauseAction(id: Long = 1L, eventId: Long = 1L): Pause =
    Pause(
        id = Identifier(databaseId = id),
        eventId = Identifier(databaseId = eventId),
        name = "Pause $id",
        priority = 0,
        pauseDuration = 50,
    )

internal fun conditionFileName(conditionId: Long): String =
    "Condition_$conditionId.png"

/**
 * Smart scenario provided by the [FakeSmartScenarioBackupCodec].
 * As the real implementation, the image condition paths are the ones from the image conditions of the scenario.
 */
internal data class FakeSmartBackupScenario(
    override val scenarioId: Long,
    override val content: ScenarioContent,
) : SmartBackupScenario {

    override val imageConditionPaths: Set<String> =
        content.events.flatMap { it.conditions }.filterIsInstance<ScreenCondition.Image>().map { it.path }.toSet()
}

/**
 * Codec keeping the backups in memory.
 * The backup format is owned and tested by the database module; this fake only allows to test the backup files
 * handling by writing a reference to the backup in the files.
 */
internal class FakeSmartScenarioBackupCodec(
    private val scenarios: List<FakeSmartBackupScenario> = emptyList(),
) : SmartScenarioBackupCodec {

    private val encodedBackups = mutableListOf<SmartScenarioBackup>()

    override val version: Int = 42

    override suspend fun getBackupScenario(scenarioId: Long): SmartBackupScenario? =
        scenarios.find { it.scenarioId == scenarioId }

    override fun encode(backup: SmartScenarioBackup, outputStream: OutputStream) {
        encodedBackups.add(backup)
        outputStream.write("$ENCODED_PREFIX${encodedBackups.lastIndex}".toByteArray())
    }

    override fun decode(inputStream: InputStream): SmartScenarioBackupDecodeResult {
        val content = inputStream.readBytes().toString(Charsets.UTF_8)
        if (content.startsWith(NEWER_PREFIX)) {
            return SmartScenarioBackupDecodeResult.NewerVersion(version + 1, content.removePrefix(NEWER_PREFIX))
        }

        val backup = content.takeIf { it.startsWith(ENCODED_PREFIX) }
            ?.removePrefix(ENCODED_PREFIX)
            ?.toIntOrNull()
            ?.let(encodedBackups::getOrNull)
            ?: return SmartScenarioBackupDecodeResult.Unreadable(scenarioName = null)

        return SmartScenarioBackupDecodeResult.Decoded(backup)
    }

    /** @return the encoded content of the provided backup, as written in a backup file. */
    fun encodeToBytes(backup: SmartScenarioBackup): ByteArray =
        ByteArrayOutputStream().use { outputStream ->
            encode(backup, outputStream)
            outputStream.toByteArray()
        }

    /** @return the content of a backup made by a newer version of the application. */
    fun newerVersionBytes(scenarioName: String): ByteArray =
        "$NEWER_PREFIX$scenarioName".toByteArray()

    private companion object {
        const val ENCODED_PREFIX = "fake-smart-backup:"
        const val NEWER_PREFIX = "fake-newer-smart-backup:"
    }
}
