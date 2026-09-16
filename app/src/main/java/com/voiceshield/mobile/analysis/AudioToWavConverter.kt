package com.voiceshield.mobile.analysis

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.io.RandomAccessFile
import java.nio.ByteOrder


class AudioToWavConverter {

    suspend fun convert(
        inputFile: File,
        cacheDirectory: File,
    ): File = withContext(Dispatchers.IO) {

        require(inputFile.exists()) {
            "Audio file does not exist: ${inputFile.absolutePath}"
        }

        cacheDirectory.mkdirs()

        val rawFile = File.createTempFile(
            "voiceshield_pcm_",
            ".raw",
            cacheDirectory,
        )

        val wavFile = File.createTempFile(
            "voiceshield_whisper_",
            ".wav",
            cacheDirectory,
        )

        try {

            val decodedFormat = decodeToPcm16(
                inputFile = inputFile,
                rawFile = rawFile,
            )

            writeWhisperWav(
                rawFile = rawFile,
                wavFile = wavFile,
                sourceSampleRate = decodedFormat.sampleRate,
                sourceChannels = decodedFormat.channelCount,
            )

            wavFile

        } catch (error: Throwable) {

            wavFile.delete()

            throw error

        } finally {

            rawFile.delete()
        }
    }


    private fun decodeToPcm16(
        inputFile: File,
        rawFile: File,
    ): DecodedAudioFormat {

        val extractor = MediaExtractor()

        var codec: MediaCodec? = null

        try {

            extractor.setDataSource(
                inputFile.absolutePath,
            )

            var audioTrackIndex = -1

            var inputFormat: MediaFormat? = null


            // ---------------------------------------------------------
            // Find the audio track inside the file
            // ---------------------------------------------------------

            for (index in 0 until extractor.trackCount) {

                val format =
                    extractor.getTrackFormat(index)

                val mime =
                    format.getString(
                        MediaFormat.KEY_MIME,
                    ).orEmpty()

                if (mime.startsWith("audio/")) {

                    audioTrackIndex = index

                    inputFormat = format

                    break
                }
            }


            require(
                audioTrackIndex >= 0 &&
                    inputFormat != null
            ) {
                "No audio track was found in this recording."
            }


            extractor.selectTrack(
                audioTrackIndex,
            )


            val format =
                requireNotNull(inputFormat)


            val mime =
                requireNotNull(
                    format.getString(
                        MediaFormat.KEY_MIME,
                    )
                ) {
                    "Audio format is missing its codec type."
                }


            // ---------------------------------------------------------
            // Create Android decoder
            // ---------------------------------------------------------

            codec =
                MediaCodec.createDecoderByType(
                    mime,
                )


            codec.configure(
                format,
                null,
                null,
                0,
            )


            codec.start()


            var outputSampleRate =
                format.getInteger(
                    MediaFormat.KEY_SAMPLE_RATE,
                )


            var outputChannelCount =
                format.getInteger(
                    MediaFormat.KEY_CHANNEL_COUNT,
                )


            var pcmEncoding =
                AudioFormat.ENCODING_PCM_16BIT


            var inputEnded = false

            var outputEnded = false


            val bufferInfo =
                MediaCodec.BufferInfo()


            // ---------------------------------------------------------
            // Decode compressed audio into raw PCM
            // ---------------------------------------------------------

            FileOutputStream(
                rawFile,
            ).buffered().use { output ->


                while (!outputEnded) {


                    // -------------------------------------------------
                    // Send compressed audio into decoder
                    // -------------------------------------------------

                    if (!inputEnded) {

                        val inputBufferIndex =
                            codec.dequeueInputBuffer(
                                TIMEOUT_US,
                            )


                        if (inputBufferIndex >= 0) {

                            val inputBuffer =
                                codec.getInputBuffer(
                                    inputBufferIndex,
                                )


                            requireNotNull(
                                inputBuffer,
                            ) {
                                "Decoder input buffer was unavailable."
                            }


                            inputBuffer.clear()


                            val sampleSize =
                                extractor.readSampleData(
                                    inputBuffer,
                                    0,
                                )


                            if (sampleSize < 0) {

                                codec.queueInputBuffer(
                                    inputBufferIndex,
                                    0,
                                    0,
                                    0L,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM,
                                )

                                inputEnded = true

                            } else {

                                val presentationTimeUs =
                                    extractor.sampleTime
                                        .coerceAtLeast(0L)


                                codec.queueInputBuffer(
                                    inputBufferIndex,
                                    0,
                                    sampleSize,
                                    presentationTimeUs,
                                    0,
                                )


                                extractor.advance()
                            }
                        }
                    }


                    // -------------------------------------------------
                    // Read decoded PCM from decoder
                    // -------------------------------------------------

                    val outputBufferIndex =
                        codec.dequeueOutputBuffer(
                            bufferInfo,
                            TIMEOUT_US,
                        )


                    when {

                        outputBufferIndex >= 0 -> {

                            val outputBuffer =
                                codec.getOutputBuffer(
                                    outputBufferIndex,
                                )


                            if (
                                outputBuffer != null &&
                                bufferInfo.size > 0
                            ) {

                                outputBuffer.position(
                                    bufferInfo.offset,
                                )


                                outputBuffer.limit(
                                    bufferInfo.offset +
                                        bufferInfo.size,
                                )


                                outputBuffer.order(
                                    ByteOrder.LITTLE_ENDIAN,
                                )


                                when (pcmEncoding) {

                                    // ---------------------------------
                                    // Standard 16-bit PCM
                                    // ---------------------------------

                                    AudioFormat.ENCODING_PCM_16BIT -> {

                                        val bytes =
                                            ByteArray(
                                                outputBuffer.remaining(),
                                            )


                                        outputBuffer.get(
                                            bytes,
                                        )


                                        output.write(
                                            bytes,
                                        )
                                    }


                                    // ---------------------------------
                                    // Some Android decoders return
                                    // floating-point PCM.
                                    // Convert it into 16-bit PCM.
                                    // ---------------------------------

                                    AudioFormat.ENCODING_PCM_FLOAT -> {

                                        while (
                                            outputBuffer.remaining() >= 4
                                        ) {

                                            val sample =
                                                outputBuffer.float
                                                    .coerceIn(
                                                        -1.0f,
                                                        1.0f,
                                                    )


                                            val pcm =
                                                (
                                                    sample *
                                                        Short.MAX_VALUE
                                                    )
                                                    .toInt()
                                                    .coerceIn(
                                                        Short.MIN_VALUE
                                                            .toInt(),
                                                        Short.MAX_VALUE
                                                            .toInt(),
                                                    )


                                            writeShortLittleEndian(
                                                output,
                                                pcm,
                                            )
                                        }
                                    }


                                    else -> {

                                        error(
                                            "Unsupported decoded PCM format: " +
                                                pcmEncoding,
                                        )
                                    }
                                }
                            }


                            codec.releaseOutputBuffer(
                                outputBufferIndex,
                                false,
                            )


                            if (
                                bufferInfo.flags and
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                            ) {

                                outputEnded = true
                            }
                        }


                        // -------------------------------------------------
                        // Decoder tells us its real output format
                        // -------------------------------------------------

                        outputBufferIndex ==
                            MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {


                            val outputFormat =
                                codec.outputFormat


                            outputSampleRate =
                                outputFormat.getInteger(
                                    MediaFormat.KEY_SAMPLE_RATE,
                                )


                            outputChannelCount =
                                outputFormat.getInteger(
                                    MediaFormat.KEY_CHANNEL_COUNT,
                                )


                            if (
                                outputFormat.containsKey(
                                    MediaFormat.KEY_PCM_ENCODING,
                                )
                            ) {

                                pcmEncoding =
                                    outputFormat.getInteger(
                                        MediaFormat.KEY_PCM_ENCODING,
                                    )
                            }
                        }
                    }
                }
            }


            return DecodedAudioFormat(
                sampleRate = outputSampleRate,
                channelCount = outputChannelCount,
            )


        } finally {

            runCatching {
                codec?.stop()
            }


            runCatching {
                codec?.release()
            }


            extractor.release()
        }
    }


