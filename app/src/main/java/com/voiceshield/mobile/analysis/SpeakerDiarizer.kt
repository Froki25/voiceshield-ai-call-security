package com.voiceshield.mobile.analysis

import android.content.Context
import com.k2fsa.sherpa.onnx.FastClusteringConfig
import com.k2fsa.sherpa.onnx.OfflineSpeakerDiarization
import com.k2fsa.sherpa.onnx.OfflineSpeakerDiarizationConfig
import com.k2fsa.sherpa.onnx.OfflineSpeakerSegmentationModelConfig
import com.k2fsa.sherpa.onnx.OfflineSpeakerSegmentationPyannoteModelConfig
import com.k2fsa.sherpa.onnx.SpeakerEmbeddingExtractorConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class SpeakerSegment(
    val startSeconds: Float,
    val endSeconds: Float,
    val speakerIndex: Int,
    val confidence: Float,
) {
    val speakerLabel: String
        get() = "Speaker ${speakerIndex + 1}"
}

class SpeakerDiarizer(
    context: Context,
) {
    private val assetManager = context.applicationContext.assets

    suspend fun diarize(
        wavFile: File,
        expectedSpeakers: Int = 2,
    ): List<SpeakerSegment> = withContext(Dispatchers.Default) {
        require(wavFile.exists()) { "WAV file does not exist: ${wavFile.absolutePath}" }
        require(expectedSpeakers > 0) { "Expected speaker count must be greater than zero." }

        val samples = readPcm16MonoWav(wavFile)

        val config = OfflineSpeakerDiarizationConfig(
            segmentation = OfflineSpeakerSegmentationModelConfig(
                pyannote = OfflineSpeakerSegmentationPyannoteModelConfig(
                    model = "diarization/segmentation.onnx",
                    windowShiftRatio = 0.1f,
                ),
                numThreads = 2,
                debug = false,
                provider = "cpu",
            ),
            embedding = SpeakerEmbeddingExtractorConfig(
                model = "diarization/embedding.onnx",
                numThreads = 2,
                debug = false,
                provider = "cpu",
            ),
            clustering = FastClusteringConfig(
                numClusters = expectedSpeakers,
                threshold = 0.5f,
                computeConfidence = true,
            ),
            minDurationOn = 0.3f,
            minDurationOff = 0.5f,
        )

        val diarizer = OfflineSpeakerDiarization(assetManager, config)

        try {
            require(diarizer.sampleRate() == TARGET_SAMPLE_RATE) {
                "Diarization model expects ${diarizer.sampleRate()} Hz audio, but VoiceShield provides $TARGET_SAMPLE_RATE Hz."
            }

            diarizer.process(samples).map { segment ->
                SpeakerSegment(
                    startSeconds = segment.start,
                    endSeconds = segment.end,
                    speakerIndex = segment.speaker,
                    confidence = segment.confidence,
                )
            }
        } finally {
            diarizer.release()
        }
    }

    private fun readPcm16MonoWav(wavFile: File): FloatArray {
        RandomAccessFile(wavFile, "r").use { input ->
            require(input.length() >= 44L) { "WAV file is too small." }

            val riff = ByteArray(4)
            input.readFully(riff)
            require(String(riff, Charsets.US_ASCII) == "RIFF") { "Invalid WAV file: RIFF header missing." }

            input.skipBytes(4)

            val wave = ByteArray(4)
            input.readFully(wave)
            require(String(wave, Charsets.US_ASCII) == "WAVE") { "Invalid WAV file: WAVE header missing." }

            var audioFormat = -1
            var channels = -1
            var sampleRate = -1
            var bitsPerSample = -1
            var dataOffset = -1L
            var dataSize = -1

            while (input.filePointer + 8L <= input.length()) {
                val chunkIdBytes = ByteArray(4)
                input.readFully(chunkIdBytes)
                val chunkId = String(chunkIdBytes, Charsets.US_ASCII)
                val chunkSize = readIntLittleEndian(input)

                require(chunkSize >= 0) { "Invalid WAV chunk size." }

                val chunkStart = input.filePointer

                when (chunkId) {
                    "fmt " -> {
                        require(chunkSize >= 16) { "Invalid WAV fmt chunk." }
                        audioFormat = readShortLittleEndian(input)
                        channels = readShortLittleEndian(input)
                        sampleRate = readIntLittleEndian(input)
                        input.skipBytes(6)
                        bitsPerSample = readShortLittleEndian(input)
                    }

                    "data" -> {
                        dataOffset = input.filePointer
                        dataSize = chunkSize
                    }
                }

                var nextChunk = chunkStart + chunkSize
                if (chunkSize % 2 != 0) nextChunk += 1
                if (nextChunk > input.length()) break
                input.seek(nextChunk)

                if (audioFormat != -1 && dataOffset >= 0) break
            }

            require(audioFormat == 1) { "Diarization requires PCM WAV audio." }
            require(channels == 1) { "Diarization requires mono WAV audio." }
            require(sampleRate == TARGET_SAMPLE_RATE) { "Diarization requires 16 kHz WAV audio." }
            require(bitsPerSample == 16) { "Diarization requires signed 16-bit PCM WAV audio." }
            require(dataOffset >= 0 && dataSize > 0) { "WAV data chunk was not found." }

            val sampleCount = dataSize / 2
            val samples = FloatArray(sampleCount)

            input.seek(dataOffset)
            val buffer = ByteArray(dataSize)
            input.readFully(buffer)

            val pcm = ByteBuffer.wrap(buffer).order(ByteOrder.LITTLE_ENDIAN)

            for (index in 0 until sampleCount) {
                samples[index] = pcm.short.toFloat() / 32768.0f
            }

            return samples
        }
    }

    private fun readShortLittleEndian(input: RandomAccessFile): Int {
        val low = input.read() and 0xFF
        val high = input.read() and 0xFF
        return low or (high shl 8)
    }

    private fun readIntLittleEndian(input: RandomAccessFile): Int {
        val b0 = input.read() and 0xFF
        val b1 = input.read() and 0xFF
        val b2 = input.read() and 0xFF
        val b3 = input.read() and 0xFF
        return b0 or (b1 shl 8) or (b2 shl 16) or (b3 shl 24)
    }

    private companion object {
        const val TARGET_SAMPLE_RATE = 16_000
    }
}
