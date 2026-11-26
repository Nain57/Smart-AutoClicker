/*
 * Copyright (C) 2025 Kevin Buzeau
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
package com.buzbuz.gradle.obfuscation.component

internal class ConfigFileContentBuilder {

    var appId: String? = null
    var isRandomized: Boolean ? = null
    var obfuscatedComponents: Iterable<ObfuscatedComponent>? = null


    fun build(): String =
        buildString {
            append(buildHeader())
            append(buildContent())
            append("\n}")
        }

    private fun buildHeader(): String =
        """
            // THIS FILE IS GENERATED, DO NOT MODIFY
            package ${appId!!}
            
            import android.content.ComponentName
            import android.content.Context

            object ComponentConfig {
        """.trimIndent()

    private fun buildContent(): String {
        val appIdVal = createAppIdConstVal(appId ?: "")
        val componentVals = obfuscatedComponents!!.fold("") { acc, new ->
            acc + "\n" + createComponentConstVal(new)
        }

        return appIdVal + componentVals
    }


    private fun createComponentConstVal(obfuscatedComponent: ObfuscatedComponent): String = with(obfuscatedComponent) {
        val functionName = originalClassName.replaceFirstChar { it.lowercase() }
        val className =
            if (isRandomized == true) randomizedComponentName
            else originalComponentName

        // The package is taken from the context: the application id can have a suffix (debug builds) unknown here.
        return "    fun $functionName(context: Context): ComponentName = ComponentName(context, \"$className\")"
    }

    private fun createAppIdConstVal(appId: String): String =
        "\n    const val ORIGINAL_APP_ID = \"$appId\" \n"
}
