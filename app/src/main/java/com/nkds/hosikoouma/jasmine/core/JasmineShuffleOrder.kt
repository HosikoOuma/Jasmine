package com.nkds.hosikoouma.jasmine.core

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.source.ShuffleOrder
import java.util.Random

/**
 * A custom [ShuffleOrder] optimized for performance (O(1) lookups).
 * Ensures "manual" tracks (Play Next) are played in their timeline order 
 * immediately following the current track, while the rest are shuffled.
 */
@OptIn(UnstableApi::class)
class JasmineShuffleOrder(
    private val numItems: Int,
    private val manualIndices: Set<Int>,
    private val currentIndex: Int,
    private val random: Random = Random()
) : ShuffleOrder {

    private val shuffledIndices: IntArray = IntArray(numItems)
    private val indexToPos: IntArray = IntArray(numItems) { -1 }

    init {
        buildOrder()
    }

    private fun buildOrder() {
        if (numItems <= 0) return
        
        val pool = mutableListOf<Int>()
        val manualBlock = mutableListOf<Int>()
        
        // 1. Separate manual tracks that are AFTER current index
        for (i in 0 until numItems) {
            if (i == currentIndex) continue
            if (i in manualIndices && i > currentIndex) {
                manualBlock.add(i)
            } else {
                pool.add(i)
            }
        }
        
        // 2. Shuffle the pool
        pool.shuffle(random)
        
        // 3. Construct the sequence
        var cursor = 0
        
        // Current track always first in the new shuffle order to prevent jumping
        val safeCurrent = currentIndex.coerceIn(0, numItems - 1)
        addIndexToOrder(cursor++, safeCurrent)
        
        // Manual block
        for (idx in manualBlock) {
            if (cursor < numItems) addIndexToOrder(cursor++, idx)
        }
        
        // Shuffled pool
        for (idx in pool) {
            if (cursor < numItems) addIndexToOrder(cursor++, idx)
        }
    }

    private fun addIndexToOrder(pos: Int, index: Int) {
        shuffledIndices[pos] = index
        if (index in 0 until numItems) {
            indexToPos[index] = pos
        }
    }

    override fun getNextIndex(index: Int): Int {
        if (index < 0 || index >= numItems) return C.INDEX_UNSET
        val pos = indexToPos[index]
        return if (pos != -1 && pos < numItems - 1) shuffledIndices[pos + 1] else C.INDEX_UNSET
    }

    override fun getPreviousIndex(index: Int): Int {
        if (index < 0 || index >= numItems) return C.INDEX_UNSET
        val pos = indexToPos[index]
        return if (pos != -1 && pos > 0) shuffledIndices[pos - 1] else C.INDEX_UNSET
    }

    override fun getLastIndex(): Int = if (numItems > 0) shuffledIndices[numItems - 1] else C.INDEX_UNSET

    override fun getFirstIndex(): Int = if (numItems > 0) shuffledIndices[0] else C.INDEX_UNSET

    override fun getLength(): Int = numItems

    override fun cloneAndInsert(insertionIndex: Int, insertionCount: Int): ShuffleOrder {
        return JasmineShuffleOrder(numItems + insertionCount, manualIndices, currentIndex, random)
    }

    override fun cloneAndRemove(indexFrom: Int, indexTo: Int): ShuffleOrder {
        return JasmineShuffleOrder(numItems - (indexTo - indexFrom), manualIndices, currentIndex, random)
    }

    override fun cloneAndClear(): ShuffleOrder {
        return JasmineShuffleOrder(0, emptySet(), C.INDEX_UNSET, random)
    }
}
