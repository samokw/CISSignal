/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.whisper

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import androidx.annotation.RequiresApi
import androidx.annotation.WorkerThread
import org.signal.core.util.logging.Log
import org.thoughtcrime.securesms.media.DecryptableUriMediaInput
import java.io.IOException
import java.nio.ByteOrder

/**
 * Converts audio files (AAC, etc.) to PCM float samples suitable for Whisper.
 * Based on Signal's AudioWaveFormGenerator pattern.
 */
@RequiresApi(api = 23)
class AudioToWavConverter(private val context: Context) {

    companion object {
        private val TAG = Log.tag(AudioToWavConverter::class.java)
        private const val TARGET_SAMPLE_RATE = 16000 // Whisper requires 16kHz
        private const val TIMEOUT_US = 5000L
    }

    /**
     * Converts audio at the given URI to a FloatArray of PCM samples.
     * The output is mono, 16kHz, normalized to [-1.0, 1.0] range.
     *
     * @param uri The URI of the audio file (handles Signal's encrypted attachments)
     * @return FloatArray of audio samples suitable for Whisper
     * @throws IOException if the audio cannot be decoded
     */
    @WorkerThread
    @Throws(IOException::class)
    fun convert(uri: Uri): FloatArray {
        DecryptableUriMediaInput.createForUri(context, uri).use { dataSource ->
            val extractor = dataSource.createExtractor()

            if (extractor.trackCount == 0) {
                throw IOException("No audio track found")
            }

            val format = extractor.getTrackFormat(0)
            val mime = format.getString(MediaFormat.KEY_MIME)
                ?: throw IOException("Unknown MIME type")

            if (!mime.startsWith("audio/")) {
                throw IOException("Not an audio file: $mime")
            }

            val sourceSampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            val channelCount = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)

            Log.d(TAG, "Source: $mime, ${sourceSampleRate}Hz, $channelCount channels")

            val codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()
            extractor.selectTrack(0)

            val pcmSamples = mutableListOf<Short>()

            try {
                decodeSamples(extractor, codec, pcmSamples)
            } finally {
                codec.stop()
                codec.release()
                extractor.release()
            }

            // Convert to mono if stereo
            val monoSamples = if (channelCount > 1) {
                convertToMono(pcmSamples, channelCount)
            } else {
                pcmSamples
            }

            // Resample to 16kHz if needed
            val resampledSamples = if (sourceSampleRate != TARGET_SAMPLE_RATE) {
                resample(monoSamples, sourceSampleRate, TARGET_SAMPLE_RATE)
            } else {
                monoSamples
            }

            // Convert to normalized float array
            return normalizeToFloat(resampledSamples)
        }
    }

    private fun decodeSamples(
        extractor: MediaExtractor,
        codec: MediaCodec,
        output: MutableList<Short>
    ) {
        val bufferInfo = MediaCodec.BufferInfo()
        var sawInputEOS = false
        var sawOutputEOS = false
        var noOutputCounter = 0

        while (!sawOutputEOS && noOutputCounter < 50) {
            noOutputCounter++

            // Feed input
            if (!sawInputEOS) {
                val inputBufferIndex = codec.dequeueInputBuffer(TIMEOUT_US)
                if (inputBufferIndex >= 0) {
                    val inputBuffer = codec.getInputBuffer(inputBufferIndex)!!
                    val sampleSize = extractor.readSampleData(inputBuffer, 0)

                    if (sampleSize < 0) {
                        codec.queueInputBuffer(
                            inputBufferIndex, 0, 0, 0,
                            MediaCodec.BUFFER_FLAG_END_OF_STREAM
                        )
                        sawInputEOS = true
                    } else {
                        codec.queueInputBuffer(
                            inputBufferIndex, 0, sampleSize,
                            extractor.sampleTime, 0
                        )
                        sawInputEOS = !extractor.advance()
                    }
                }
            }

            // Read output
            var outputBufferIndex: Int
            do {
                outputBufferIndex = codec.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                if (outputBufferIndex >= 0) {
                    if (bufferInfo.size > 0) {
                        noOutputCounter = 0
                        val outputBuffer = codec.getOutputBuffer(outputBufferIndex)!!
                        outputBuffer.order(ByteOrder.LITTLE_ENDIAN)

                        // Read 16-bit PCM samples
                        val shortBuffer = outputBuffer.asShortBuffer()
                        val samples = ShortArray(shortBuffer.remaining())
                        shortBuffer.get(samples)
                        output.addAll(samples.toList())
                    }

                    codec.releaseOutputBuffer(outputBufferIndex, false)

                    if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                        sawOutputEOS = true
                    }
                }
            } while (outputBufferIndex >= 0)
        }
    }

    private fun convertToMono(samples: List<Short>, channelCount: Int): List<Short> {
        val monoSamples = mutableListOf<Short>()
        for (i in samples.indices step channelCount) {
            var sum = 0
            for (c in 0 until channelCount) {
                if (i + c < samples.size) {
                    sum += samples[i + c]
                }
            }
            monoSamples.add((sum / channelCount).toShort())
        }
        return monoSamples
    }

    private fun resample(samples: List<Short>, sourceSampleRate: Int, targetSampleRate: Int): List<Short> {
        if (sourceSampleRate == targetSampleRate) return samples

        val ratio = sourceSampleRate.toDouble() / targetSampleRate
        val outputLength = (samples.size / ratio).toInt()
        val resampled = mutableListOf<Short>()

        for (i in 0 until outputLength) {
            val sourceIndex = (i * ratio).toInt()
            if (sourceIndex < samples.size) {
                resampled.add(samples[sourceIndex])
            }
        }

        return resampled
    }

    private fun normalizeToFloat(samples: List<Short>): FloatArray {
        return FloatArray(samples.size) { i ->
            samples[i].toFloat() / Short.MAX_VALUE
        }
    }
}