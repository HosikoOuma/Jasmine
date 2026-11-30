package com.nkds.hosikoouma.jasmine.core.utils

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.CancellationException

class PcmWaveReverserTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun stereoFramesKeepTheirChannelsAndLittleEndianSamples() {
        val bytes = byteArrayOf(1, 2, 11, 12, 3, 4, 13, 14, 5, 6, 15, 16)
        PcmWaveReverser.reverseFrames(bytes, bytes.size, 4)
        assertArrayEquals(byteArrayOf(5, 6, 15, 16, 3, 4, 13, 14, 1, 2, 11, 12), bytes)
    }

    @Test
    fun monoSamplesKeepTheirByteOrderAndUnusedBufferSpace() {
        val bytes = byteArrayOf(1, 2, 3, 4, 5, 6, 99, 98)
        PcmWaveReverser.reverseFrames(bytes, 6, 2)
        assertArrayEquals(byteArrayOf(5, 6, 3, 4, 1, 2, 99, 98), bytes)
    }

    @Test
    fun reversalIsLosslessAndInvolutive() {
        val bytes = ByteArray(48_000) { (it * 31).toByte() }
        val original = bytes.copyOf()
        PcmWaveReverser.reverseFrames(bytes, bytes.size, 12)
        PcmWaveReverser.reverseFrames(bytes, bytes.size, 12)
        assertArrayEquals(original, bytes)
    }

    @Test
    fun waveHeaderAndAudioAreCorrectAcrossMultipleDiskBlocks() {
        val frames = 40_003
        val original = ByteBuffer.allocate(frames * 4).order(ByteOrder.LITTLE_ENDIAN)
        val reversed = ByteBuffer.allocate(frames * 4).order(ByteOrder.LITTLE_ENDIAN)
        for (index in 0 until frames) original.putShort(index.toShort()).putShort((-index).toShort())
        for (index in frames - 1 downTo 0) reversed.putShort(index.toShort()).putShort((-index).toShort())
        val pcm = temporaryFolder.newFile("source.pcm").apply { writeBytes(original.array()) }
        val wave = temporaryFolder.newFile("reversed.wav")

        PcmWaveReverser.writeReversed(pcm, wave, sampleRate = 48_000, channelCount = 2)

        val bytes = wave.readBytes()
        val header = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals("RIFF", String(bytes, 0, 4, Charsets.US_ASCII))
        assertEquals(bytes.size - 8, header.getInt(4))
        assertEquals("WAVEfmt ", String(bytes, 8, 8, Charsets.US_ASCII))
        assertEquals(16, header.getInt(16))
        assertEquals(1, header.getShort(20).toInt())
        assertEquals(2, header.getShort(22).toInt())
        assertEquals(48_000, header.getInt(24))
        assertEquals(192_000, header.getInt(28))
        assertEquals(4, header.getShort(32).toInt())
        assertEquals(16, header.getShort(34).toInt())
        assertEquals("data", String(bytes, 36, 4, Charsets.US_ASCII))
        assertEquals(original.capacity(), header.getInt(40))
        assertArrayEquals(reversed.array(), bytes.copyOfRange(44, bytes.size))
        assertArrayEquals(original.array(), pcm.readBytes())
    }

    @Test(expected = IllegalArgumentException::class)
    fun incompleteFramesAreRejected() {
        val pcm = temporaryFolder.newFile().apply { writeBytes(byteArrayOf(1, 2, 3)) }
        PcmWaveReverser.writeReversed(pcm, temporaryFolder.newFile(), 44_100, 2)
    }

    @Test(expected = IllegalArgumentException::class)
    fun emptyAudioIsRejected() {
        PcmWaveReverser.writeReversed(temporaryFolder.newFile(), temporaryFolder.newFile(), 44_100, 1)
    }

    @Test
    fun cancellationIsCheckedBetweenDiskBlocks() {
        val pcm = temporaryFolder.newFile().apply { writeBytes(ByteArray(200_000)) }
        var checks = 0
        var cancelled = false
        try {
            PcmWaveReverser.writeReversed(pcm, temporaryFolder.newFile(), 44_100, 2) {
                if (++checks == 2) throw CancellationException()
            }
        } catch (_: CancellationException) {
            cancelled = true
        }
        assertTrue(cancelled)
        assertEquals(2, checks)
        assertEquals(200_000L, pcm.length())
    }
}
