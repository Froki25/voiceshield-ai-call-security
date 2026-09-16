package com.voiceshield.mobile.analysis

import android.content.Context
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
    private val appContext = context.applicationContext

    suspend fun transcribe(audioFile: File): TranscriptionResult =
        withContext(Dispatchers.Default) {

            require(audioFile.exists()) {
                "Audio file does not exist: ${audioFile.absolutePath}"
            }

            val model = Whisper.loadModelFromAsset(
                appContext,
                "models/ggml-base.bin",
            )

            try {
                val result = Whisper.transcribe(
                    model = model,
                    audioPath = audioFile.absolutePath,
                    config = WhisperConfig(),
                )

                val segments = result.segments.map { segment ->
                    TranscriptSegment(
                        startSec = segment.startMs / 1000.0,
                        endSec = segment.endMs / 1000.0,
                        text = segment.text.trim(),
                    )
                }.filter { it.text.isNotBlank() }

                TranscriptionResult(
                    transcript = result.text.trim(),
                    segments = segments,
                )
            } finally {
                Whisper.releaseModel(model)
            }
        }
}