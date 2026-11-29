package com.nkds.hosikoouma.jasmine.data

import com.nkds.hosikoouma.jasmine.datamodels.LyricsLine
import com.nkds.hosikoouma.jasmine.datamodels.LyricsWord

/** Parses the word-timed YAML document returned in LRCLIB's `lyricsfile` field. */
object LrcLibWordSyncParser {
    private data class RawWord(
        val text: String,
        val startTime: Long?,
        val endTime: Long?
    )

    private data class RawLine(
        var text: String? = null,
        var startTime: Long? = null,
        var endTime: Long? = null,
        val words: MutableList<RawWord> = mutableListOf()
    )

    fun parse(document: String?): List<LyricsLine>? {
        if (document.isNullOrBlank()) return null

        val rawLines = parseLines(document)
        if (rawLines.isEmpty()) return null

        val parsed = rawLines.mapIndexedNotNull { index, raw ->
            val nextLineStart = rawLines.getOrNull(index + 1)?.startTime
            toLyricsLine(raw, nextLineStart)
        }
        return parsed.ifEmpty { null }
    }

    private fun parseLines(document: String): List<RawLine> {
        val lines = mutableListOf<RawLine>()
        var currentLine: RawLine? = null
        var currentWord: RawWordBuilder? = null
        var readingLyrics = false
        var readingWords = false

        fun finishWord() {
            val builder = currentWord ?: return
            currentLine?.words?.add(builder.build())
            currentWord = null
        }

        fun finishLine() {
            finishWord()
            currentLine?.let(lines::add)
            currentLine = null
            readingWords = false
        }

        document.lineSequence().forEach { sourceLine ->
            val indentation = sourceLine.takeWhile { it == ' ' }.length
            val content = sourceLine.drop(indentation).trimEnd()

            if (!readingLyrics) {
                if (indentation == 0 && content == "lines:") readingLyrics = true
                return@forEach
            }

            if (indentation == 0 && content.startsWith("- text:")) {
                finishLine()
                currentLine = RawLine(text = decodeScalar(content.substringAfter("- text:")))
                return@forEach
            }

            if (indentation == 0 && content.isNotEmpty()) {
                finishLine()
                return@forEach
            }

            val line = currentLine ?: return@forEach
            when {
                indentation == 2 && content == "words:" -> {
                    finishWord()
                    readingWords = true
                }

                indentation == 2 && readingWords && content.startsWith("- text:") -> {
                    finishWord()
                    currentWord = RawWordBuilder(
                        text = decodeScalar(content.substringAfter("- text:")) ?: ""
                    )
                }

                indentation == 2 && content.startsWith("start_ms:") -> {
                    line.startTime = decodeScalar(content.substringAfter("start_ms:"))?.toLongOrNull()
                }

                indentation == 2 && content.startsWith("end_ms:") -> {
                    line.endTime = decodeScalar(content.substringAfter("end_ms:"))?.toLongOrNull()
                }

                indentation == 4 && currentWord != null && content.startsWith("start_ms:") -> {
                    currentWord?.startTime = decodeScalar(content.substringAfter("start_ms:"))?.toLongOrNull()
                }

                indentation == 4 && currentWord != null && content.startsWith("end_ms:") -> {
                    currentWord?.endTime = decodeScalar(content.substringAfter("end_ms:"))?.toLongOrNull()
                }
            }
        }
        finishLine()
        return lines
    }

    private fun toLyricsLine(raw: RawLine, nextLineStart: Long?): LyricsLine? {
        val validWords = raw.words.filter { it.text.isNotBlank() && it.startTime != null && it.startTime >= 0 }
        val text = raw.text ?: validWords.joinToString(separator = "") { it.text }
        val lineStart = raw.startTime ?: validWords.firstOrNull()?.startTime ?: return null
        if (lineStart < 0) return null
        if (validWords.isEmpty()) return LyricsLine(lineStart, text)

        val ranges = mutableListOf<IntRange>()
        var searchFrom = 0
        for (word in validWords) {
            val visibleText = word.text.trim()
            if (visibleText.isEmpty()) continue
            val start = text.indexOf(visibleText, searchFrom)
            if (start < 0) return LyricsLine(lineStart, text)
            val endExclusive = start + visibleText.length
            ranges += start until endExclusive
            searchFrom = endExclusive
        }
        if (ranges.isEmpty() || ranges.size != validWords.count { it.text.isNotBlank() }) {
            return LyricsLine(lineStart, text)
        }

        val timedWords = validWords.mapIndexedNotNull { index, word ->
            val range = ranges.getOrNull(index) ?: return@mapIndexedNotNull null
            val start = word.startTime ?: return@mapIndexedNotNull null
            val nextWordStart = validWords.getOrNull(index + 1)?.startTime
            val end = sequenceOf(word.endTime, nextWordStart, raw.endTime, nextLineStart)
                .filterNotNull()
                .firstOrNull { it > start }
                ?: (start + maxOf(500L, range.count() * 150L))

            LyricsWord(
                startTime = start,
                endTime = end.coerceAtLeast(start + 1),
                startOffset = range.first,
                endOffset = range.last + 1
            )
        }

        return LyricsLine(lineStart, text, timedWords.ifEmpty { null })
    }

    private class RawWordBuilder(
        val text: String,
        var startTime: Long? = null,
        var endTime: Long? = null
    ) {
        fun build() = RawWord(text, startTime, endTime)
    }

    private fun decodeScalar(rawValue: String): String? {
        val value = rawValue.trim()
        if (value.isEmpty() || value == "~" || value == "null") return null

        if (value.first() == '\'' && value.lastOrNull() == '\'') {
            return value.substring(1, value.length - 1).replace("''", "'")
        }
        if (value.first() == '"' && value.lastOrNull() == '"') {
            val body = value.substring(1, value.length - 1)
            return buildString(body.length) {
                var index = 0
                while (index < body.length) {
                    val char = body[index++]
                    if (char != '\\' || index >= body.length) {
                        append(char)
                        continue
                    }
                    when (val escaped = body[index++]) {
                        'n' -> append('\n')
                        'r' -> append('\r')
                        't' -> append('\t')
                        '"', '\\', '/' -> append(escaped)
                        'u' -> {
                            if (index + 4 <= body.length) {
                                append(body.substring(index, index + 4).toIntOrNull(16)?.toChar() ?: return null)
                                index += 4
                            } else return null
                        }
                        else -> append(escaped)
                    }
                }
            }
        }
        return value.removeSuffix(" #").trimEnd()
    }
}
