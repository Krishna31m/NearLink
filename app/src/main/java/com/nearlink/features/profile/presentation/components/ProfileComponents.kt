package com.nearlink.features.profile.presentation.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nearlink.core.ui.components.OnlineIndicator
import coil.compose.AsyncImage

// ─── Design Tokens ────────────────────────────────────────────────────────────

object NearLinkColors {
    val Primary = Color(0xFF7C4DFF)
    val PrimaryVariant = Color(0xFF9C6FFF)
    val Secondary = Color(0xFFFF4D9E)
    val Accent = Color(0xFF00E5FF)
    val Background = Color(0xFF0A0A14)
    val Surface = Color(0xFF12121F)
    val SurfaceVariant = Color(0xFF1A1A2E)
    val CardGlass = Color(0x1AFFFFFF)
    val OnBackground = Color(0xFFF0F0FF)
    val OnSurface = Color(0xFFCCCCEE)
    val OnSurfaceVariant = Color(0xFF8888AA)
    val Success = Color(0xFF00E676)
    val Error = Color(0xFFFF5252)
    val Warning = Color(0xFFFFD740)
    val Online = Color(0xFF00E676)
    val Offline = Color(0xFF555577)
    val GradientStart = Color(0xFF7C4DFF)
    val GradientEnd = Color(0xFFFF4D9E)
    val GlassWhite = Color(0x1AFFFFFF)
    val GlassBorder = Color(0x33FFFFFF)
    val ShimmerBase = Color(0xFF1A1A2E)
    val ShimmerHighlight = Color(0xFF2A2A4E)
}

val PrimaryGradient = Brush.linearGradient(
    colors = listOf(NearLinkColors.GradientStart, NearLinkColors.GradientEnd)
)

val GlassBackground = Brush.linearGradient(
    colors = listOf(Color(0x26FFFFFF), Color(0x0DFFFFFF))
)

// ─── Shimmer Effect ───────────────────────────────────────────────────────────

fun Modifier.shimmerEffect(): Modifier = composed {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_translate"
    )
    val brush = Brush.linearGradient(
        colors = listOf(
            NearLinkColors.ShimmerBase,
            NearLinkColors.ShimmerHighlight,
            NearLinkColors.ShimmerBase
        ),
        start = Offset(translateAnim - 200f, 0f),
        end = Offset(translateAnim, 0f)
    )
    background(brush)
}

// ─── Shimmer Placeholders ─────────────────────────────────────────────────────

@Composable
fun ShimmerProfileCard(modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .shimmerEffect()
        )
        Box(
            modifier = Modifier
                .padding(start = 16.dp, top = 52.dp)
                .size(90.dp)
                .clip(CircleShape)
                .shimmerEffect()
        )
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .width(160.dp)
                .height(20.dp)
                .clip(RoundedCornerShape(4.dp))
                .shimmerEffect()
        )
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .width(100.dp)
                .height(14.dp)
                .clip(RoundedCornerShape(4.dp))
                .shimmerEffect()
        )
    }
}

@Composable
fun ShimmerGalleryGrid() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        repeat(3) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(120.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .shimmerEffect()
            )
        }
    }
}

// ─── Animated Counter ─────────────────────────────────────────────────────────

@Composable
fun AnimatedCounter(
    target: Int,
    label: String,
    modifier: Modifier = Modifier
) {
    var displayedValue by remember { mutableIntStateOf(0) }
    val animatedValue by animateIntAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "counter"
    )
    LaunchedEffect(target) { displayedValue = target }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = formatCount(animatedValue),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = NearLinkColors.OnBackground
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = NearLinkColors.OnSurfaceVariant
        )
    }
}

private fun formatCount(count: Int): String = when {
    count >= 1_000_000 -> "${count / 1_000_000}M"
    count >= 1_000 -> "${count / 1_000}K"
    else -> count.toString()
}

// ─── Glass Card ───────────────────────────────────────────────────────────────

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(NearLinkColors.GlassBorder, Color.Transparent)
                ),
                shape = RoundedCornerShape(cornerRadius)
            ),
        shape = RoundedCornerShape(cornerRadius),
        color = NearLinkColors.GlassWhite,
        tonalElevation = 0.dp
    ) {
        content()
    }
}

// ─── Gradient Button ──────────────────────────────────────────────────────────

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    val alpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.5f,
        label = "button_alpha"
    )
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(
                brush = if (enabled) PrimaryGradient
                else Brush.linearGradient(colors = listOf(Color.Gray, Color.DarkGray))
            )
            .clickable(enabled = enabled && !isLoading) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    color = Color.White.copy(alpha = alpha),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

// ─── Selectable Chip ──────────────────────────────────────────────────────────

@Composable
fun NearLinkChip(
    label: String,
    selected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = selected,
        onClick = onToggle,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
        },
        modifier = modifier,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = NearLinkColors.Primary.copy(alpha = 0.25f),
            selectedLabelColor = NearLinkColors.PrimaryVariant,
            containerColor = NearLinkColors.SurfaceVariant,
            labelColor = NearLinkColors.OnSurfaceVariant
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            selectedBorderColor = NearLinkColors.Primary,
            borderColor = NearLinkColors.GlassBorder
        )
    )
}

// ─── Profile Avatar ───────────────────────────────────────────────────────────

@Composable
fun ProfileAvatar(
    imageUrl: String,
    size: Dp = 80.dp,
    isOnline: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Box(modifier = modifier.size(size + 4.dp)) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .border(
                    width = 2.dp,
                    brush = PrimaryGradient,
                    shape = CircleShape
                )
                .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
        ) {
            if (imageUrl.isNotBlank()) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = "Profile picture",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(NearLinkColors.SurfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "?",
                        color = NearLinkColors.OnSurfaceVariant,
                        fontSize = (size.value / 3).sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        if (isOnline) {
            OnlineIndicator(
                isOnline = true,
                modifier = Modifier.align(Alignment.BottomEnd),
                size = (size.value / 5.5f).dp
            )
        }
    }
}

// ─── Section Header ───────────────────────────────────────────────────────────

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = NearLinkColors.OnBackground
        )
        action?.invoke()
    }
}

// ─── Profile Completion Bar ───────────────────────────────────────────────────

@Composable
fun ProfileCompletionBar(
    percentage: Int,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = percentage / 100f,
        animationSpec = tween(1000, easing = FastOutSlowInEasing),
        label = "completion_progress"
    )

    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Profile Completion",
                style = MaterialTheme.typography.bodyMedium,
                color = NearLinkColors.OnSurfaceVariant
            )
            Text(
                text = "\$percentage%",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = NearLinkColors.PrimaryVariant
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(NearLinkColors.SurfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(PrimaryGradient)
            )
        }
    }
}
