package com.nkds.hosikoouma.jasmine.data

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.SystemClock
import com.nkds.hosikoouma.jasmine.core.utils.PcmWaveReverser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest

/** Decodes on disk instead of retaining a whole track's PCM in memory. Used serially by the service. */
class ReverseAudioPreparer(private val context: Context) {
    private val directory = File(context.cacheDir, "reversed_audio")
    private var initialized = false

    suspend fun prepare(uri: Uri): File = withContext(Dispatchers.IO) {
        if (!initialized) {
            clearCache()
            initialized = true
        }
        if (!directory.isDirectory && !directory.mkdirs()) throw IOException("Cannot create reverse cache")
        val key = MessageDigest.getInstance("SHA-256")
            .digest(uri.toString().toByteArray()).joinToString("") { "%02x".format(it) }
        val result = File(directory, "$key.wav")
        if (result.length() > 44) return@withContext result

        val pcm = File.createTempFile("decoded_", ".pcm", directory)
        var pending: File? = null
        try {
            val pendingWave = File.createTempFile("reversed_", ".part", directory)
            pending = pendingWave
            val format = decode(uri, pcm)
            val coroutineContext = currentCoroutineContext()
            PcmWaveReverser.writeReversed(pcm, pendingWave, format.sampleRate, format.channels) {
                coroutineContext.ensureActive()
            }
            coroutineContext.ensureActive()
            if (!pendingWave.renameTo(result)) throw IOException("Cannot finish reversed audio")
            result
        } finally {
            pcm.delete()
            pending?.delete()
        }
    }

    fun clearCache() {
        directory.listFiles()?.filter { it.isFile }?.forEach { it.delete() }
    }

    private data class PcmFormat(val sampleRate: Int, val channels: Int)

    private suspend fun decode(uri: Uri, destination: File): PcmFormat {
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        var started = false
        try {
            extractor.setDataSource(context, uri, emptyMap())
            val trackIndex = (0 until extractor.trackCount).firstOrNull {
                extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            } ?: throw UnsupportedOperationException("No decodable audio track")
            extractor.selectTrack(trackIndex)
            val inputFormat = extractor.getTrackFormat(trackIndex)
            val mime = inputFormat.getString(MediaFormat.KEY_MIME)
                ?: throw UnsupportedOperationException("Unknown audio format")
            inputFormat.setInteger(MediaFormat.KEY_PCM_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
            val codec = MediaCodec.createDecoderByType(mime)
            decoder = codec
            codec.configure(inputFormat, null, null, 0)
            codec.start()
            started = true

            var format: PcmFormat? = null
            var inputEnded = false
            var outputEnded = false
            var decodedBytes = 0L
            var lastProgress = SystemClock.elapsedRealtime()
            val info = MediaCodec.BufferInfo()
            FileOutputStream(destination).channel.use { output ->
                while (!outputEnded) {
                    currentCoroutineContext().ensureActive()
                    if (SystemClock.elapsedRealtime() - lastProgress > 30_000) {
                        throw IOException("Audio decoder stalled")
                    }
                    if (!inputEnded) {
                        val inputIndex = codec.dequeueInputBuffer(10_000)
                        if (inputIndex >= 0) {
                            val buffer = codec.getInputBuffer(inputIndex) ?: throw IOException("Missing input buffer")
                            buffer.clear()
                            if (extractor.sampleTime >= 0 &&
                                extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_ENCRYPTED != 0) {
                                throw UnsupportedOperationException("Encrypted audio cannot be reversed")
                            }
                            val size = extractor.readSampleData(buffer, 0)
                            if (size < 0) {
                                codec.queueInputBuffer(inputIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputEnded = true
                            } else {
                                val flags = if (extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME != 0) {
                                    MediaCodec.BUFFER_FLAG_PARTIAL_FRAME
                                } else 0
                                codec.queueInputBuffer(inputIndex, 0, size, extractor.sampleTime.coerceAtLeast(0), flags)
                                extractor.advance()
                            }
                            lastProgress = SystemClock.elapsedRealtime()
                        }
                    }

                    when (val index = codec.dequeueOutputBuffer(info, 10_000)) {
                        MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val outputFormat = codec.outputFormat
                            val encoding = if (outputFormat.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                                outputFormat.getInteger(MediaFormat.KEY_PCM_ENCODING)
                            } else AudioFormat.ENCODING_PCM_16BIT
                            if (encoding != AudioFormat.ENCODING_PCM_16BIT) {
                                throw UnsupportedOperationException("Decoder does not provide PCM16")
                            }
                            val next = PcmFormat(
                                outputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE),
                                outputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                            )
                            if (decodedBytes > 0 && format != next) {
                                throw UnsupportedOperationException("Changing audio format")
                            }
                            format = next
                            lastProgress = SystemClock.elapsedRealtime()
                        }
                        else -> if (index >= 0) {
                            try {
                                if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                                    decodedBytes += info.size
                                    if (decodedBytes > MAX_PCM_BYTES ||
                                        directory.usableSpace < decodedBytes + info.size + MIN_FREE_BYTES) {
                                        throw IOException("Not enough space for reversed audio")
                                    }
                                    val buffer = codec.getOutputBuffer(index) ?: throw IOException("Missing output buffer")
                                    buffer.position(info.offset)
                                    buffer.limit(info.offset + info.size)
                                    while (buffer.hasRemaining()) output.write(buffer)
                                }
                                outputEnded = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                                lastProgress = SystemClock.elapsedRealtime()
                            } finally {
                                codec.releaseOutputBuffer(index, false)
                            }
                        }
                    }
                }
            }
            currentCoroutineContext().ensureActive()
            return format ?: throw IOException("No audio decoded")
        } finally {
            try {
                if (started) runCatching { decoder?.stop() }
                decoder?.release()
            } finally {
                extractor.release()
            }
        }
    }

    private companion object {
        const val MAX_PCM_BYTES = 512L * 1024 * 1024
        // Both the decoded PCM and the reversed WAV must fit during preparation.
        const val MIN_FREE_BYTES = 8L * 1024 * 1024
    }
}
