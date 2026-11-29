package com.nkds.hosikoouma.jasmine.core.utils

import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import kotlin.random.Random

/** Queue positions are separate from the player's original media-item indices. */
object PlaybackOrder {
    fun indices(timeline: Timeline, shuffle: Boolean): IntArray {
        if (!shuffle) return IntArray(timeline.windowCount) { it }
        val result = IntArray(timeline.windowCount)
        var index = timeline.getFirstWindowIndex(true)
        for (position in result.indices) {
            check(index != C.INDEX_UNSET) { "Incomplete playback order" }
            result[position] = index
            index = timeline.getNextWindowIndex(index, Player.REPEAT_MODE_OFF, true)
        }
        return result
    }

    fun shuffled(
        size: Int,
        currentIndex: Int,
        manualIndices: Set<Int> = emptySet(),
        random: Random = Random.Default
    ): IntArray {
        if (size == 0) return IntArray(0)
        val anchor = currentIndex.coerceIn(0, size - 1)
        val manual = manualIndices.filter { it > anchor && it < size }.sorted()
        val manualSet = manual.toHashSet()
        val pool = IntArray(size - manual.size - 1)
        var cursor = 0
        for (index in 0 until size) {
            if (index != anchor && index !in manualSet) pool[cursor++] = index
        }
        pool.shuffle(random)
        return IntArray(size).also { order ->
            order[0] = anchor
            manual.forEachIndexed { position, index -> order[position + 1] = index }
            pool.copyInto(order, destinationOffset = manual.size + 1)
        }
    }

    /** Insert new timeline indices after an existing item without reshuffling the rest. */
    fun insertAfter(order: IntArray, insertionIndex: Int, count: Int, afterIndex: Int): IntArray {
        require(insertionIndex in 0..order.size && count >= 0)
        val afterPosition = order.indexOf(afterIndex)
        val insertPosition = if (afterPosition == -1) order.size else afterPosition + 1
        return IntArray(order.size + count) { position ->
            if (position in insertPosition until insertPosition + count) {
                insertionIndex + position - insertPosition
            } else {
                val oldPosition = if (position < insertPosition) position else position - count
                val oldIndex = order[oldPosition]
                if (oldIndex >= insertionIndex) oldIndex + count else oldIndex
            }
        }
    }

    fun move(order: IntArray, fromIndex: Int, toIndex: Int): IntArray {
        val from = order.indexOf(fromIndex)
        val to = order.indexOf(toIndex)
        require(from != -1 && to != -1)
        return order.copyOf().also { result ->
            when {
                from < to -> order.copyInto(result, from, from + 1, to + 1)
                from > to -> order.copyInto(result, to + 1, to, from)
            }
            result[to] = fromIndex
        }
    }
}
