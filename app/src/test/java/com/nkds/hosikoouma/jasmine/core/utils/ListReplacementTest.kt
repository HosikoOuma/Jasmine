package com.nkds.hosikoouma.jasmine.core.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ListReplacementTest {
    @Test
    fun unchangedQueueNeedsNoMediaSourceReplacement() {
        assertNull(ListReplacement.between(listOf(1, 2, 3), listOf(1, 2, 3)))
        assertNull(ListReplacement.between(emptyList<Int>(), emptyList<Int>()))
        assertNull(ListReplacement.between(List(100_000) { it }, List(100_000) { it }))
    }

    @Test
    fun addingOneTrackRetainsAllExistingMediaSources() {
        assertEquals(
            ListReplacement(2, 2, 3),
            ListReplacement.between(listOf(1, 2, 3, 4), listOf(1, 2, 5, 3, 4))
        )
    }

    @Test
    fun removingOneTrackRetainsTheOtherMediaSources() {
        assertEquals(
            ListReplacement(1, 2, 1),
            ListReplacement.between(listOf(1, 2, 3, 4), listOf(1, 3, 4))
        )
    }

    @Test
    fun replacingOneTrackRetainsBothEnds() {
        assertEquals(
            ListReplacement(1, 2, 2),
            ListReplacement.between(listOf(1, 2, 3), listOf(1, 4, 3))
        )
    }

    @Test
    fun initialLoadAndClearingAQueue() {
        assertEquals(ListReplacement(0, 0, 3), ListReplacement.between(emptyList(), listOf(1, 2, 3)))
        assertEquals(ListReplacement(0, 3, 0), ListReplacement.between(listOf(1, 2, 3), emptyList()))
    }

    @Test
    fun changedMetadataIsTransferredEvenWhenTheTrackIdIsTheSame() {
        data class Item(val id: Int, val title: String)
        assertEquals(
            ListReplacement(0, 1, 1),
            ListReplacement.between(listOf(Item(1, "old")), listOf(Item(1, "new")))
        )
    }

    @Test
    fun plannedReplacementProducesTheRequestedQueueAcrossManyChanges() {
        val queues = listOf(
            emptyList(), listOf(1), listOf(1, 2, 3), listOf(3, 1, 2),
            listOf(1, 4, 5, 2, 3), listOf(1, 2, 3, 4), listOf(1, 1, 2), listOf(5, 4, 3)
        )
        for (old in queues) {
            for (new in queues) {
                val result = old.toMutableList()
                ListReplacement.between(old, new)?.let { change ->
                    result.subList(change.fromIndex, change.oldEndIndex).clear()
                    result.addAll(change.fromIndex, new.subList(change.fromIndex, change.newEndIndex))
                }
                assertEquals("$old -> $new", new, result)
            }
        }
    }
}
