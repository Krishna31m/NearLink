package com.nearlink.features.nearby.presentation.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage
import com.nearlink.features.nearby.domain.model.*
import com.nearlink.core.utils.GeoHashUtils
import com.nearlink.core.ui.components.OnlineIndicator
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ─── Distance Badge ────────────────────────────────────────────────────────────

@Composable
fun DistanceBadge(
    distanceKm: Double,
    approximate: Boolean = false,
    modifier: Modifier = Modifier
) {
    val text = if (approximate) GeoHashUtils.approximateDistance(distanceKm)
    else GeoHashUtils.formatDistance(distanceKm)
    val color = when {
        distanceKm < 1.0 -> Color(0xFF00E676)
        distanceKm < 5.0 -> Color(0xFFFFD740)
        else -> Color(0xFFFF6D00)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(color.copy(alpha = 0.15f))
            .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

// ─── Shimmer Loading Card ──────────────────────────────────────────────────────

@Composable
fun ShimmerNearbyCard(modifier: Modifier = Modifier) {
    val shimmer = rememberInfiniteTransition(label = "shimmer")
    val offset by shimmer.animateFloat(
        initialValue = -1000f, targetValue = 1000f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing)),
        label = "shimmerOffset"
    )
    val brush = Brush.linearGradient(
        colors = listOf(
            Color(0xFF1A1A2E), Color(0xFF2A2A4E), Color(0xFF1A1A2E)
        ),
        start = Offset(offset, 0f),
        end = Offset(offset + 300f, 300f)
    )

    Box(
        modifier
            .height(280.dp)
            .width(200.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(brush)
    )
}

// ─── Nearby User Card ──────────────────────────────────────────────────────────

@Composable
fun NearbyUserCard(
    user: NearbyUser,
    onSendRequest: () -> Unit,
    onQuickMessage: () -> Unit,
    onOpenProfile: () -> Unit,
    approximateDistance: Boolean = false,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }

    Card(
        modifier = modifier
            .width(200.dp)
            .height(280.dp)
            .clickable(interactionSource = interactionSource, indication = null) { onOpenProfile() },
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF12121F))
    ) {
        Box(Modifier.fillMaxSize()) {
            // Profile image
            AsyncImage(
                model = user.profileImageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Gradient overlay
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xE6000000)),
                            startY = 80f
                        )
                    )
            )

            // Online indicator top right
            OnlineIndicator(
                isOnline = user.isOnline,
                size = 12.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
            )

            // Content bottom
            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = user.displayName,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${user.age}",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 13.sp
                    )
                }

                Spacer(Modifier.height(2.dp))
                DistanceBadge(user.distanceKm, approximate = approximateDistance)

                Spacer(Modifier.height(6.dp))

                if (user.interests.isNotEmpty()) {
                    Text(
                        text = user.interests.take(2).joinToString(" · "),
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    when (user.friendStatus) {
                        FriendStatus.NONE -> {
                            NearbyActionButton(
                                text = "Add",
                                color = Color(0xFF6C63FF),
                                onClick = onSendRequest,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        FriendStatus.REQUEST_SENT -> {
                            NearbyActionButton(
                                text = "Sent",
                                color = Color(0xFF757575),
                                onClick = {},
                                modifier = Modifier.weight(1f)
                            )
                        }
                        FriendStatus.FRIENDS -> {
                            NearbyActionButton(
                                text = "Message",
                                color = Color(0xFF00C9A7),
                                onClick = onQuickMessage,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        else -> {}
                    }
                }
            }
        }
    }
}

@Composable
fun NearbyActionButton(
    text: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.2f))
            .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

// ─── Nearby Grid Item ──────────────────────────────────────────────────────────

@Composable
fun NearbyGridItem(
    user: NearbyUser,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .aspectRatio(0.75f)
            .clickable { onOpenProfile() },
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF12121F))
    ) {
        Box(Modifier.fillMaxSize()) {
            AsyncImage(
                model = user.profileImageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xCC000000))
                        )
                    )
            )
            OnlineIndicator(
                isOnline = user.isOnline,
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
            )
            Column(
                Modifier.align(Alignment.BottomStart).padding(8.dp)
            ) {
                Text(
                    user.displayName,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                DistanceBadge(user.distanceKm, modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}

// ─── Radius Selector Chip ──────────────────────────────────────────────────────

@Composable
fun RadiusChip(
    radius: DiscoveryRadius,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) Color(0xFF6C63FF) else Color(0xFF1E1E30),
        label = "chipBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) Color(0xFF6C63FF) else Color(0xFF3A3A5C),
        label = "chipBorder"
    )

    Box(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = radius.label,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.6f),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            fontSize = 13.sp
        )
    }
}

// ─── Discovery Mode Tab ────────────────────────────────────────────────────────

@Composable
fun DiscoveryModeTab(
    mode: DiscoveryMode,
    selected: Boolean,
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) Color(0xFF6C63FF).copy(alpha = 0.2f) else Color.Transparent,
        label = "tabBg"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        icon()
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = if (selected) Color(0xFF6C63FF) else Color.White.copy(alpha = 0.5f),
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

// ─── Visibility Toggle ─────────────────────────────────────────────────────────

@Composable
fun VisibilityToggle(
    state: VisibilityState,
    onToggle: (VisibilityState) -> Unit,
    modifier: Modifier = Modifier
) {
    val isGhost = state == VisibilityState.GHOST_MODE
    val bgColor by animateColorAsState(
        targetValue = if (isGhost) Color(0xFF2A2A3E) else Color(0xFF6C63FF).copy(alpha = 0.15f),
        label = "toggleBg"
    )

    Row(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bgColor)
            .border(1.dp, Color(0xFF3A3A5C), RoundedCornerShape(20.dp))
            .clickable {
                onToggle(if (isGhost) VisibilityState.EVERYONE else VisibilityState.GHOST_MODE)
            }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val emoji = if (isGhost) "👻" else "👁️"
        Text(emoji, fontSize = 14.sp)
        Text(
            text = if (isGhost) "Ghost Mode" else "Visible",
            color = if (isGhost) Color(0xFF9E9E9E) else Color(0xFF6C63FF),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

// ─── Interest Chip ─────────────────────────────────────────────────────────────

@Composable
fun InterestChip(
    text: String,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) Color(0xFF6C63FF).copy(alpha = 0.25f)
        else Color(0xFF1E1E30),
        label = "interestBg"
    )

    Box(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bgColor)
            .border(
                1.dp,
                if (selected) Color(0xFF6C63FF).copy(alpha = 0.6f) else Color(0xFF2A2A3E),
                RoundedCornerShape(20.dp)
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            color = if (selected) Color(0xFF6C63FF) else Color.White.copy(alpha = 0.6f),
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

// ─── Map Overlay Radius Circle Placeholder ────────────────────────────────────

@Composable
fun PulsingCircleOverlay(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFF6C63FF)
) {
    val pulse = rememberInfiniteTransition(label = "pulse")
    val alpha by pulse.animateFloat(
        initialValue = 0.4f, targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1500, easing = EaseOut)),
        label = "alpha"
    )
    val scale by pulse.animateFloat(
        initialValue = 0.8f, targetValue = 1.2f,
        animationSpec = infiniteRepeatable(tween(1500, easing = EaseOut)),
        label = "scale"
    )

    Box(
        modifier
            .scale(scale)
            .clip(CircleShape)
            .background(color.copy(alpha = alpha))
    )
}