    // =================================================================
    // Convert decoded audio to Whisper-compatible WAV:
    //
    // 16,000 Hz
    // Mono
    // Signed 16-bit PCM
    // =================================================================

    private fun writeWhisperWav(
        rawFile: File,
        wavFile: File,
        sourceSampleRate: Int,
        sourceChannels: Int,
    ) {

        require(sourceSampleRate > 0) {
            "Invalid audio sample rate."
        }


        require(sourceChannels > 0) {
            "Invalid audio channel count."
        }


        RandomAccessFile(
            wavFile,
            "rw",
        ).use { wav ->


            wav.setLength(0)


            // Temporary header.
            // We update the sizes after processing finishes.

            writeWavHeader(
                wav = wav,
                dataSize = 0L,
            )


            BufferedInputStream(
                FileInputStream(
                    rawFile,
                )
            ).use { input ->


                // 2 bytes per channel because decoded PCM is 16-bit.

                val frame =
                    ByteArray(
                        sourceChannels * 2,
                    )


                var phase = 0L

                var outputDataBytes = 0L


                while (
                    readCompleteFrame(
                        input,
                        frame,
                    )
                ) {


                    // -------------------------------------------------
                    // Convert stereo / multiple channels to mono
                    // -------------------------------------------------

                    var sampleSum = 0L


                    for (
                        channel in
                        0 until sourceChannels
                    ) {


                        val offset =
                            channel * 2


                        val low =
                            frame[offset]
                                .toInt() and 0xFF


                        val high =
                            frame[offset + 1]
                                .toInt()


                        val sample =
                            (
                                (high shl 8) or
                                    low
                                )
                                .toShort()
                                .toInt()


                        sampleSum += sample
                    }


                    val monoSample =
                        (
                            sampleSum /
                                sourceChannels
                            )
                            .toInt()
                            .coerceIn(
                                Short.MIN_VALUE
                                    .toInt(),
                                Short.MAX_VALUE
                                    .toInt(),
                            )


                    // -------------------------------------------------
                    // Resample to 16 kHz
                    //
                    // This uses a simple sample-rate conversion suitable
                    // for the first VoiceShield prototype.
                    // -------------------------------------------------

                    phase += TARGET_SAMPLE_RATE


                    while (
                        phase >= sourceSampleRate
                    ) {


                        writeShortLittleEndian(
                            wav,
                            monoSample,
                        )


                        outputDataBytes += 2


                        phase -= sourceSampleRate
                    }
                }


                // -----------------------------------------------------
                // Update WAV file size after writing audio
                // -----------------------------------------------------

                updateWavHeaderSizes(
                    wav = wav,
                    dataSize = outputDataBytes,
                )
            }
        }
    }


