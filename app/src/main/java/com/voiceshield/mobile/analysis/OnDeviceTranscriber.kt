package com.voiceshield.mobile.analysis

import android.content.Context
import android.os.SystemClock
import android.util.Log
import dev.ffmpegkit.whisper.Whisper
import dev.ffmpegkit.whisper.WhisperConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class TranscriptSegment(
    val startSec: Double,
    val endSec: Double,
    val text: String,
)

data class TranscriptionResult(
    val transcript: String,
    val segments: List<TranscriptSegment>,
)

class OnDeviceTranscriber(
    context: Context,
) {

    private val appContext =
        context.applicationContext

    suspend fun transcribe(
        audioFile: File,
    ): TranscriptionResult =
        withContext(Dispatchers.Default) {

            require(audioFile.exists()) {
                "Audio file does not exist: ${audioFile.absolutePath}"
            }

            val totalStarted =
                SystemClock.elapsedRealtime()

            Log.d(
                "VoiceShieldWhisper",
                "Starting transcription: ${audioFile.name}"
            )

            // =========================================================
            // LOAD MULTILINGUAL WHISPER MODEL
            // =========================================================

            val modelLoadStarted =
                SystemClock.elapsedRealtime()

            val model =
                Whisper.loadModelFromAsset(
                    appContext,
                    "models/ggml-base.bin",
                )

            Log.d(
                "VoiceShieldWhisper",
                "Model loaded in ${
                    SystemClock.elapsedRealtime() - modelLoadStarted
                } ms"
            )

            try {

                // =====================================================
                // MULTILINGUAL CONFIGURATION
                //
                // "auto" lets Whisper detect English, Thai, etc.
                // translate=false keeps the original spoken language.
                //
                // 4 threads gives Whisper several CPU threads instead
                // of relying on an unknown/default configuration.
                // =====================================================

                val whisperConfig =
                    WhisperConfig(
                        language = "auto",
                        translate = false,
                        threads = 4,
                    )

                // =====================================================
                // TRANSCRIBE
                // =====================================================

                val transcriptionStarted =
                    SystemClock.elapsedRealtime()

                val result =
                    Whisper.transcribe(
                        model = model,
                        audioPath = audioFile.absolutePath,
                        config = whisperConfig,
                    )

                val transcriptionMs =
                    SystemClock.elapsedRealtime() -
                        transcriptionStarted

                Log.d(
                    "VoiceShieldWhisper",
                    "Whisper inference finished in $transcriptionMs ms"
                )

                // =====================================================
                // CONVERT SEGMENTS
                // =====================================================

                val segments =
                    result.segments
                        .map { segment ->

                            TranscriptSegment(
                                startSec =
                                    segment.startMs / 1000.0,

                                endSec =
                                    segment.endMs / 1000.0,

                                text =
                                    segment.text.trim(),
                            )
                        }
                        .filter {
                            it.text.isNotBlank()
                        }

                val totalMs =
                    SystemClock.elapsedRealtime() -
                        totalStarted

                Log.d(
                    "VoiceShieldWhisper",
                    "Total Whisper time: $totalMs ms"
                )

                Log.d(
                    "VoiceShieldWhisper",
                    "Transcript: ${result.text.trim()}"
                )

                TranscriptionResult(
                    transcript =
                        result.text.trim(),

                    segments =
                        segments,
                )

            } finally {

                Whisper.releaseModel(model)

                Log.d(
                    "VoiceShieldWhisper",
                    "Whisper model released"
                )
            }
        }
}
