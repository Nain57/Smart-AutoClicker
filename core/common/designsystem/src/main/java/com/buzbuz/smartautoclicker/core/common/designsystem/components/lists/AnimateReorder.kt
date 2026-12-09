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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.lists

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.round

import kotlinx.coroutines.launch

/**
 * Animates the move of an item of a non lazy list (a [androidx.compose.foundation.layout.Column] in a scroll for
 * example) when the list is reordered, as [androidx.compose.foundation.lazy.LazyItemScope.animateItem] does in a lazy
 * one. The item must be keyed by its identity, otherwise it is recreated instead of being moved.
 *
 * Only reorders are animated: the item moves to its new position immediately when another item is resized, added or
 * removed.
 *
 * @param index the index of the item in the list.
 * @param listSize the number of items in the list.
 */
fun Modifier.animateReorder(index: Int, listSize: Int): Modifier =
    this then AnimateReorderElement(index, listSize)

private data class AnimateReorderElement(
    private val index: Int,
    private val listSize: Int,
) : ModifierNodeElement<AnimateReorderNode>() {

    override fun create(): AnimateReorderNode = AnimateReorderNode(index, listSize)

    override fun update(node: AnimateReorderNode) {
        node.index = index
        node.listSize = listSize
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "animateReorder"
        properties["index"] = index
        properties["listSize"] = listSize
    }
}

private class AnimateReorderNode(
    var index: Int,
    var listSize: Int,
) : Modifier.Node(), LayoutModifierNode {

    /** The position displayed. It follows the position in the parent, with an animation when the list is reordered. */
    private var displayedPosition: Animatable<IntOffset, AnimationVector2D>? = null
    private var placedPosition: IntOffset? = null
    private var placedIndex: Int = index
    private var placedListSize: Int = listSize
    private var isMoveAnimated: Boolean = false

    override fun onDetach() {
        displayedPosition = null
        placedPosition = null
        isMoveAnimated = false
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)

        return layout(placeable.width, placeable.height) {
            // Reading the coordinates re-runs this block each time the parent moves the item.
            val position = coordinates?.positionInParent()?.round()
            if (position == null || isLookingAhead) {
                placeable.place(IntOffset.Zero)
                return@layout
            }

            val animatable = displayedPosition
                ?: Animatable(position, IntOffset.VectorConverter).also { displayedPosition = it }

            if (position != placedPosition) {
                isMoveAnimated = placedPosition != null && index != placedIndex && listSize == placedListSize
                placedPosition = position
                placedIndex = index
                placedListSize = listSize

                coroutineScope.launch {
                    if (isMoveAnimated) animatable.animateTo(position, MoveAnimationSpec)
                    else animatable.snapTo(position)
                }
            }

            placeable.place(if (isMoveAnimated) animatable.value - position else IntOffset.Zero)
        }
    }
}

private val MoveAnimationSpec = spring(
    stiffness = Spring.StiffnessMediumLow,
    visibilityThreshold = IntOffset.VisibilityThreshold,
)
