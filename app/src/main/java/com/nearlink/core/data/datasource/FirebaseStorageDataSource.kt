package com.nearlink.core.data.datasource

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import timber.log.Timber
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseStorageDataSource @Inject constructor(
    private val storage: FirebaseStorage,
    @ApplicationContext private val context: Context
) {

    companion object {
        const val PATH_PROFILE_IMAGES = "profile_images"
        const val PATH_COVER_IMAGES = "cover_images"
        const val PATH_GALLERY = "gallery"
        const val MAX_IMAGE_DIMENSION = 1024
        const val COMPRESS_QUALITY = 80
        const val MAX_GALLERY_SIZE = 5
        private const val MAX_RETRIES = 3
        private const val RETRY_DELAY_MS = 2000L
    }

    suspend fun uploadProfileImage(uid: String, uri: Uri): Result<String> = performUpload(
        path = "$PATH_PROFILE_IMAGES/$uid/profile_${System.currentTimeMillis()}.jpg",
        uri = uri,
        uid = uid
    )

    suspend fun uploadCoverImage(uid: String, uri: Uri): Result<String> = performUpload(
        path = "$PATH_COVER_IMAGES/$uid/cover_${System.currentTimeMillis()}.jpg",
        uri = uri,
        uid = uid,
        maxDimension = 1920
    )

    suspend fun uploadGalleryImage(uid: String, uri: Uri, order: Int): Result<String> = performUpload(
        path = "$PATH_GALLERY/$uid/${UUID.randomUUID()}.jpg",
        uri = uri,
        uid = uid,
        customMetadata = mapOf("order" to order.toString())
    )

    private suspend fun performUpload(
        path: String,
        uri: Uri,
        uid: String,
        maxDimension: Int = MAX_IMAGE_DIMENSION,
        customMetadata: Map<String, String> = emptyMap()
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val compressedBytes = compressImage(uri, maxDimension) 
                ?: throw Exception("Failed to compress image")
            
            val tempFile = File(context.cacheDir, "upload_${UUID.randomUUID()}.jpg")
            tempFile.writeBytes(compressedBytes)
            val fileUri = Uri.fromFile(tempFile)

            val ref = storage.reference.child(path)
            val metadataBuilder = StorageMetadata.Builder()
                .setContentType("image/jpeg")
                .setCustomMetadata("uid", uid)
            
            customMetadata.forEach { (key, value) ->
                metadataBuilder.setCustomMetadata(key, value)
            }

            val metadata = metadataBuilder.build()

            var lastException: Exception? = null
            for (attempt in 1..MAX_RETRIES) {
                try {
                    Timber.d("Attempting upload to $path (Attempt $attempt)")
                    ref.putFile(fileUri, metadata).await()
                    val downloadUrl = ref.downloadUrl.await().toString()
                    tempFile.delete() // Clean up
                    return@runCatching downloadUrl
                } catch (e: Exception) {
                    lastException = e
                    Timber.w(e, "Upload attempt $attempt failed for $path")
                    if (attempt < MAX_RETRIES) {
                        delay(RETRY_DELAY_MS * attempt)
                    }
                }
            }
            
            tempFile.delete() // Clean up on failure too
            throw lastException ?: Exception("Upload failed after $MAX_RETRIES attempts")
        }
    }

    suspend fun deleteImage(imageUrl: String): Result<Unit> = runCatching {
        val ref = storage.getReferenceFromUrl(imageUrl)
        ref.delete().await()
    }

    private fun compressImage(uri: Uri, maxDimension: Int = MAX_IMAGE_DIMENSION): ByteArray? {
        return try {
            val inputStream: InputStream = context.contentResolver.openInputStream(uri) ?: return null
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            
            val headerStream = context.contentResolver.openInputStream(uri)
            BitmapFactory.decodeStream(headerStream, null, options)
            headerStream?.close()

            var inSampleSize = 1
            if (options.outHeight > maxDimension || options.outWidth > maxDimension) {
                val halfHeight = options.outHeight / 2
                val halfWidth = options.outWidth / 2
                while (halfHeight / inSampleSize >= maxDimension && halfWidth / inSampleSize >= maxDimension) {
                    inSampleSize *= 2
                }
            }

            val decodeOptions = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
            }
            
            val originalBitmap = BitmapFactory.decodeStream(inputStream, null, decodeOptions) ?: return null
            inputStream.close()

            val width = originalBitmap.width
            val height = originalBitmap.height
            val scaleFactor = if (width > height) {
                if (width > maxDimension) maxDimension.toFloat() / width else 1f
            } else {
                if (height > maxDimension) maxDimension.toFloat() / height else 1f
            }

            val scaledBitmap = if (scaleFactor < 1f) {
                Bitmap.createScaledBitmap(
                    originalBitmap,
                    (width * scaleFactor).toInt(),
                    (height * scaleFactor).toInt(),
                    true
                )
            } else {
                originalBitmap
            }

            val outputStream = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, COMPRESS_QUALITY, outputStream)
            val result = outputStream.toByteArray()
            
            if (scaledBitmap != originalBitmap) {
                scaledBitmap.recycle()
            }
            originalBitmap.recycle()
            
            result
        } catch (e: Exception) {
            Timber.e(e, "Error compressing image")
            null
        }
    }
}
