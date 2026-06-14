package com.nearlink.core.utils

import android.content.Context
import android.graphics.*
import android.graphics.drawable.BitmapDrawable
import androidx.core.content.ContextCompat
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.transform.CircleCropTransformation
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.nearlink.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object BitmapUtils {

    suspend fun getUserMarkerIcon(
        context: Context,
        imageUrl: String?,
        isOnline: Boolean
    ): BitmapDescriptor = withContext(Dispatchers.IO) {
        val size = 120
        val padding = 10
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Draw Background Circle (Stroke)
        val paint = Paint().apply {
            color = if (isOnline) Color.parseColor("#00E676") else Color.parseColor("#888899")
            isAntiAlias = true
            style = Paint.Style.FILL
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)

        // Draw White Inner Circle
        paint.color = Color.WHITE
        canvas.drawCircle(size / 2f, size / 2f, (size / 2f) - 4, paint)

        // Draw Profile Image
        val imageBitmap = if (!imageUrl.isNullOrBlank()) {
            val loader = ImageLoader(context)
            val request = ImageRequest.Builder(context)
                .data(imageUrl)
                .transformations(CircleCropTransformation())
                .allowHardware(false)
                .build()
            val result = loader.execute(request)
            if (result is SuccessResult) {
                (result.drawable as BitmapDrawable).bitmap
            } else {
                null
            }
        } else {
            null
        }

        if (imageBitmap != null) {
            val rect = Rect(0, 0, imageBitmap.width, imageBitmap.height)
            val destRect = Rect(padding, padding, size - padding, size - padding)
            canvas.drawBitmap(imageBitmap, rect, destRect, Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            // Draw Placeholder
            paint.color = Color.LTGRAY
            canvas.drawCircle(size / 2f, size / 2f, (size / 2f) - padding, paint)
        }

        BitmapDescriptorFactory.fromBitmap(bitmap)
    }
}
