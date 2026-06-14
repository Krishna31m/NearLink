package com.nearlink.features.social.presentation.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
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
import com.nearlink.features.social.domain.model.*
import kotlinx.coroutines.delay

// ─── Online Status Badge ──────────────────────────────────────────────────────

@Composable
fun OnlineStatusBadge(
    isOnline: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 12.dp
) {
    val color by animateColorAsState(
        targetValue = if (isOnline) Color(0xFF4CAF50) else Color(0xFF9E9E9E),
        animationSpec = tween(500),
        label = "onlineColor"
    )
    val pulseScale by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 1f,
        targetValue = if (isOnline) { 1.3f } else { 1f },
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    Box(modifier = modifier.size(size)) {
        if (isOnline) {
            Box(
                modifier = Modifier
                    .size(size)
                    .scale(pulseScale)
                    .background(color.copy(alpha = 0.4f), CircleShape)
            )
        }
        Box(
            modifier = Modifier
                .size(size * 0.75f)
                .align(Alignment.Center)
                .background(color, CircleShape)
                .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
        )
    }
}

// ─── Social Avatar ────────────────────────────────────────────────────────────

@Composable
fun SocialAvatar(
    imageUrl: String?,
    displayName: String,
    isOnline: Boolean = false,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Box(
        modifier = modifier
            .size(size)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
    ) {
        if (!imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .border(
                        width = 2.dp,
                        brush = if (isOnline) Brush.linearGradient(
                            colors = listOf(Color(0xFF4CAF50), Color(0xFF8BC34A))
                        ) else Brush.linearGradient(
                            colors = listOf(Color(0xFF9E9E9E), Color(0xFF757575))
                        ),
                        shape = CircleShape
                    )
            )
        } else {
            AvatarPlaceholder(displayName = displayName, size = size, isOnline = isOnline)
        }
        if (isOnline) {
            OnlineStatusBadge(
                isOnline = true,
                size = size * 0.28f,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 1.dp, y = 1.dp)
            )
        }
    }
}

@Composable
fun AvatarPlaceholder(displayName: String, size: Dp, isOnline: Boolean = false) {
    val initials = displayName.split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "?" }

    val gradientColors = remember(displayName) {
        val hash = displayName.hashCode()
        val hue = ((hash and 0xFFFFFF) % 360).toFloat()
        listOf(
            Color.hsl(hue, 0.6f, 0.5f),
            Color.hsl((hue + 40) % 360, 0.7f, 0.4f)
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.horizontalGradient(gradientColors))
            .border(
                width = 2.dp,
                brush = if (isOnline) Brush.horizontalGradient(listOf(Color(0xFF4CAF50), Color(0xFF8BC34A)))
                        else Brush.horizontalGradient(listOf(Color(0xFF9E9E9E), Color(0xFF757575))),
                shape = CircleShape
            )
    ) {
        Text(
            text = initials,
            color = Color.White,
            fontSize = (size.value * 0.35).sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// ─── Shimmer Loading ──────────────────────────────────────────────────────────

@Composable
fun ShimmerBrush(targetValue: Float = 1000f): Brush {
    val shimmerColors = listOf(
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    )
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnimation by transition.animateFloat(
        initialValue = 0f,
        targetValue = targetValue,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerAnim"
    )
    return Brush.linearGradient(
        colors = shimmerColors,
        start = Offset(translateAnimation - 500f, translateAnimation - 500f),
        end = Offset(translateAnimation, translateAnimation)
    )
}

@Composable
fun FriendCardShimmer() {
    val shimmer = ShimmerBrush()
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(52.dp).clip(CircleShape).background(shimmer))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Box(modifier = Modifier.width(140.dp).height(16.dp).clip(RoundedCornerShape(4.dp)).background(shimmer))
                Spacer(Modifier.height(6.dp))
                Box(modifier = Modifier.width(100.dp).height(12.dp).clip(RoundedCornerShape(4.dp)).background(shimmer))
            }
            Box(modifier = Modifier.width(80.dp).height(36.dp).clip(RoundedCornerShape(18.dp)).background(shimmer))
        }
    }
}

