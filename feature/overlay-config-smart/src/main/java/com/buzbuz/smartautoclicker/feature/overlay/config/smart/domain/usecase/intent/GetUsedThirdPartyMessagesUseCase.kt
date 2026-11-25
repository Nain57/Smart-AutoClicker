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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.intent

import com.buzbuz.smartautoclicker.core.base.di.Dispatcher
import com.buzbuz.smartautoclicker.core.base.di.HiltCoroutineDispatchers.IO
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyApp
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.domain.model.action.Intent
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn

import javax.inject.Inject

/**
 * Provides the messages already exchanged with the third party apps, in all scenarios.
 * The edited scenario is taken with its unsaved changes.
 */
class GetUsedThirdPartyMessagesUseCase @Inject constructor(
    @param:Dispatcher(IO) private val ioDispatcher: CoroutineDispatcher,
    private val editionRepository: EditionRepository,
    private val smartRepository: SmartRepository,
) {

    /** Get the messages sent by the actions, by app. */
    fun getSentMessages(): Flow<Map<ThirdPartyApp, List<String>>> =
        getMessages(
            savedItems = smartRepository.allActions,
            getEventId = { action -> action.eventId },
            getEventItems = { event -> event.actions },
            getMessage = { action -> (action as? Intent)?.let { it.target.app to it.appMessage } },
        )

    /** Get the messages received by the conditions, by app. */
    fun getReceivedMessages(): Flow<Map<ThirdPartyApp, List<String>>> =
        getMessages(
            savedItems = smartRepository.allConditions,
            getEventId = { condition -> condition.eventId },
            getEventItems = { event -> event.conditions },
            getMessage = { condition ->
                (condition as? TriggerCondition.OnBroadcastReceived)?.let { it.source.app to it.appMessage }
            },
        )

    private fun <T> getMessages(
        savedItems: Flow<List<T>>,
        getEventId: (T) -> Identifier,
        getEventItems: (Event) -> List<T>,
        getMessage: (T) -> Pair<ThirdPartyApp?, String?>?,
    ): Flow<Map<ThirdPartyApp, List<String>>> =
        combine(
            savedItems,
            editionRepository.editionState.allEditedEventsFlow,
            editionRepository.editionState.editedEventState,
        ) { items, scenarioEvents, editedEventState ->
            // The changes of the event being edited are not in the scenario yet
            val editedEvent = editedEventState.value
            val events = scenarioEvents.filter { it.id != editedEvent?.id } + listOfNotNull(editedEvent)
            val eventIds = events.map { it.id }.toSet()

            (items.filter { getEventId(it) !in eventIds } + events.flatMap(getEventItems))
                .mapNotNull(getMessage)
                .toSortedMessages()
        }.distinctUntilChanged().flowOn(ioDispatcher)

    private fun List<Pair<ThirdPartyApp?, String?>>.toSortedMessages(): Map<ThirdPartyApp, List<String>> =
        mapNotNull { (app, message) -> if (app != null && message != null) app to message else null }
            .distinct()
            .groupBy(keySelector = { (app, _) -> app }, valueTransform = { (_, message) -> message })
            .mapValues { (_, messages) -> messages.sorted() }
}
