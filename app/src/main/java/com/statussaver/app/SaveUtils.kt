package com.statussaver.app

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.FileOutputStream

object SaveUtils {

    fun saveStatus(context: Context, sourceUri: Uri, displayName: String, isVideo: Boolean): Uri? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveViaMediaStore(context, sourceUri, displayName, isVideo)
            } else {
                saveViaLegacyFile(context, sourceUri, displayName, isVideo)
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun saveViaMediaStore(context: Context, sourceUri: Uri, displayName: String, isVideo: Boolean): Uri? {
        val resolver = context.contentResolver
        val collection = if (isVideo) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val relativeDir = if (isVideo) "Movies/StatusSaver" else "Pictures/StatusSaver"
        val mimeType = resolver.getType(sourceUri) ?: if (isVideo) "video/mp4" else "image/jpeg"

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativeDir)
        }

        val destUri = resolver.insert(collection, values) ?: return null
        resolver.openOutputStream(destUri)?.use { out ->
            resolver.openInputStream(sourceUri)?.use { input ->
                input.copyTo(out)
            }
        }
        return destUri
    }

    private fun saveViaLegacyFile(context: Context, sourceUri: Uri, displayName: String, isVideo: Boolean): Uri? {
        val baseDir = Environment.getExternalStoragePublicDirectory(
            if (isVideo) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_PICTURES
        )
        val targetDir = File(baseDir, "StatusSaver").apply { if (!exists()) mkdirs() }
        val targetFile = File(targetDir, displayName)

        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            FileOutputStream(targetFile).use { output ->
                input.copyTo(output)
            }
        }

        android.media.MediaScannerConnection.scanFile(
            context, arrayOf(targetFile.absolutePath), null, null
        )
        return Uri.fromFile(targetFile)
    }
}
