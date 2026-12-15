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
package com.buzbuz.smartautoclicker.core.common.tutorial.ui

import android.graphics.Rect

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.relocation.bringIntoView

import com.buzbuz.smartautoclicker.core.common.tutorial.domain.MonitoredViewsManager
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType

import kotlinx.coroutines.launch

import kotlin.math.roundToInt

/** The manager the [tutorialMonitored] elements report to. Without it, they are not monitored. */
val LocalMonitoredViewsManager = staticCompositionLocalOf<MonitoredViewsManager?> { null }

/**
 * Reports the screen position of this element to the tutorials, so the tutorial overlay can show it, and forward the
 * touches to it.
 *
 * While a tutorial is running, the element is brought into view once attached, if a scrolling parent hides it.
 *
 * @param text the current value of this element, if it is a text field: tutorial steps can wait for a specific input.
 */
fun Modifier.tutorialMonitored(type: MonitoredViewType, text: String? = null): Modifier =
    this then TutorialMonitoredElement(type, text)

private data class TutorialMonitoredElement(
    val type: MonitoredViewType,
    val text: String?,
) : ModifierNodeElement<TutorialMonitoredNode>() {

    override fun create(): TutorialMonitoredNode = TutorialMonitoredNode(type, text)

    override fun update(node: TutorialMonitoredNode) {
        node.setType(type)
        node.setText(text)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "tutorialMonitored"
        properties["type"] = type
        properties["text"] = text
    }
}

private class TutorialMonitoredNode(
    private var type: MonitoredViewType,
    private var text: String?,
) : Modifier.Node(), CompositionLocalConsumerModifierNode, GlobalPositionAwareModifierNode {

    private var manager: MonitoredViewsManager? = null
    private var isBroughtIntoView: Boolean = false

    fun setType(newType: MonitoredViewType) {
        if (newType == type) return

        manager?.detach(type)
        type = newType
        isBroughtIntoView = false
    }

    fun setText(newText: String?) {
        if (newText == text) return

        text = newText
        newText?.let { manager?.notifyTextChanged(type, it) }
    }

    override fun onDetach() {
        manager?.detach(type)
        manager = null
        isBroughtIntoView = false
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        val currentManager = currentValueOf(LocalMonitoredViewsManager)
        if (currentManager !== manager) {
            manager?.detach(type)
            manager = currentManager
        }

        val monitoredViewsManager = manager ?: return
        if (!monitoredViewsManager.attach(type, coordinates.screenPosition())) return
        text?.let { monitoredViewsManager.notifyTextChanged(type, it) }

        if (isBroughtIntoView) return
        isBroughtIntoView = true
        coroutineScope.launch { bringIntoView() }
    }
}

private fun LayoutCoordinates.screenPosition(): Rect {
    val topLeft = positionOnScreen()
    val left = topLeft.x.roundToInt()
    val top = topLeft.y.roundToInt()
    return Rect(left, top, left + size.width, top + size.height)
}
