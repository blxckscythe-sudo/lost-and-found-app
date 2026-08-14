package com.example.lostandfound.util

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * Creates a fresh, empty file under cache/camera_photos and returns a content:// [Uri] for it
 * via [FileProvider], suitable as the destination for an ActivityResultContracts.TakePicture
 * camera intent.
 */
fun createCameraPhotoUri(context: Context): Uri {
    val directory = File(context.cacheDir, "camera_photos").apply { mkdirs() }
    val file = File(directory, "photo_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}
