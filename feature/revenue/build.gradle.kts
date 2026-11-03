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

plugins {
    alias(libs.plugins.buzbuz.androidLibrary)
    alias(libs.plugins.buzbuz.androidCompose)
    alias(libs.plugins.buzbuz.androidUnitTest)
    alias(libs.plugins.buzbuz.flavour)
    alias(libs.plugins.buzbuz.buildParameters)
    alias(libs.plugins.buzbuz.hilt)
}

android {
    namespace = "com.buzbuz.smartautoclicker.feature.revenue"
}

dependencies {
    implementation(libs.kotlinx.coroutines.core)

    implementation(project(":core:common:base"))
    implementation(project(":core:common:navigation"))
    implementation(project(":core:common:quality"))
    implementation(project(":core:common:revenue"))
    implementation(project(":core:common:ui"))

    playStoreImplementation(libs.androidx.core.ktx)
    playStoreImplementation(libs.androidx.lifecycle.viewmodel.ktx)
    playStoreImplementation(libs.androidx.activity.compose)
    playStoreImplementation(libs.androidx.lifecycle.runtime.compose)
    playStoreImplementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    playStoreImplementation(project(":core:common:designsystem"))

    playStoreImplementation(libs.google.material)
}
