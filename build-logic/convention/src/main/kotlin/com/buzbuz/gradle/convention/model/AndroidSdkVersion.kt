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
package com.buzbuz.gradle.convention.model

/**
 * An Android SDK version, with its optional minor API level (e.g. "37.2").
 * Minor releases only exist for compileSdk, targetSdk always uses the major API level.
 */
data class AndroidSdkVersion(val major: Int, val minor: Int) {

    companion object {
        fun parse(version: String): AndroidSdkVersion {
            val parts = version.split('.')
            require(parts.size in 1..2) { "Invalid Android SDK version: $version" }

            return AndroidSdkVersion(
                major = parts[0].toInt(),
                minor = parts.getOrNull(1)?.toInt() ?: 0,
            )
        }
    }

    override fun toString(): String = "$major.$minor"
}
