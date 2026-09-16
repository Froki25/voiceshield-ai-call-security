package com.voiceshield.mobile.capture

import android.net.Uri
import com.voiceshield.mobile.data.CaptureMethod
import java.io.File

data class CapturedAudio(
    val id: String,
    val displayName: String,
    val originalName: String,
    val localFile: File,
    val mimeType: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val capturedAtEpochMs: Long,
    val captureMethod: CaptureMethod,
)

/**
 * Boundary between the app and an audio source. A future approved OEM integration can
 * implement this interface without changing storage, analysis, or UI code.
 */
interface CaptureAdapter {
    val method: CaptureMethod

    suspend fun acquire(source: Uri): Result<CapturedAudio>
}
