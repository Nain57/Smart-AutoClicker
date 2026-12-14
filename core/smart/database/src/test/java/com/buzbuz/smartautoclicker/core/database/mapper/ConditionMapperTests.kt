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
package com.buzbuz.smartautoclicker.core.database.mapper

import android.os.Build

import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.database.entity.BroadcastSourceType
import com.buzbuz.smartautoclicker.core.database.entity.NumberFormatType as DbNumberFormatType

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

import org.robolectric.annotation.Config
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.condition.BroadcastSource
import com.buzbuz.smartautoclicker.core.domain.model.OR
import com.buzbuz.smartautoclicker.core.domain.model.condition.ConditionLink
import com.buzbuz.smartautoclicker.core.domain.model.condition.NumberFormatType

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class ConditionMapperTests {

    @Test
    fun conditionLink_toEntity() {
        val condition = ConditionTestsData.getNewImageCondition(eventId = ConditionTestsData.CONDITION_EVENT_ID)
            .copyWithLink(ConditionLink(operator = OR, openingParentheses = 2, closingParentheses = 1))

        val entity = condition.toEntity()

        assertEquals(OR, entity.operator)
        assertEquals(2, entity.openingParentheses)
        assertEquals(1, entity.closingParentheses)
    }

    @Test
    fun conditionLink_toDomain() {
        val entity = ConditionTestsData.getNewBroadcastReceivedConditionEntity(eventId = ConditionTestsData.CONDITION_EVENT_ID)
            .copy(operator = OR, openingParentheses = 3, closingParentheses = 2)

        assertEquals(
            ConditionLink(operator = OR, openingParentheses = 3, closingParentheses = 2),
            entity.toDomain().link,
        )
    }

    @Test
    fun conditionLink_overThreeParentheses_keptBothWays() {
        val link = ConditionLink(operator = AND, openingParentheses = 5, closingParentheses = 4)
        val condition = ConditionTestsData.getNewTimerReachedCondition(eventId = ConditionTestsData.CONDITION_EVENT_ID)
            .copyWithLink(link)

        assertEquals(condition, condition.toEntity().toDomain())
    }

    @Test
    fun imageCondition_toEntity() {
        assertEquals(
            ConditionTestsData.getNewImageConditionEntity(eventId = ConditionTestsData.CONDITION_EVENT_ID),
            ConditionTestsData.getNewImageCondition(eventId = ConditionTestsData.CONDITION_EVENT_ID).toEntity()
        )
    }

    @Test
    fun imageCondition_toDomain() {
        assertEquals(
            ConditionTestsData.getNewImageCondition(eventId = ConditionTestsData.CONDITION_EVENT_ID),
            ConditionTestsData.getNewImageConditionEntity(eventId = ConditionTestsData.CONDITION_EVENT_ID).toDomain()
        )
    }

    @Test
    fun triggerCondition_onBroadcastReceived_toEntity() {
        assertEquals(
            ConditionTestsData.getNewBroadcastReceivedConditionEntity(eventId = ConditionTestsData.CONDITION_EVENT_ID),
            ConditionTestsData.getNewBroadcastReceivedCondition(eventId = ConditionTestsData.CONDITION_EVENT_ID).toEntity()
        )
    }

    @Test
    fun triggerCondition_onBroadcastReceived_toDomain() {
        assertEquals(
            ConditionTestsData.getNewBroadcastReceivedCondition(eventId = ConditionTestsData.CONDITION_EVENT_ID),
            ConditionTestsData.getNewBroadcastReceivedConditionEntity(eventId = ConditionTestsData.CONDITION_EVENT_ID).toDomain()
        )
    }

    @Test
    fun triggerCondition_onBroadcastReceived_toEntity_sources() = BroadcastSource.entries.forEach { source ->
        assertEquals(
            ConditionTestsData.getNewBroadcastReceivedConditionEntity(
                eventId = ConditionTestsData.CONDITION_EVENT_ID,
                source = BroadcastSourceType.valueOf(source.name),
                appMessage = "message",
                clearWhenVerified = false,
            ),
            ConditionTestsData.getNewBroadcastReceivedCondition(
                eventId = ConditionTestsData.CONDITION_EVENT_ID,
                source = source,
                appMessage = "message",
                clearWhenVerified = false,
            ).toEntity()
        )
    }

    @Test
    fun triggerCondition_onBroadcastReceived_toDomain_sources() = BroadcastSourceType.entries.forEach { source ->
        assertEquals(
            ConditionTestsData.getNewBroadcastReceivedCondition(
                eventId = ConditionTestsData.CONDITION_EVENT_ID,
                source = BroadcastSource.valueOf(source.name),
                appMessage = "message",
                clearWhenVerified = false,
            ),
            ConditionTestsData.getNewBroadcastReceivedConditionEntity(
                eventId = ConditionTestsData.CONDITION_EVENT_ID,
                source = source,
                appMessage = "message",
                clearWhenVerified = false,
            ).toDomain()
        )
    }

    @Test
    fun triggerCondition_onBroadcastReceived_toDomain_nullSource_raw() {
        assertEquals(
            ConditionTestsData.getNewBroadcastReceivedCondition(
                eventId = ConditionTestsData.CONDITION_EVENT_ID,
                source = BroadcastSource.RAW,
            ),
            ConditionTestsData.getNewBroadcastReceivedConditionEntity(
                eventId = ConditionTestsData.CONDITION_EVENT_ID,
                source = null,
            ).toDomain()
        )
    }

    @Test
    fun triggerCondition_onBroadcastReceived_toDomain_thirdPartyAppWithoutAction() {
        assertEquals(
            ConditionTestsData.getNewBroadcastReceivedCondition(
                eventId = ConditionTestsData.CONDITION_EVENT_ID,
                source = BroadcastSource.TASKER,
                broadcastAction = "",
                appMessage = "message",
            ),
            ConditionTestsData.getNewBroadcastReceivedConditionEntity(
                eventId = ConditionTestsData.CONDITION_EVENT_ID,
                source = BroadcastSourceType.TASKER,
                broadcastAction = null,
                appMessage = "message",
            ).toDomain()
        )
    }

    @Test
    fun triggerCondition_onCounterReached_toEntity() {
        assertEquals(
            ConditionTestsData.getNewCounterReachedConditionEntity(eventId = ConditionTestsData.CONDITION_EVENT_ID),
            ConditionTestsData.getNewCounterReachedCondition(eventId = ConditionTestsData.CONDITION_EVENT_ID).toEntity()
        )
    }

    @Test
    fun triggerCondition_onCounterReached_toDomain() {
        assertEquals(
            ConditionTestsData.getNewCounterReachedCondition(eventId = ConditionTestsData.CONDITION_EVENT_ID),
            ConditionTestsData.getNewCounterReachedConditionEntity(eventId = ConditionTestsData.CONDITION_EVENT_ID).toDomain()
        )
    }

    @Test
    fun triggerCondition_onTimerReached_toEntity() {
        assertEquals(
            ConditionTestsData.getNewTimerReachedConditionEntity(eventId = ConditionTestsData.CONDITION_EVENT_ID),
            ConditionTestsData.getNewTimerReachedCondition(eventId = ConditionTestsData.CONDITION_EVENT_ID).toEntity()
        )
    }

    @Test
    fun triggerCondition_onTimerReached_toDomain() {
        assertEquals(
            ConditionTestsData.getNewTimerReachedCondition(eventId = ConditionTestsData.CONDITION_EVENT_ID),
            ConditionTestsData.getNewTimerReachedConditionEntity(eventId = ConditionTestsData.CONDITION_EVENT_ID).toDomain()
        )
    }

    @Test
    fun numberCondition_toEntity_formatAuto() {
        assertEquals(
            ConditionTestsData.getNewNumberConditionEntity(
                eventId = ConditionTestsData.CONDITION_EVENT_ID,
                numberFormatType = DbNumberFormatType.AUTO,
            ),
            ConditionTestsData.getNewNumberCondition(
                eventId = ConditionTestsData.CONDITION_EVENT_ID,
                numberFormatType = NumberFormatType.AUTO,
            ).toEntity()
        )
    }

    @Test
    fun numberCondition_toEntity_formatDotDecimal() {
        assertEquals(
            ConditionTestsData.getNewNumberConditionEntity(
                eventId = ConditionTestsData.CONDITION_EVENT_ID,
                numberFormatType = DbNumberFormatType.DOT_DECIMAL,
            ),
            ConditionTestsData.getNewNumberCondition(
                eventId = ConditionTestsData.CONDITION_EVENT_ID,
                numberFormatType = NumberFormatType.DOT_DECIMAL,
            ).toEntity()
        )
    }

    @Test
    fun numberCondition_toEntity_formatCommaDecimal() {
        assertEquals(
            ConditionTestsData.getNewNumberConditionEntity(
                eventId = ConditionTestsData.CONDITION_EVENT_ID,
                numberFormatType = DbNumberFormatType.COMMA_DECIMAL,
            ),
            ConditionTestsData.getNewNumberCondition(
                eventId = ConditionTestsData.CONDITION_EVENT_ID,
                numberFormatType = NumberFormatType.COMMA_DECIMAL,
            ).toEntity()
        )
    }

    @Test
    fun numberCondition_toDomain_formatAuto() {
        assertEquals(
            ConditionTestsData.getNewNumberCondition(
                eventId = ConditionTestsData.CONDITION_EVENT_ID,
                numberFormatType = NumberFormatType.AUTO,
            ),
            ConditionTestsData.getNewNumberConditionEntity(
                eventId = ConditionTestsData.CONDITION_EVENT_ID,
                numberFormatType = DbNumberFormatType.AUTO,
            ).toDomain()
        )
    }

    @Test
    fun numberCondition_toDomain_formatNullFallsBackToAuto() {
        assertEquals(
            ConditionTestsData.getNewNumberCondition(
                eventId = ConditionTestsData.CONDITION_EVENT_ID,
                numberFormatType = NumberFormatType.AUTO,
            ),
            ConditionTestsData.getNewNumberConditionEntity(
                eventId = ConditionTestsData.CONDITION_EVENT_ID,
                numberFormatType = null,
            ).toDomain()
        )
    }

    @Test
    fun numberCondition_toDomain_formatDotDecimal() {
        assertEquals(
            ConditionTestsData.getNewNumberCondition(
                eventId = ConditionTestsData.CONDITION_EVENT_ID,
                numberFormatType = NumberFormatType.DOT_DECIMAL,
            ),
            ConditionTestsData.getNewNumberConditionEntity(
                eventId = ConditionTestsData.CONDITION_EVENT_ID,
                numberFormatType = DbNumberFormatType.DOT_DECIMAL,
            ).toDomain()
        )
    }

    @Test
    fun numberCondition_toDomain_formatCommaDecimal() {
        assertEquals(
            ConditionTestsData.getNewNumberCondition(
                eventId = ConditionTestsData.CONDITION_EVENT_ID,
                numberFormatType = NumberFormatType.COMMA_DECIMAL,
            ),
            ConditionTestsData.getNewNumberConditionEntity(
                eventId = ConditionTestsData.CONDITION_EVENT_ID,
                numberFormatType = DbNumberFormatType.COMMA_DECIMAL,
            ).toDomain()
        )
    }

    @Test
    fun numberCondition_toEntity_shouldNotBeDetected() {
        assertEquals(
            ConditionTestsData.getNewNumberConditionEntity(
                eventId = ConditionTestsData.CONDITION_EVENT_ID,
                numberFormatType = DbNumberFormatType.AUTO,
                shouldBeDetected = false,
            ),
            ConditionTestsData.getNewNumberCondition(
                eventId = ConditionTestsData.CONDITION_EVENT_ID,
                shouldBeDetected = false,
            ).toEntity()
        )
    }

    @Test
    fun numberCondition_toDomain_shouldNotBeDetected() {
        assertEquals(
            ConditionTestsData.getNewNumberCondition(
                eventId = ConditionTestsData.CONDITION_EVENT_ID,
                shouldBeDetected = false,
            ),
            ConditionTestsData.getNewNumberConditionEntity(
                eventId = ConditionTestsData.CONDITION_EVENT_ID,
                shouldBeDetected = false,
            ).toDomain()
        )
    }
}