    // =================================================================
    // Read one full PCM audio frame
    // =================================================================

    private fun readCompleteFrame(
        input: InputStream,
        frame: ByteArray,
    ): Boolean {

        var offset = 0


        while (
            offset < frame.size
        ) {


            val count =
                input.read(
                    frame,
                    offset,
                    frame.size - offset,
                )


            if (count < 0) {

                return false
            }


            offset += count
        }


        return true
    }


    // =================================================================
    // WAV HEADER
    // =================================================================

    private fun writeWavHeader(
        wav: RandomAccessFile,
        dataSize: Long,
    ) {

        wav.writeBytes(
            "RIFF",
        )


        writeIntLittleEndian(
            wav,
            36L + dataSize,
        )


        wav.writeBytes(
            "WAVE",
        )


        wav.writeBytes(
            "fmt ",
        )


        // PCM format chunk size

        writeIntLittleEndian(
            wav,
            16,
        )


        // PCM format = 1

        writeShortLittleEndian(
            wav,
            1,
        )


        // Mono

        writeShortLittleEndian(
            wav,
            1,
        )


        // Sample rate

        writeIntLittleEndian(
            wav,
            TARGET_SAMPLE_RATE.toLong(),
        )


        // Byte rate:
        // 16000 samples × 2 bytes × 1 channel

        writeIntLittleEndian(
            wav,
            (
                TARGET_SAMPLE_RATE *
                    2
                ).toLong(),
        )


        // Block align

        writeShortLittleEndian(
            wav,
            2,
        )


        // Bits per sample

        writeShortLittleEndian(
            wav,
            16,
        )


        wav.writeBytes(
            "data",
        )


        writeIntLittleEndian(
            wav,
            dataSize,
        )
    }


    private fun updateWavHeaderSizes(
        wav: RandomAccessFile,
        dataSize: Long,
    ) {

        // RIFF chunk size

        wav.seek(
            4,
        )


        writeIntLittleEndian(
            wav,
            36L + dataSize,
        )


        // PCM data size

        wav.seek(
            40,
        )


        writeIntLittleEndian(
            wav,
            dataSize,
        )
    }


    // =================================================================
    // LITTLE-ENDIAN WRITERS
    // =================================================================

    /*
     * IMPORTANT:
     *
     * OutputStream is used here instead of FileOutputStream.
     *
     * FileOutputStream(...).buffered() returns BufferedOutputStream,
     * and BufferedOutputStream is also an OutputStream.
     *
     * This fixes the Kotlin compile error we encountered.
     */

    private fun writeShortLittleEndian(
        output: OutputStream,
        value: Int,
    ) {

        output.write(
            value and 0xFF,
        )


        output.write(
            (value shr 8) and 0xFF,
        )
    }


    private fun writeShortLittleEndian(
        output: RandomAccessFile,
        value: Int,
    ) {

        output.write(
            value and 0xFF,
        )


        output.write(
            (value shr 8) and 0xFF,
        )
    }


    private fun writeIntLittleEndian(
        output: RandomAccessFile,
        value: Long,
    ) {

        output.write(
            (
                value and
                    0xFF
                ).toInt(),
        )


        output.write(
            (
                (value shr 8) and
                    0xFF
                ).toInt(),
        )


        output.write(
            (
                (value shr 16) and
                    0xFF
                ).toInt(),
        )


        output.write(
            (
                (value shr 24) and
                    0xFF
                ).toInt(),
        )
    }


    // =================================================================
    // INTERNAL MODEL
    // =================================================================

    private data class DecodedAudioFormat(
        val sampleRate: Int,
        val channelCount: Int,
    )


    private companion object {

        // Whisper expects 16 kHz audio.

        const val TARGET_SAMPLE_RATE =
            16_000


        // MediaCodec polling timeout.

        const val TIMEOUT_US =
            10_000L
    }
}