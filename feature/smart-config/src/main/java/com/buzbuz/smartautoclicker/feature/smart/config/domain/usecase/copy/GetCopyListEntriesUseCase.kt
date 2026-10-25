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
package com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.copy

import androidx.annotation.StringRes

import javax.inject.Inject

/**
 * Items available for copy, displayed under a header.
 *
 * @param title the title of the header.
 * @param items the items of this section, in their displayed order.
 */
data class CopySection<T>(
    @field:StringRes val title: Int,
    val items: List<T>,
)

/** @return the items of all sections, in their displayed order. */
fun <T> List<CopySection<T>>.allItems(): List<T> =
    flatMap { section -> section.items }

/** An entry of a copy list. */
sealed interface CopyListEntry<out T> {
    data class Header(@field:StringRes val title: Int) : CopyListEntry<Nothing>
    data class Item<T>(val value: T) : CopyListEntry<T>
}

/** Builds the entries of a copy dialog list, from the sections of items available for copy and the search query. */
class GetCopyListEntriesUseCase @Inject constructor() {

    /**
     * @param sections the items available for copy, by sections.
     * @param query the search query, empty if there is none.
     * @param nameOf provides the name of an item, matched against the query.
     *
     * @return without a query, the non empty sections with their header. With a query, the items with a name
     * containing it, ignoring the case, without any header.
     */
    operator fun <T> invoke(
        sections: List<CopySection<T>>,
        query: String,
        nameOf: (T) -> String,
    ): List<CopyListEntry<T>> =
        if (query.isEmpty()) {
            buildList {
                sections.forEach { section ->
                    if (section.items.isEmpty()) return@forEach
                    add(CopyListEntry.Header(section.title))
                    section.items.forEach { item -> add(CopyListEntry.Item(item)) }
                }
            }
        } else {
            sections.allItems()
                .filter { item -> nameOf(item).contains(query, ignoreCase = true) }
                .map { item -> CopyListEntry.Item(item) }
        }
}
