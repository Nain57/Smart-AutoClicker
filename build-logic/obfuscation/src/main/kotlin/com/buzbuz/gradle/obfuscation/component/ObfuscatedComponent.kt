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

import com.buzbuz.gradle.obfuscation.extensions.ObfuscatedComponentNamedObject
import com.buzbuz.gradle.obfuscation.getExtraActualApplicationId
import com.buzbuz.gradle.obfuscation.getExtraOriginalApplicationId
import com.buzbuz.gradle.obfuscation.nextString
import com.buzbuz.gradle.obfuscation.sourceFolderPath
import org.gradle.api.Project
import org.gradle.kotlin.dsl.support.uppercaseFirstChar
import kotlin.random.Random


internal data class ObfuscatedComponent(
    val module: Project,
    val originalComponentName: String,
    val originalPackageName: String,
    val originalFlattenComponentName: String,
    val originalClassName: String,
    val originalFilePath: String,
    val randomizedClassName: String,
    val randomizedFlattenComponentName: String,
    val randomizedPackageRootPath: String,
    val randomizedFileDirectoryPath: String,
    val randomizedFilePath: String,
    val manifestPlaceholderKey: String,
    val manifestPlaceholderValue: String,
)

internal fun ObfuscatedComponentNamedObject.toDomain(target: Project, random: Random): ObfuscatedComponent {
    val componentModule = module?.let(target::project) ?: target
    val sourceFolderPath = "${componentModule.sourceFolderPath()}/src/main/java"

    val originalPackagePath = name.substringBeforeLast('.').replace('.', '/')
    val originalPackageName = name.substringBeforeLast('.')
    val originalClassName = name.substringAfterLast('.')
    val originalFilePath = "$sourceFolderPath/$originalPackagePath/$originalClassName.kt"

    val originalAppId = target.getExtraOriginalApplicationId()
    val originalRelativeClassName = name.removePrefix(originalAppId)
    val originalFlattenComponentName = "$originalAppId/$originalRelativeClassName"

    val randomizedAppId = target.getExtraActualApplicationId()
    val randomizedPackagePath = randomizedAppId.replace('.', '/')
    val randomizedPackageRootPath = "$sourceFolderPath/${randomizedPackagePath.substringBefore('/')}"
    val randomizedFileDirectoryPath = "$sourceFolderPath/$randomizedPackagePath"

    val randomClassName = random.nextString(10).uppercaseFirstChar()
    val randomFilePath = "$randomizedFileDirectoryPath/$randomClassName.kt"
    val randomizedFlattenComponentName = "$randomizedAppId/.$randomClassName"

    val placeholderKey = originalClassName.replaceFirstChar { it.lowercase() }
    val placeholderValue = "$randomizedAppId.$randomClassName"

    return ObfuscatedComponent(
        module = componentModule,
        originalComponentName = name,
        originalPackageName = originalPackageName,
        originalFlattenComponentName = originalFlattenComponentName,
        originalClassName = originalClassName,
        originalFilePath = originalFilePath,
        randomizedClassName = randomClassName,
        randomizedFlattenComponentName = randomizedFlattenComponentName,
        randomizedPackageRootPath = randomizedPackageRootPath,
        randomizedFileDirectoryPath = randomizedFileDirectoryPath,
        randomizedFilePath = randomFilePath,
        manifestPlaceholderKey = placeholderKey,
        manifestPlaceholderValue = placeholderValue,
    )
}

