package com.nearlink.core.common.extensions

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.google.firebase.Timestamp
import com.nearlink.core.common.base.Resource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

// ── String Extensions ─────────────────────────────────────────────────────────

fun String.isValidEmail(): Boolean =
    android.util.Patterns.EMAIL_ADDRESS.matcher(this).matches()

fun String.isValidPassword(): Boolean =
    length >= 8 &&
        any { it.isUpperCase() } &&
        any { it.isDigit() }

fun String.isValidUsername(): Boolean =
    matches(Regex("^[a-zA-Z0-9._]{3,30}$"))

fun String.toInitials(): String {
    val parts = trim().split(" ").filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts.first().first()}${parts.last().first()}".uppercase()
    }
}

fun String.sanitizeInput(): String =
    trim()
        .replace(Regex("[<>\"'&]"), "")
        .take(10000)

// ── Time Extensions ───────────────────────────────────────────────────────────

fun Long.toRelativeTime(): String {
    val now = System.currentTimeMillis()
    val diff = now - this
    return when {
        diff < TimeUnit.MINUTES.toMillis(1) -> "just now"
        diff < TimeUnit.HOURS.toMillis(1) -> "${diff / TimeUnit.MINUTES.toMillis(1)}m ago"
        diff < TimeUnit.DAYS.toMillis(1) -> "${diff / TimeUnit.HOURS.toMillis(1)}h ago"
        diff < TimeUnit.DAYS.toMillis(7) -> "${diff / TimeUnit.DAYS.toMillis(1)}d ago"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(this))
    }
}

fun Long.toLastSeenText(): String {
    val now = System.currentTimeMillis()
    val diff = now - this
    return when {
        diff < TimeUnit.MINUTES.toMillis(2) -> "online"
        diff < TimeUnit.HOURS.toMillis(1) -> "last seen ${diff / TimeUnit.MINUTES.toMillis(1)}m ago"
        diff < TimeUnit.DAYS.toMillis(1) -> "last seen ${diff / TimeUnit.HOURS.toMillis(1)}h ago"
        diff < TimeUnit.DAYS.toMillis(2) -> "last seen yesterday"
        else -> "last seen ${SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(this))}"
    }
}

fun Long.toChatTimeLabel(): String {
    val now = System.currentTimeMillis()
    val diff = now - this
    return when {
        diff < TimeUnit.DAYS.toMillis(1) ->
            SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(this))
        diff < TimeUnit.DAYS.toMillis(7) ->
            SimpleDateFormat("EEE", Locale.getDefault()).format(Date(this))
        else ->
            SimpleDateFormat("MM/dd/yy", Locale.getDefault()).format(Date(this))
    }
}

fun Long.toCallDurationText(): String {
    val hours = TimeUnit.SECONDS.toHours(this)
    val minutes = TimeUnit.SECONDS.toMinutes(this) % 60
    val seconds = this % 60
    return if (hours > 0) {
        String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    }
}

fun Timestamp.toMillis(): Long = toDate().time

// ── Distance Extension ────────────────────────────────────────────────────────

fun Double.toDistanceText(): String = when {
    this < 1.0 -> "${(this * 1000).toInt()}m away"
    this < 10.0 -> String.format(Locale.getDefault(), "%.1f km away", this)
    else -> "${this.toInt()} km away"
}

// ── Flow Extensions ───────────────────────────────────────────────────────────

fun <T> Flow<T>.asResource(): Flow<Resource<T>> =
    map<T, Resource<T>> { Resource.Success(it) }
        .catch { emit(Resource.Error(it.localizedMessage ?: "Unknown error", it)) }

// ── Context Extensions ────────────────────────────────────────────────────────

fun Context.showToast(message: String, duration: Int = Toast.LENGTH_SHORT) {
    Toast.makeText(this, message, duration).show()
}

fun Context.compressBitmap(uri: Uri, quality: Int = 80): File? {
    return try {
        val inputStream = contentResolver.openInputStream(uri) ?: return null
        val bitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
        inputStream.close()
        val outputFile = File.createTempFile("compressed_", ".jpg", cacheDir)
        val outputStream = FileOutputStream(outputFile)
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
        outputStream.flush()
        outputStream.close()
        bitmap.recycle()
        outputFile
    } catch (e: Exception) {
        Timber.e(e, "Failed to compress bitmap")
        null
    }
}

// ── Compose Extensions ────────────────────────────────────────────────────────

@Composable
fun Dp.toPx(): Float {
    val density = LocalDensity.current
    return with(density) { toPx() }
}

// ── Number Extensions ─────────────────────────────────────────────────────────

fun Int.toFormattedCount(): String = when {
    this >= 1_000_000 -> String.format(Locale.getDefault(), "%.1fM", this / 1_000_000.0)
    this >= 1_000 -> String.format(Locale.getDefault(), "%.1fK", this / 1_000.0)
    else -> toString()
}
