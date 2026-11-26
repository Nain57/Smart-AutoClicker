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
package com.buzbuz.gradle.obfuscation.extensions

/**
 * An exposed Android component (activity, service...) whose class name is randomized when the build is randomized.
 *
 * The name of the object is the fully qualified class name of the component, and its source must be
 * `<module>/src/main/java/<package path>/<ClassName>.kt`.
 *
 * When randomizing, that file is copied into a package named after the random application id, with a random class
 * name. Its package declaration is replaced and every whole word equal to the class name is replaced by the random one.
 * The file must therefore:
 * - declare only this class (one class per file),
 * - import explicitly everything it uses from its original package, including the module `R` class, as the copy
 *   lives in another package,
 * - use the class name only as its own identifier (not as part of another symbol, string or comment meant to stay).
 *
 * The component must be declared in the manifest of its module with `android:name="${placeholder}"`, where
 * `placeholder` is the class name with a lowercase first char (`MyService` -> `myService`). The application module
 * resolves the placeholder when merging the manifests, and the generated `ComponentConfig` exposes the actual
 * component name with a function of the same name (`myService(context)`), built with the running package.
 */
abstract class ObfuscatedComponentNamedObject {
    abstract val name: String

    /**
     * Gradle path of the module containing the component source (e.g. `":feature:quick-settings-tile"`).
     * Null (default) for a component in the module applying the obfuscation plugin.
     */
    var module: String? = null
}