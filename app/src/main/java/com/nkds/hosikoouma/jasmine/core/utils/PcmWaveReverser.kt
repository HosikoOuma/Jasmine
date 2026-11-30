package com.nkds.hosikoouma.jasmine.core.utils

import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Reverses complete PCM16 frames, keeping channel order and sample byte order intact. */
object PcmWaveReverser {
    fun writeReversed(
        pcm: File,
        wave: File,
        sampleRate: Int,
        channelCount: Int,
        checkCancelled: () -> Unit = {}
    ) {
        require(pcm.canonicalPath != wave.canonicalPath)
        require(sampleRate in 1..384_000 && channelCount in 1..8)
        val frameSize = channelCount * 2
        val size = pcm.length()
        require(size > 0 && size % frameSize == 0L && size <= 0xFFFFFFFFL - 36)
        val block = ByteArray((64 * 1024 / frameSize) * frameSize)

        RandomAccessFile(pcm, "r").use { input ->
            FileOutputStream(wave).use { output ->
                val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
                    .put("RIFF".toByteArray(Charsets.US_ASCII)).putInt((size + 36).toInt())
                    .put("WAVEfmt ".toByteArray(Charsets.US_ASCII)).putInt(16)
                    .putShort(1).putShort(channelCount.toShort()).putInt(sampleRate)
                    .putInt(sampleRate * frameSize).putShort(frameSize.toShort()).putShort(16)
                    .put("data".toByteArray(Charsets.US_ASCII)).putInt(size.toInt())
                output.write(header.array())
                var remaining = size
                while (remaining > 0) {
                    checkCancelled()
                    val count = minOf(remaining, block.size.toLong()).toInt()
                    remaining -= count
                    input.seek(remaining)
                    input.readFully(block, 0, count)
                    reverseFrames(block, count, frameSize)
                    output.write(block, 0, count)
                }
            }
        }
    }

    internal fun reverseFrames(bytes: ByteArray, size: Int, frameSize: Int) {
        require(frameSize > 0 && size in 0..bytes.size && size % frameSize == 0)
        var left = 0
        var right = size - frameSize
        while (left < right) {
            for (offset in 0 until frameSize) {
                val value = bytes[left + offset]
                bytes[left + offset] = bytes[right + offset]
                bytes[right + offset] = value
            }
            left += frameSize
            right -= frameSize
        }
    }
}
