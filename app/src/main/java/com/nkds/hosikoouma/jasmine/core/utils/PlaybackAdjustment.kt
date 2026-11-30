package com.nkds.hosikoouma.jasmine.core.utils

import kotlin.math.roundToInt

object PlaybackAdjustment {
    const val MIN = 0.1f
    const val MAX = 5f
    const val DEFAULT = 1f
    const val STEP = 0.01f

    val range = MIN..MAX
    val presets = listOf(0.1f, 0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f, 3f, 4f, 5f)

    fun snap(value: Float): Float {
        if (!value.isFinite()) return DEFAULT
        return (value.coerceIn(range) * 100).roundToInt() / 100f
    }

    fun parse(text: String): Float? {
        val value = text.trim().replace(',', '.').toFloatOrNull() ?: return null
        return value.takeIf { it.isFinite() && it in range }?.let(::snap)
    }
}
