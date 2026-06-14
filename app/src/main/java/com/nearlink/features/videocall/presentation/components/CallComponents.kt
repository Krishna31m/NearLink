package com.nearlink.features.videocall.presentation.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import android.view.SurfaceView
import android.view.TextureView
import coil.compose.AsyncImage
import com.nearlink.features.videocall.domain.model.*

// ─────────────────────────────────────────────────────────────────────────────
// GlassButton — glassmorphic circular control button
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun GlassButton(
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    isDanger: Boolean = false,
    size: Dp = 52.dp,
    iconSize: Dp = 22.dp,
    enabled: Boolean = true,
) {
    val bgColor = when {
        isDanger -> CallColors.ButtonDanger.copy(alpha = 0.9f)
        isActive -> CallColors.ButtonActive.copy(alpha = 0.9f)
        else     -> CallColors.Glass20
    }
    val scale by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.9f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "button_scale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .scale(scale)
            .clip(CircleShape)
            .background(bgColor)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(CallColors.Glass30, Color.Transparent)
                ),
                shape = CircleShape
            )
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isDanger) Color.White else if (isActive) Color.White else CallColors.TextSecondary,
            modifier = Modifier.size(iconSize)
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// EndCallButton — large red rounded button with pulse animation
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun EndCallButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "end_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ), label = "pulse"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(72.dp)
            .scale(pulse)
            .clip(CircleShape)
            .background(CallColors.ButtonDanger)
            .clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = Icons.Rounded.CallEnd,
            contentDescription = "End Call",
            tint = Color.White,
            modifier = Modifier.size(28.dp)
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// NetworkQualityIndicator — animated signal bars
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun NetworkQualityBadge(quality: NetworkQuality, modifier: Modifier = Modifier) {
    val color = when (quality) {
        NetworkQuality.EXCELLENT -> CallColors.QualityExcellent
        NetworkQuality.GOOD      -> CallColors.QualityGood
        NetworkQuality.POOR      -> CallColors.QualityPoor
        NetworkQuality.BAD, NetworkQuality.VERY_BAD -> CallColors.QualityBad
        else                     -> CallColors.TextTertiary
    }
    val bars = when (quality) {
        NetworkQuality.EXCELLENT -> 4
        NetworkQuality.GOOD      -> 3
        NetworkQuality.POOR      -> 2
        NetworkQuality.BAD       -> 1
        NetworkQuality.VERY_BAD  -> 1
        NetworkQuality.DOWN      -> 0
        else                     -> 0
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(CallColors.GlassDark)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        // Signal bars
        (1..4).forEach { i ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((4 + i * 3).dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(if (i <= bars) color else color.copy(alpha = 0.2f))
            )
        }
        Spacer(Modifier.width(4.dp))
        Text(
            text = quality.label,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// CallDurationBadge
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun CallDurationBadge(durationSeconds: Long, modifier: Modifier = Modifier) {
    val hours   = durationSeconds / 3600
    val minutes = (durationSeconds % 3600) / 60
    val seconds = durationSeconds % 60
    val text = if (hours > 0)
        "%02d:%02d:%02d".format(hours, minutes, seconds)
    else
        "%02d:%02d".format(minutes, seconds)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(CallColors.GlassDark)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Live dot
        val infiniteTransition = rememberInfiniteTransition(label = "live")
        val alpha by infiniteTransition.animateFloat(
            initialValue = 1f, targetValue = 0.2f,
            animationSpec = infiniteRepeatable(
                tween(700, easing = LinearEasing), RepeatMode.Reverse
            ), label = "dot_alpha"
        )
        Box(
            Modifier.size(6.dp).clip(CircleShape)
                .background(CallColors.GreenActive.copy(alpha = alpha))
        )
        Text(text = text, color = CallColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// RecordingIndicator
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun RecordingIndicator(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "rec")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 0.1f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "rec_alpha"
    )
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(CallColors.ButtonRecord.copy(alpha = 0.8f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(Color.White.copy(alpha = alpha)))
        Text("REC", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// UserAvatar — shown when video is off
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun UserAvatarOverlay(name: String, avatarUrl: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // Ambient gradient background
        Box(
            modifier = Modifier.matchParentSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            CallColors.NeonPurple.copy(alpha = 0.3f),
                            CallColors.DeepBlack
                        )
                    )
                )
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (avatarUrl.isNotEmpty()) {
                AsyncImage(
                    model = avatarUrl,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(96.dp).clip(CircleShape)
                        .border(3.dp, CallColors.NeonPurple.copy(alpha = 0.6f), CircleShape)
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(96.dp).clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(CallColors.NeonPurple, CallColors.ElectricBlue)
                            )
                        )
                ) {
                    Text(
                        text = name.take(2).uppercase(),
                        color = Color.White,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(name, color = CallColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Medium)
            Text("Video paused", color = CallColors.TextTertiary, fontSize = 13.sp)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// SurfaceVideoView — bridges Agora SurfaceView into Compose
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun SurfaceVideoView(
    onSurfaceCreated: (SurfaceView) -> Unit,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        factory = { context ->
            SurfaceView(context).also { surface ->
                surface.setZOrderMediaOverlay(false)
                onSurfaceCreated(surface)
            }
        },
        modifier = modifier
    )
}

@Composable
fun LocalSurfaceVideoView(
    onSurfaceCreated: (SurfaceView) -> Unit,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        factory = { context ->
            SurfaceView(context).also { surface ->
                surface.setZOrderOnTop(true)
                surface.setZOrderMediaOverlay(true)
                onSurfaceCreated(surface)
            }
        },
        modifier = modifier
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// FloatingLocalPreview — draggable PiP-style self-view
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun FloatingLocalPreview(
    onSurfaceCreated: (SurfaceView) -> Unit,
    isVideoEnabled: Boolean,
    isFrontCamera: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }

    Box(
        modifier = modifier
            .offset { IntOffset(offsetX.toInt(), offsetY.toInt()) }
            .size(width = 100.dp, height = 140.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(
                2.dp,
                Brush.linearGradient(listOf(CallColors.Glass30, Color.Transparent)),
                RoundedCornerShape(16.dp)
            )
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offsetX += dragAmount.x
                    offsetY += dragAmount.y
                }
            }
            .clickable(onClick = onTap)
    ) {
        if (isVideoEnabled) {
            LocalSurfaceVideoView(
                onSurfaceCreated = onSurfaceCreated,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (isFrontCamera) Modifier.scale(scaleX = -1f, scaleY = 1f) else Modifier)
            )
        } else {
            Box(
                Modifier.fillMaxSize()
                    .background(CallColors.SurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.VideocamOff,
                    contentDescription = null,
                    tint = CallColors.TextTertiary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        // Camera flip indicator
        if (isVideoEnabled) {
            Box(
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)
                    .size(20.dp).clip(CircleShape)
                    .background(CallColors.GlassDark60),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Cameraswitch, null,
                    tint = CallColors.TextSecondary,
                    modifier = Modifier.size(11.dp)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// GlassPanel — frosted-glass bottom sheet style container
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xCC1C1C28),
                        Color(0xF21C1C28),
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(CallColors.Glass20, Color.Transparent)
                ),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            )
            .padding(16.dp),
        content = content
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// StatsOverlay — technical stats panel
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun StatsOverlay(stats: RtcStats, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CallColors.GlassDark60)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        StatRow("RTT", "${stats.rtt} ms")
        StatRow("TX", "${stats.txBitrate} kbps")
        StatRow("RX", "${stats.rxBitrate} kbps")
        StatRow("TX Loss", "%.1f%%".format(stats.txPacketLossRate))
        StatRow("RX Loss", "%.1f%%".format(stats.rxPacketLossRate))
        StatRow("FPS", "${stats.rxFrameRate}")
        StatRow("Res", "${stats.rxResolutionWidth}×${stats.rxResolutionHeight}")
        StatRow("CPU", "%.1f%%".format(stats.cpuAppUsage))
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text(label, color = CallColors.TextTertiary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
        Text(value, color = CallColors.ElectricBlue, fontSize = 10.sp, fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// BeautySlider — single control row
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun BeautySliderRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = CallColors.TextSecondary, fontSize = 12.sp)
            Text("${(value * 100).toInt()}%", color = CallColors.ElectricBlue, fontSize = 12.sp,
                fontWeight = FontWeight.Medium)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            colors = SliderDefaults.colors(
                thumbColor = CallColors.ElectricBlue,
                activeTrackColor = CallColors.ElectricBlue,
                inactiveTrackColor = CallColors.Glass20,
            )
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Reconnecting overlay
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun ReconnectingOverlay(attempt: Int, modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "reconnect")
    val angle by infiniteTransition.animateFloat(
        0f, 360f,
        infiniteRepeatable(tween(1000, easing = LinearEasing)), label = "spin"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CallColors.GlassDark60),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(
                color = CallColors.ElectricBlue,
                strokeWidth = 3.dp,
                modifier = Modifier.size(48.dp).rotate(angle)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "Reconnecting…",
                color = CallColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                "Attempt $attempt",
                color = CallColors.TextTertiary,
                fontSize = 12.sp
            )
        }
    }
}
