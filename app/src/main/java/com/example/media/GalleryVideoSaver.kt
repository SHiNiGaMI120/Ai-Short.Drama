package com.example.media

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private const val TAG = "GalleryVideoSaver"

data class GalleryExportResult(
    val uri: Uri,
    val displayName: String,
    val locationLabel: String
)

/**
 * Exports assembled 9:16 MP4 files directly to the user's Android Gallery (Movies/ShortCraft)
 * using zero-permission MediaStore APIs on Android 10+ (Google Play Policy compliant).
 */
object GalleryVideoSaver {

    suspend fun saveVideoToGallery(
        context: Context,
        mp4File: File,
        videoTitle: String
    ): Result<GalleryExportResult> = withContext(Dispatchers.IO) {
        try {
            if (!mp4File.exists() || mp4File.length() == 0L) {
                return@withContext Result.failure(IllegalStateException("Rendered MP4 file is missing or empty."))
            }

            val safeStem = videoTitle
                .replace(Regex("[^a-zA-Z0-9\\u0600-\\u06FF_\\-]"), "_")
                .replace(Regex("_+"), "_")
                .trim('_')
                .take(40)
                .ifBlank { "ShortCraft_9x16" }
            val timestamp = System.currentTimeMillis() / 1000L
            val displayName = "${safeStem}_${timestamp}.mp4"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val relativePath = "${Environment.DIRECTORY_MOVIES}/ShortCraft"
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, relativePath)
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }

                val resolver = context.contentResolver
                val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val insertedUri = resolver.insert(collection, values)
                    ?: return@withContext Result.failure(IllegalStateException("Could not create MediaStore gallery entry."))

                try {
                    resolver.openOutputStream(insertedUri)?.use { output ->
                        mp4File.inputStream().use { input ->
                            input.copyTo(output)
                        }
                    } ?: throw IllegalStateException("Could not open gallery output stream.")

                    val finishValues = ContentValues().apply {
                        put(MediaStore.Video.Media.IS_PENDING, 0)
                    }
                    resolver.update(insertedUri, finishValues, null, null)

                    Result.success(
                        GalleryExportResult(
                            uri = insertedUri,
                            displayName = displayName,
                            locationLabel = "$relativePath/$displayName"
                        )
                    )
                } catch (writeErr: Exception) {
                    runCatching { resolver.delete(insertedUri, null, null) }
                    throw writeErr
                }
            } else {
                // Legacy API 24-28 fallback without requesting broad storage permissions
                val targetDir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
                    ?.let { File(it, "ShortCraft").apply { mkdirs() } }
                    ?: File(context.filesDir, "ShortCraft").apply { mkdirs() }
                val destFile = File(targetDir, displayName)
                mp4File.copyTo(destFile, overwrite = true)

                MediaScannerConnection.scanFile(
                    context.applicationContext,
                    arrayOf(destFile.absolutePath),
                    arrayOf("video/mp4"),
                    null
                )
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    destFile
                )
                Result.success(
                    GalleryExportResult(
                        uri = uri,
                        displayName = displayName,
                        locationLabel = "Movies/ShortCraft/$displayName"
                    )
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to export MP4 to gallery", e)
            Result.failure(e)
        }
    }
}
