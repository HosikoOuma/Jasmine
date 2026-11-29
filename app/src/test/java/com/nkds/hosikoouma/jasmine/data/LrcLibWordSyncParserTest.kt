package com.nkds.hosikoouma.jasmine.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class LrcLibWordSyncParserTest {
    @Test
    fun parsesWordTimingsAndTextOffsets() {
        val lyricsFile = """
            version: '1.0'
            metadata:
              title: Example
            lines:
            - text: 'Hello, world!'
              start_ms: 1000
              end_ms: 2400
              words:
              - text: 'Hello, '
                start_ms: 1000
              - text: world!
                start_ms: 1700
            plain: |
              ignored
        """.trimIndent()

        val lines = LrcLibWordSyncParser.parse(lyricsFile)

        assertNotNull(lines)
        assertEquals(1, lines?.size)
        assertEquals("Hello, world!", lines?.single()?.text)
        val words = lines?.single()?.words
        assertNotNull(words)
        assertEquals(2, words?.size)
        assertEquals(1000L, words?.get(0)?.startTime)
        assertEquals(1700L, words?.get(0)?.endTime)
        assertEquals(0, words?.get(0)?.startOffset)
        assertEquals(6, words?.get(0)?.endOffset)
        assertEquals(1700L, words?.get(1)?.startTime)
        assertEquals(2400L, words?.get(1)?.endTime)
        assertEquals(7, words?.get(1)?.startOffset)
        assertEquals(13, words?.get(1)?.endOffset)
    }

    @Test
    fun fallsBackToLineTimingWhenWordTextDoesNotMatch() {
        val lyricsFile = """
            lines:
            - text: 'A different line'
              start_ms: 2000
              words:
              - text: unavailable
                start_ms: 2100
        """.trimIndent()

        val line = LrcLibWordSyncParser.parse(lyricsFile)?.single()

        assertEquals("A different line", line?.text)
        assertNull(line?.words)
    }

    @Test
    fun returnsNullWhenDocumentHasNoTimedLines() {
        assertNull(LrcLibWordSyncParser.parse("lyrics: none"))
    }
}
