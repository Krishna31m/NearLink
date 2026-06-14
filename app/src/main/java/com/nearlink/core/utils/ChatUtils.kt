package com.nearlink.core.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

object ChatUtils {

    fun formatTimestamp(timestamp: Long): String {
        val now = System.currentTimeMillis()
        val diff = now - timestamp
        val date = Date(timestamp)

        return when {
            diff < 60_000 -> "now"
            diff < 3600_000 -> "${diff / 60_000}m"
            diff < 86_400_000 -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
            diff < 604_800_000 -> SimpleDateFormat("EEE", Locale.getDefault()).format(date)
            else -> SimpleDateFormat("dd/MM/yy", Locale.getDefault()).format(date)
        }
    }

    fun formatLastSeen(timestamp: Long): String {
        val now = System.currentTimeMillis()
        val diff = now - timestamp
        val date = Date(timestamp)

        return when {
            diff < 60_000 -> "Just now"
            diff < 3600_000 -> "Last seen ${diff / 60_000} minutes ago"
            diff < 86_400_000 -> "Last seen today at ${SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)}"
            diff < 172_800_000 -> "Last seen yesterday at ${SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)}"
            else -> "Last seen ${SimpleDateFormat("dd MMM", Locale.getDefault()).format(date)}"
        }
    }

    fun formatDuration(durationMs: Long): String {
        val seconds = (durationMs / 1000) % 60
        val minutes = durationMs / 60000
        return "%d:%02d".format(minutes, seconds)
    }

    fun formatMessageTimestamp(timestamp: Long): String {
        return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
    }

    fun formatDateHeader(timestamp: Long): String {
        val now = System.currentTimeMillis()
        val diff = now - timestamp
        val date = Date(timestamp)

        return when {
            diff < 86_400_000 -> "Today"
            diff < 172_800_000 -> "Yesterday"
            diff < 604_800_000 -> SimpleDateFormat("EEEE", Locale.getDefault()).format(date)
            else -> SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(date)
        }
    }

    fun compressImage(context: Context, uri: Uri, maxWidth: Int = 1280, quality: Int = 80): File {
        val inputStream = context.contentResolver.openInputStream(uri)
        val originalBitmap = BitmapFactory.decodeStream(inputStream)
        inputStream?.close()

        val ratio = minOf(maxWidth.toFloat() / originalBitmap.width, maxWidth.toFloat() / originalBitmap.height)
        val newWidth = (originalBitmap.width * ratio).toInt()
        val newHeight = (originalBitmap.height * ratio).toInt()

        val scaledBitmap = Bitmap.createScaledBitmap(originalBitmap, newWidth, newHeight, true)
        originalBitmap.recycle()

        val file = File(context.cacheDir, "img_${UUID.randomUUID()}.jpg")
        val outputStream = FileOutputStream(file)
        scaledBitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
        outputStream.flush()
        outputStream.close()
        scaledBitmap.recycle()

        return file
    }

    fun shouldShowDateHeader(messages: List<com.nearlink.features.chat.domain.model.Message>, index: Int): Boolean {
        if (index == messages.size - 1) return true
        val current = messages[index]
        val next = messages[index + 1]
        val currentDate = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date(current.timestamp))
        val nextDate = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date(next.timestamp))
        return currentDate != nextDate
    }

    fun shouldShowSenderAvatar(messages: List<com.nearlink.features.chat.domain.model.Message>, index: Int): Boolean {
        if (index == 0) return true
        val current = messages[index]
        val prev = messages[index - 1]
        return current.senderId != prev.senderId || (current.timestamp - prev.timestamp) > 60_000
    }
}
