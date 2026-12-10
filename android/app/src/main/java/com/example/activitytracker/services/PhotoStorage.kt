package com.example.activitytracker.services

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class PhotoStorage(private val context: Context) {

    private val directory: File
        get() = File(context.filesDir, "photos").apply {
            mkdirs()
        }

    fun createPhotoFile(): File {
        return File.createTempFile(
            "capture_",
            ".jpg",
            directory
        )
    }

    fun getUri(file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun getCachedPhoto(filename: String): File {
        return File(
            directory,
            File(filename).name
        )
    }

    suspend fun prepareForUpload(
        file: File
    ): File = withContext(Dispatchers.IO) {

        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }

        BitmapFactory.decodeFile(
            file.absolutePath,
            options
        )

        var sampleSize = 1

        while (
            options.outWidth / sampleSize > 2048 ||
            options.outHeight / sampleSize > 2048
        ) {
            sampleSize *= 2
        }

        options.inJustDecodeBounds = false
        options.inSampleSize = sampleSize

        val bitmap = BitmapFactory.decodeFile(
            file.absolutePath,
            options
        ) ?: error("Unable to decode photo")

        val output = createPhotoFile()

        try {
            output.outputStream().use { stream ->
                check(
                    bitmap.compress(
                        Bitmap.CompressFormat.JPEG,
                        85,
                        stream
                    )
                ) {
                    "Unable to compress photo"
                }
            }

            check(output.length() <= 5L * 1024 * 1024) {
                "Photo exceeds server limit of 5 MB"
            }

            output

        } catch (e: Exception) {
            output.delete()
            throw e

        } finally {
            bitmap.recycle()
        }
    }
}