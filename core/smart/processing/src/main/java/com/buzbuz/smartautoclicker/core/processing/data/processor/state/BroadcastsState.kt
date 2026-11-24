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
package com.buzbuz.smartautoclicker.core.processing.data.processor.state

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.util.Log

import com.buzbuz.smartautoclicker.core.base.SafeBroadcastReceiver
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationRepository
import com.buzbuz.smartautoclicker.core.common.intents.broadcasts.SystemBroadcast
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup

import java.util.concurrent.ConcurrentHashMap

interface IBroadcastsState {

    /** @return true if the condition has a pending reception. The reception stays pending. */
    fun isBroadcastReceived(conditionId: Identifier): Boolean

    /** @return true if the condition had a pending reception. The reception is cleared by this call. */
    fun consumeReceivedBroadcast(conditionId: Identifier): Boolean

    fun clearReceivedBroadcast(conditionId: Identifier)
}

/**
 * Handle the receptions of the broadcasts conditions.
 *
 * A reception stays pending for its condition until it is consumed or cleared. The receptions are per condition, so the
 * conditions listening to the same broadcast never consume each other's reception.
 *
 * The broadcasts are received on the main thread, and consumed on the processing one.
 */
internal class BroadcastsState(
    eventGroups: List<EventGroup>,
    private val automationRepository: AutomationRepository,
) : IBroadcastsState {

    /** Map of the listened actions to the ids of the conditions listening to them. */
    private val actionToConditionIds: Map<String, List<Identifier>> = eventGroups
        .flatMap { group -> group.events }
        .flatMap { event -> event.conditions }
        .filterIsInstance<TriggerCondition.OnBroadcastReceived>()
        .mapNotNull { condition -> condition.getReceptionAction()?.let { action -> action to condition.id } }
        .groupBy(keySelector = { (action, _) -> action }, valueTransform = { (_, conditionId) -> conditionId })

    /** Ids of the conditions with a pending reception. */
    private val receivedConditionIds: MutableSet<Identifier> = ConcurrentHashMap.newKeySet()

    private val broadcastReceiver = object : SafeBroadcastReceiver(createFilters()) {
        override fun onReceive(context: Context?, intent: Intent?) {
            // It only tells the current state on registration, nothing has been sent since the detection start
            if (isInitialStickyBroadcast) return

            val conditionIds = actionToConditionIds[intent?.action] ?: return
            receivedConditionIds.addAll(conditionIds)
        }
    }

    fun onProcessingStarted(context: Context) {
        receivedConditionIds.clear()
        if (actionToConditionIds.isEmpty()) return
        broadcastReceiver.register(context)
    }

    fun onProcessingStopped() {
        if (actionToConditionIds.isNotEmpty()) broadcastReceiver.unregister()
        receivedConditionIds.clear()
    }

    override fun isBroadcastReceived(conditionId: Identifier): Boolean =
        receivedConditionIds.contains(conditionId)

    override fun consumeReceivedBroadcast(conditionId: Identifier): Boolean =
        receivedConditionIds.remove(conditionId)

    override fun clearReceivedBroadcast(conditionId: Identifier) {
        receivedConditionIds.remove(conditionId)
    }

    /**
     * One filter per data scheme: a filter with a scheme only matches the broadcasts with a data URI of this scheme, and
     * a filter without scheme only matches the broadcasts without data.
     */
    private fun createFilters(): List<IntentFilter> =
        actionToConditionIds.keys
            .groupBy { action -> SystemBroadcast.fromAction(action)?.dataScheme }
            .map { (dataScheme, actions) ->
                IntentFilter().apply {
                    actions.forEach(::addAction)
                    dataScheme?.let(::addDataScheme)
                }
            }

    /** @return the broadcast action fulfilling the condition, null if it is never received. */
    private fun TriggerCondition.OnBroadcastReceived.getReceptionAction(): String? {
        val app = source.app ?: return intentAction
        val connector = automationRepository.getConnector(app)

        val message = appMessage?.takeIf(connector::isValidForReception)
        if (message == null) {
            Log.w(TAG, "Invalid message, condition $id is never received")
            return null
        }

        return connector.getReceptionAction(message)
    }
}

/** Tag for logs. */
private const val TAG = "BroadcastsState"