// ─── Mutual Friends Indicator ─────────────────────────────────────────────────

@Composable
fun MutualFriendsChip(count: Int, modifier: Modifier = Modifier) {
    if (count <= 0) return
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.People,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "\$count mutual",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

// ─── Interest Chips ───────────────────────────────────────────────────────────

@Composable
fun InterestsRow(interests: List<String>, maxItems: Int = 3, modifier: Modifier = Modifier) {
    if (interests.isEmpty()) return
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        interests.take(maxItems).forEach { interest ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer
            ) {
                Text(
                    text = interest,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        if (interests.size > maxItems) {
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Text(
                    text = "+\${interests.size - maxItems}",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ─── Distance Badge ───────────────────────────────────────────────────────────

@Composable
fun DistanceBadge(distanceMeters: Double?, modifier: Modifier = Modifier) {
    if (distanceMeters == null) return
    val displayText = when {
        distanceMeters < 1000 -> "${distanceMeters.toInt()}m away"
        else -> "${"%.1f".format(distanceMeters / 1000)}km away"
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.LocationOn,
            contentDescription = null,
            modifier = Modifier.size(12.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = displayText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

// ─── Animated Friend Counter ──────────────────────────────────────────────────

@Composable
fun AnimatedCounter(
    count: Int,
    label: String,
    modifier: Modifier = Modifier
) {
    var displayedCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(count) {
        val start = displayedCount
        val steps = 20
        val stepDelay = 30L
        for (i in 0..steps) {
            displayedCount = start + ((count - start) * i / steps)
            delay(stepDelay)
        }
        displayedCount = count
    }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = displayedCount.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ─── Relationship Action Button ───────────────────────────────────────────────

@Composable
fun RelationshipActionButton(
    status: RelationshipStatus,
    isLoading: Boolean = false,
    onSendRequest: () -> Unit,
    onCancelRequest: () -> Unit,
    onAcceptRequest: () -> Unit,
    onRemoveFriend: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = status,
        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(200)) },
        modifier = modifier,
        label = "relationshipButton"
    ) { currentStatus ->
        when (currentStatus) {
            RelationshipStatus.NONE -> Button(
                onClick = onSendRequest,
                enabled = !isLoading,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(38.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Friend", style = MaterialTheme.typography.labelMedium)
                }
            }
            RelationshipStatus.REQUEST_SENT -> OutlinedButton(
                onClick = onCancelRequest,
                enabled = !isLoading,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(38.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pending", style = MaterialTheme.typography.labelMedium)
                }
            }
            RelationshipStatus.REQUEST_RECEIVED -> Button(
                onClick = onAcceptRequest,
                enabled = !isLoading,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                modifier = Modifier.height(38.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onTertiary)
                } else {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Accept", style = MaterialTheme.typography.labelMedium)
                }
            }
            RelationshipStatus.FRIENDS -> OutlinedButton(
                onClick = onRemoveFriend,
                enabled = !isLoading,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(38.dp)
            ) {
                Icon(Icons.Filled.PersonRemove, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Friends", style = MaterialTheme.typography.labelMedium)
            }
            RelationshipStatus.BLOCKED -> FilledTonalButton(
                onClick = {},
                enabled = false,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(38.dp)
            ) {
                Text("Blocked", style = MaterialTheme.typography.labelMedium)
            }
            else -> {}
        }
    }
}

// ─── Notification Badge ───────────────────────────────────────────────────────

@Composable
fun NotificationBadge(count: Int, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = count > 0,
        enter = scaleIn(spring(dampingRatio = 0.5f)),
        exit = scaleOut(),
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                .background(MaterialTheme.colorScheme.error, CircleShape)
                .padding(horizontal = 4.dp)
        ) {
            Text(
                text = if (count > 99) "99+" else count.toString(),
                color = MaterialTheme.colorScheme.onError,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
