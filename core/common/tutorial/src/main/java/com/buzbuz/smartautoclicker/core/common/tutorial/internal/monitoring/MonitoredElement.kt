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
package com.buzbuz.smartautoclicker.core.common.tutorial.internal.monitoring

import android.graphics.Rect

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The state of a composable monitored by the tutorials, reported by Modifier.tutorialMonitored. */
internal class MonitoredElement {

    private val _position: MutableStateFlow<Rect> = MutableStateFlow(Rect())
    val position: StateFlow<Rect> = _position

    private val _text: MutableStateFlow<String?> = MutableStateFlow(null)
    val text: StateFlow<String?> = _text


    fun setPosition(position: Rect) {
        _position.value = position
    }

    fun setText(text: String?) {
        _text.value = text
    }

    fun reset() {
        _position.value = Rect()
        _text.value = null
    }
}
