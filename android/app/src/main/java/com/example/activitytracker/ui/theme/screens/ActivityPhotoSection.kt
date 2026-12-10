package com.example.activitytracker.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.activitytracker.model.Activity
import com.example.activitytracker.services.PhotoStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ActivityPhotoSection(
    activity: Activity,
    enabled: Boolean,
    onUpload: (File) -> Unit,
    onLoadPhoto: suspend (Activity) -> File?
) {

    val context = LocalContext.current

    val storage = remember(context) {
        PhotoStorage(context)
    }

    var capturedPath by rememberSaveable(activity.id) {
        mutableStateOf<String?>(null)
    }

    var pendingPath by rememberSaveable(activity.id) {
        mutableStateOf<String?>(null)
    }

    var bitmap by remember(activity.id) {
        mutableStateOf<Bitmap?>(null)
    }

    var photoError by remember(activity.id) {
        mutableStateOf<String?>(null)
    }

    val cameraLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.TakePicture()
        ) { success ->

            val path = pendingPath
            pendingPath = null

            if (path != null) {

                val file = File(path)

                if (success && file.length() > 0) {

                    capturedPath?.let {
                        File(it).delete()
                    }

                    capturedPath = path
                    photoError = null

                } else {
                    file.delete()
                }
            }
        }

    LaunchedEffect(
        activity.id,
        activity.photo,
        capturedPath
    ) {
        try {

            photoError = null

            val file = capturedPath?.let {
                File(it)
            } ?: onLoadPhoto(activity)

            bitmap = withContext(Dispatchers.IO) {

                file?.let {

                    val options =
                        BitmapFactory.Options().apply {
                            inJustDecodeBounds = true
                        }

                    BitmapFactory.decodeFile(
                        it.absolutePath,
                        options
                    )

                    var sampleSize = 1

                    while (
                        options.outWidth / sampleSize > 1600 ||
                        options.outHeight / sampleSize > 1600
                    ) {
                        sampleSize *= 2
                    }

                    options.inJustDecodeBounds = false
                    options.inSampleSize = sampleSize

                    BitmapFactory.decodeFile(
                        it.absolutePath,
                        options
                    )
                }
            }

        } catch (e: CancellationException) {
            throw e

        } catch (e: Exception) {
            bitmap = null
            photoError = e.message ?: "Photo unavailable"
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {

        Text(
            text = "Activity Photo",
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(modifier = Modifier.height(12.dp))

        val currentBitmap = bitmap

        if (currentBitmap != null) {

            Image(
                bitmap = currentBitmap.asImageBitmap(),
                contentDescription = "Activity photo",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                contentScale = ContentScale.Fit
            )

        } else {
            Text("No photo available")
        }

        photoError?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
            onClick = {

                try {
                    val file = storage.createPhotoFile()

                    pendingPath = file.absolutePath

                    cameraLauncher.launch(
                        storage.getUri(file)
                    )

                } catch (e: Exception) {

                    pendingPath?.let {
                        File(it).delete()
                    }

                    pendingPath = null

                    photoError =
                        e.message ?: "Camera unavailable"
                }
            }
        ) {
            Text("Take photo")
        }

        val path = capturedPath

        if (path != null) {

            Button(
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    onUpload(File(path))
                }
            ) {
                Text("Upload photo")
            }
        }
    }
}