/**
 * Header: Uploads item photos directly to Cloudinary via an unsigned upload preset, sniffing magic bytes to set a correct Content-Type.
 * Owns the OkHttp client plus the Cloudinary cloud name/upload preset constants; returns the hosted secure URL for each upload.
 * Used by AddItemViewModel to upload newly-selected photos before writing an Item's photoUrls to Firestore.
 */

package com.example.lostandfound.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * Cloud name for the Cloudinary account. Set this once the account's cloud name is known —
 * see Cloudinary dashboard home page ("Cloud name" field near the top).
 */
private const val CLOUDINARY_CLOUD_NAME = "zo5rujz8"

/** Must match an UNSIGNED upload preset created in Cloudinary: Settings > Upload > Upload presets. */
private const val CLOUDINARY_UPLOAD_PRESET = "lostandfound_uploads"

/**
 * Uploads photos straight to Cloudinary using an unsigned upload preset, so no API key/secret
 * ever needs to live in the client. Returns the hosted (secure) URL for each upload.
 */
class CloudinaryUploader(private val context: Context) {

    private val client = OkHttpClient()

    suspend fun upload(imageUri: Uri): String = withContext(Dispatchers.IO) {
        val bytes = context.contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
            ?: error("Could not read the selected photo")

        // ContentResolver.getType() reports "image/*" (a wildcard, not a real Content-Type)
        // for some picker-provided URIs, which Cloudinary rejects as an invalid image file.
        // Sniffing the file's own magic bytes is reliable regardless of what the provider reports.
        val (mimeType, extension) = sniffImageType(bytes)

        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                "file",
                "photo.$extension",
                bytes.toRequestBody(mimeType.toMediaTypeOrNull())
            )
            .addFormDataPart("upload_preset", CLOUDINARY_UPLOAD_PRESET)
            .build()

        val request = Request.Builder()
            .url("https://api.cloudinary.com/v1_1/$CLOUDINARY_CLOUD_NAME/image/upload")
            .post(requestBody)
            .build()

        client.newCall(request).execute().use { response ->
            val bodyString = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                error("Photo upload failed (${response.code}): $bodyString")
            }
            JSONObject(bodyString).getString("secure_url")
        }
    }

    /** Returns (mimeType, fileExtension) by inspecting the file's magic bytes, defaulting to JPEG. */
    private fun sniffImageType(bytes: ByteArray): Pair<String, String> = when {
        bytes.size >= 8 &&
            bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte() ->
            "image/png" to "png"

        bytes.size >= 3 &&
            bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte() ->
            "image/jpeg" to "jpg"

        bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() &&
            bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte() ->
            "image/webp" to "webp"

        else -> "image/jpeg" to "jpg"
    }
}
