package com.voiceshield.mobile.capture

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import com.voiceshield.mobile.data.CaptureMethod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class ContentUriCaptureAdapter(
    context: Context,
    override val method: CaptureMethod,
) : CaptureAdapter {
    private val appContext = context.applicationContext

    override suspend fun acquire(source: Uri): Result<CapturedAudio> =
        withContext(Dispatchers.IO) {
            runCatching { copyIntoPrivateStorage(source) }
        }

    private fun copyIntoPrivateStorage(source: Uri): CapturedAudio {
        val resolver = appContext.contentResolver
        val metadata = queryMetadata(source)
        val mimeType = resolver.getType(source) ?: mimeFromName(metadata.name) ?: "audio/*"
        require(isSupportedAudio(mimeType, metadata.name)) {
            "Please select an audio recording (M4A, MP3, WAV, OGG, or AMR)."
        }
        if (metadata.size != null) {
            require(metadata.size <= MAX_AUDIO_BYTES) { "The recording is larger than 500 MB." }
        }

        val id = UUID.randomUUID().toString()
        val extension = safeExtension(metadata.name, mimeType)
        val callsDirectory = File(appContext.filesDir, "calls").apply { mkdirs() }
        val destination = File(callsDirectory, "$id.$extension")

        try {
            resolver.openInputStream(source).use { input ->
                requireNotNull(input) { "The selected recording could not be opened." }
                FileOutputStream(destination).use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var total = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= MAX_AUDIO_BYTES) { "The recording is larger than 500 MB." }
                        output.write(buffer, 0, count)
                    }
                }
            }

            val duration = readDuration(destination)
            val friendlyName = metadata.name.substringBeforeLast('.').ifBlank { "Imported call" }
            return CapturedAudio(
                id = id,
                displayName = friendlyName,
                originalName = metadata.name,
                localFile = destination,
                mimeType = mimeType,
                sizeBytes = destination.length(),
                durationMs = duration,
                capturedAtEpochMs = System.currentTimeMillis(),
                captureMethod = method,
            )
        } catch (error: Throwable) {
            destination.delete()
            throw error
        }
    }

    private fun queryMetadata(uri: Uri): SourceMetadata {
        var name = "recording"
        var size: Long? = null
        appContext.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIndex >= 0 && !cursor.isNull(nameIndex)) name = cursor.getString(nameIndex)
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) size = cursor.getLong(sizeIndex)
            }
        }
        return SourceMetadata(sanitizeName(name), size)
    }

    private fun readDuration(file: File): Long = runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } finally {
            retriever.release()
        }
    }.getOrDefault(0L)

    private fun sanitizeName(name: String): String = name
        .substringAfterLast('/')
        .substringAfterLast('\\')
        .replace(Regex("[^A-Za-z0-9._ ()-]"), "_")
        .take(120)
        .ifBlank { "recording" }

    private fun safeExtension(name: String, mimeType: String): String {
        val fromName = name.substringAfterLast('.', "").lowercase()
        if (fromName in SUPPORTED_EXTENSIONS) return fromName
        return MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
            ?.takeIf { it in SUPPORTED_EXTENSIONS }
            ?: "m4a"
    }

    private fun mimeFromName(name: String): String? {
        val extension = name.substringAfterLast('.', "").lowercase()
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension)
    }

    private fun isSupportedAudio(mimeType: String, name: String): Boolean =
        mimeType.startsWith("audio/") || name.substringAfterLast('.', "").lowercase() in SUPPORTED_EXTENSIONS

    private data class SourceMetadata(val name: String, val size: Long?)

    private companion object {
        const val MAX_AUDIO_BYTES = 500L * 1024L * 1024L
        val SUPPORTED_EXTENSIONS = setOf("m4a", "mp3", "wav", "ogg", "amr", "aac", "3gp", "opus")
    }
}
