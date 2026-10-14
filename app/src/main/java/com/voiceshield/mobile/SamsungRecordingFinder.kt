package com.voiceshield.mobile

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore

data class SamsungCallRecording(
    val uri: Uri,
    val displayName: String,
    val relativePath: String,
    val dateAddedSeconds: Long,
)

class SamsungRecordingFinder(
    context: Context,
) {

    private val appContext =
        context.applicationContext

    fun findNewestCallRecording():
        SamsungCallRecording? {

        val resolver =
            appContext.contentResolver

        val collection =
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI

        val projection =
            arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.DISPLAY_NAME,
                MediaStore.Audio.Media.RELATIVE_PATH,
                MediaStore.Audio.Media.DATE_ADDED,
            )

        val selection =
            "${MediaStore.Audio.Media.RELATIVE_PATH} LIKE ?"

        val selectionArgs =
            arrayOf(
                "%Recordings/Call%",
            )

        val sortOrder =
            "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        resolver.query(
            collection,
            projection,
            selection,
            selectionArgs,
            sortOrder,
        )?.use { cursor ->

            if (!cursor.moveToFirst()) {
                return null
            }

            val id =
                cursor.getLong(
                    cursor.getColumnIndexOrThrow(
                        MediaStore.Audio.Media._ID
                    )
                )

            val name =
                cursor.getString(
                    cursor.getColumnIndexOrThrow(
                        MediaStore.Audio.Media.DISPLAY_NAME
                    )
                )

            val relativePath =
                cursor.getString(
                    cursor.getColumnIndexOrThrow(
                        MediaStore.Audio.Media.RELATIVE_PATH
                    )
                ) ?: ""

            val dateAdded =
                cursor.getLong(
                    cursor.getColumnIndexOrThrow(
                        MediaStore.Audio.Media.DATE_ADDED
                    )
                )

            val uri =
                ContentUris.withAppendedId(
                    collection,
                    id,
                )

            return SamsungCallRecording(
                uri = uri,
                displayName = name,
                relativePath = relativePath,
                dateAddedSeconds = dateAdded,
            )
        }

        return null
    }
}