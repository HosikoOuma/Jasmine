package com.nkds.hosikoouma.jasmine.core.utils

/** The smallest contiguous replacement, retaining unchanged prefixes and suffixes. */
data class ListReplacement(val fromIndex: Int, val oldEndIndex: Int, val newEndIndex: Int) {
    companion object {
        fun <T> between(old: List<T>, new: List<T>): ListReplacement? {
            var start = 0
            val commonSize = minOf(old.size, new.size)
            while (start < commonSize && old[start] == new[start]) start++
            if (start == old.size && start == new.size) return null

            var oldEnd = old.size
            var newEnd = new.size
            while (oldEnd > start && newEnd > start && old[oldEnd - 1] == new[newEnd - 1]) {
                oldEnd--
                newEnd--
            }
            return ListReplacement(start, oldEnd, newEnd)
        }
    }
}
