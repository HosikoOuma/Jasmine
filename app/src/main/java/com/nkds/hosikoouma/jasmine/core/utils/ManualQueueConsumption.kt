package com.nkds.hosikoouma.jasmine.core.utils

/** Manual queue entries are one-shot copies, including entries skipped on a forward seek. */
internal object ManualQueueConsumption {
    fun passedIndices(
        size: Int,
        fromIndex: Int,
        toIndex: Int,
        nextIndex: (Int) -> Int,
        isManual: (Int) -> Boolean
    ): List<Int> {
        if (fromIndex !in 0 until size || toIndex !in 0 until size || fromIndex == toIndex) {
            return emptyList()
        }

        val passed = mutableListOf<Int>()
        var index = fromIndex
        repeat(size) {
            if (index == toIndex) return passed
            if (index !in 0 until size) {
                // Going back or wrapping only consumes the entry being left.
                return if (isManual(fromIndex)) listOf(fromIndex) else emptyList()
            }
            if (isManual(index)) passed.add(index)
            index = nextIndex(index)
        }
        return if (isManual(fromIndex)) listOf(fromIndex) else emptyList()
    }
}
