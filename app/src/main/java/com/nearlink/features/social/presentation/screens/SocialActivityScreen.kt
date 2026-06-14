package com.nearlink.features.social.presentation.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nearlink.features.social.domain.model.*
import com.nearlink.features.social.presentation.viewmodel.SocialActivityViewModel
import com.nearlink.features.social.presentation.viewmodel.SocialActivityEvent
import com.nearlink.core.ui.components.OnlineIndicator
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocialActivityScreen(
    onNavigateToProfile: (String) -> Unit,
    onNavigateBack: () -> Unit,
    viewModel: SocialActivityViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is SocialActivityEvent.ShowSnackbar -> snackbarHostState.showSnackbar(event.message)
                is SocialActivityEvent.NavigateToProfile -> onNavigateToProfile(event.userId)
            }
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
            .collect { lastIndex ->
                if (lastIndex != null && lastIndex >= uiState.activities.size - 3 && uiState.hasMore && !uiState.isLoadingMore) {
                    viewModel.loadMore()
                }
            }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Activity", fontWeight = FontWeight.Bold)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) { Icon(Icons.Filled.ArrowBack, "Back") }
                },
                actions = {
                    if (uiState.unreadCount > 0) {
                        TextButton(onClick = viewModel::markAllRead) {
                            Text("Mark all read", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                uiState.isLoading -> {
                    LazyColumn(contentPadding = PaddingValues(vertical = 12.dp)) {
                        items(8) { ActivityItemShimmer() }
                    }
                }
                uiState.activities.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                            Icon(Icons.Outlined.Notifications, null, modifier = Modifier.size(72.dp), tint = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(Modifier.height(16.dp))
                            Text("No activity yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(8.dp))
                            Text("Social interactions will appear here", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
                else -> {
                    LazyColumn(state = listState, contentPadding = PaddingValues(vertical = 8.dp)) {
                        items(uiState.activities, key = { it.activityId }) { activity ->
                            ActivityItem(
                                activity = activity,
                                onClick = { viewModel.navigateToProfile(activity.targetUserId) }
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 72.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            )
                        }
                        if (uiState.isLoadingMore) {
                            item {
                                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityItem(activity: SocialActivity, onClick: () -> Unit) {
    val profile = activity.targetUserProfile
    val (icon, iconColor) = activityIconAndColor(activity.activityType)

    ListItem(
        headlineContent = {
            Text(
                activity.description,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                fontWeight = if (!activity.isRead) FontWeight.SemiBold else FontWeight.Normal
            )
        },
        supportingContent = {
            Text(
                formatActivityTime(activity.occurredAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline
            )
        },
        leadingContent = {
            Box {
                Box(
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(Color.Gray).clickable(onClick = onClick),
                    contentAlignment = Alignment.Center
                ) {
                    Text(profile?.displayName?.take(1) ?: "?", color = Color.White)
                }
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .align(Alignment.BottomEnd)
                        .offset(x = 2.dp, y = 2.dp)
                        .background(iconColor, CircleShape)
                        .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, modifier = Modifier.size(11.dp), tint = Color.White)
                }
            }
        },
        trailingContent = {
            if (!activity.isRead) {
                Box(modifier = Modifier.size(8.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
            }
        },
        colors = ListItemDefaults.colors(
            containerColor = if (!activity.isRead)
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
            else
                MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier.clickable(onClick = onClick)
    )
}

@Composable
private fun ActivityItemShimmer() {
    ListItem(
        headlineContent = {
            Box(modifier = Modifier.fillMaxWidth(0.8f).height(14.dp).clip(RoundedCornerShape(4.dp)).background(Color.LightGray))
        },
        supportingContent = {
            Box(modifier = Modifier.fillMaxWidth(0.4f).height(10.dp).clip(RoundedCornerShape(4.dp)).background(Color.LightGray))
        },
        leadingContent = {
            Box(modifier = Modifier.size(48.dp).clip(CircleShape).background(Color.LightGray))
        }
    )
}

private fun activityIconAndColor(type: ActivityType): Pair<androidx.compose.ui.graphics.vector.ImageVector, Color> =
    when (type) {
        ActivityType.FRIEND_ADDED -> Pair(Icons.Filled.People, Color(0xFF4CAF50))
        ActivityType.FRIEND_REQUEST_SENT -> Pair(Icons.Filled.Send, Color(0xFF2196F3))
        ActivityType.FRIEND_REQUEST_RECEIVED -> Pair(Icons.Filled.PersonAdd, Color(0xFF9C27B0))
        ActivityType.FRIEND_REQUEST_ACCEPTED -> Pair(Icons.Filled.Check, Color(0xFF4CAF50))
        ActivityType.FRIEND_REQUEST_REJECTED -> Pair(Icons.Filled.Close, Color(0xFFF44336))
        ActivityType.USER_BLOCKED -> Pair(Icons.Filled.Block, Color(0xFFF44336))
        ActivityType.USER_UNBLOCKED -> Pair(Icons.Filled.LockOpen, Color(0xFF607D8B))
        ActivityType.PROFILE_VIEWED -> Pair(Icons.Filled.Visibility, Color(0xFFFF9800))
    }

private fun formatActivityTime(date: java.util.Date): String {
    val diff = System.currentTimeMillis() - date.time
    return when {
        diff < 60_000 -> "Just now"
        diff < 3600_000 -> "${diff / 60_000}m ago"
        diff < 86400_000 -> "${diff / 3600_000}h ago"
        diff < 604800_000 -> "${diff / 86400_000}d ago"
        else -> {
            val sdf = java.text.SimpleDateFormat("MMM d", java.util.Locale.getDefault())
            sdf.format(date)
        }
    }
}
