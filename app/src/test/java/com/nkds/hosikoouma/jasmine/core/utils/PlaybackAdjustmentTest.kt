package com.nkds.hosikoouma.jasmine.core.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackAdjustmentTest {
    @Test
    fun manualInputAcceptsBothDecimalSeparatorsAndRangeBoundaries() {
        assertEquals(0.1f, PlaybackAdjustment.parse("0.1"))
        assertEquals(5f, PlaybackAdjustment.parse("5"))
        assertEquals(1.37f, PlaybackAdjustment.parse(" 1,37 "))
        assertEquals(3.42f, PlaybackAdjustment.parse("3.42"))
    }

    @Test
    fun invalidManualInputCannotBeApplied() {
        listOf("", " ", "abc", "0", "-1", "0.09", "5.01", "NaN", "Infinity", "1e99", "1,2.3")
            .forEach { assertNull(it, PlaybackAdjustment.parse(it)) }
    }

    @Test
    fun manualInputIsRoundedToHundredths() {
        assertEquals(1.23f, PlaybackAdjustment.parse("1.234"))
        assertEquals(1.24f, PlaybackAdjustment.parse("1.236"))
        assertEquals(0.1f, PlaybackAdjustment.parse("0.101"))
        assertEquals(5f, PlaybackAdjustment.parse("4.999"))
    }

    @Test
    fun fineAdjustmentReachesBothEndsWithoutFloatingPointDrift() {
        var value = PlaybackAdjustment.MIN
        for (hundredths in 11..500) {
            value = PlaybackAdjustment.snap(value + PlaybackAdjustment.STEP)
            assertEquals(hundredths / 100f, value, 0f)
        }
        assertEquals(5f, PlaybackAdjustment.snap(value + PlaybackAdjustment.STEP), 0f)
        for (hundredths in 499 downTo 10) {
            value = PlaybackAdjustment.snap(value - PlaybackAdjustment.STEP)
            assertEquals(hundredths / 100f, value, 0f)
        }
        assertEquals(0.1f, PlaybackAdjustment.snap(value - PlaybackAdjustment.STEP), 0f)
    }

    @Test
    fun sliderValuesStayWithinBoundsAndNonFiniteValuesAreSafe() {
        assertEquals(0.1f, PlaybackAdjustment.snap(-100f), 0f)
        assertEquals(5f, PlaybackAdjustment.snap(Float.MAX_VALUE), 0f)
        listOf(Float.NaN, Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY).forEach {
            assertEquals(1f, PlaybackAdjustment.snap(it), 0f)
        }
    }
}
