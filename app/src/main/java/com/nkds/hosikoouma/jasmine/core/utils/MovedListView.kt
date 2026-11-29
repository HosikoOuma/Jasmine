package com.nkds.hosikoouma.jasmine.core.utils

/** An immutable view of one move; creating it never copies or scans the source list. */
class MovedListView<T>(
    private val source: List<T>,
    private val fromIndex: Int,
    private val toIndex: Int
) : AbstractList<T>() {
    init {
        require(fromIndex in source.indices && toIndex in source.indices)
    }

    override val size: Int get() = source.size

    override fun get(index: Int): T {
        if (index !in indices) throw IndexOutOfBoundsException("Index: $index, size: $size")
        val sourceIndex = when {
            index == toIndex -> fromIndex
            fromIndex < toIndex && index in fromIndex until toIndex -> index + 1
            fromIndex > toIndex && index in (toIndex + 1)..fromIndex -> index - 1
            else -> index
        }
        return source[sourceIndex]
    }
}
