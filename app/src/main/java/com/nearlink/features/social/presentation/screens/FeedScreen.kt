package com.nearlink.features.social.presentation.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.nearlink.features.social.domain.model.Post
import com.nearlink.features.social.presentation.viewmodel.FeedViewModel
import com.nearlink.features.social.presentation.viewmodel.FeedUiState
import com.nearlink.core.ui.theme.nearLink

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    onNavigateToCreatePost: () -> Unit,
    onNavigateToPostDetail: (String) -> Unit,
    onNavigateToUserProfile: (String) -> Unit,
    viewModel: FeedViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val scrollState = rememberLazyListState()
    val extColors = MaterialTheme.nearLink

    Scaffold(
        containerColor = Color(0xFF0A0A0F),
        topBar = {
            FeedTopBar(onNavigateToCreatePost)
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            LazyColumn(
                state = scrollState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 100.dp)
            ) {
                items(uiState.posts, key = { it.id }) { post ->
                    FeedPostItem(
                        post = post,
                        onLike = { viewModel.toggleLike(post.id) },
                        onComment = { onNavigateToPostDetail(post.id) },
                        onProfileClick = { onNavigateToUserProfile(post.userId) }
                    )
                }
                
                if (uiState.isLoading) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = extColors.gradientPrimary.first())
                        }
                    }
                }
            }

            if (uiState.posts.isEmpty() && !uiState.isLoading) {
                EmptyFeed(onNavigateToCreatePost)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeedTopBar(onAddClick: () -> Unit) {
    CenterAlignedTopAppBar(
        title = {
            Text(
                "NearLink",
                fontWeight = FontWeight.Black,
                fontSize = 24.sp,
                letterSpacing = 1.sp,
                color = Color.White
            )
        },
        actions = {
            IconButton(onClick = onAddClick) {
                Icon(Icons.Default.AddCircleOutline, contentDescription = "Create", tint = Color.White)
            }
        },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = Color.Transparent,
            titleContentColor = Color.White
        ),
        modifier = Modifier.background(
            Brush.verticalGradient(listOf(Color(0xFF0A0A0F), Color.Transparent))
        )
    )
}

@Composable
private fun FeedPostItem(
    post: Post,
    onLike: () -> Unit,
    onComment: () -> Unit,
    onProfileClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF161622))
    ) {
        Column {
            // Header
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = post.userAvatar,
                    contentDescription = null,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.Gray)
                        .clickable { onProfileClick() }
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(post.username, fontWeight = FontWeight.Bold, color = Color.White)
                    if (post.location.isNotBlank()) {
                        Text(post.location, fontSize = 11.sp, color = Color.Gray)
                    }
                }
                IconButton(onClick = {}) {
                    Icon(Icons.Default.MoreHoriz, contentDescription = null, tint = Color.Gray)
                }
            }

            // Image
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(post.aspectRatio)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                AsyncImage(
                    model = post.imageUrls.firstOrNull(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                
                if (post.imageUrls.size > 1) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
                        color = Color.Black.copy(alpha = 0.6f),
                        shape = CircleShape
                    ) {
                        Text(
                            "1/\${post.imageUrls.size}",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            color = Color.White,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            // Actions
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onLike) {
                    Icon(Icons.Outlined.FavoriteBorder, contentDescription = null, tint = Color.White)
                }
                Text("${post.likeCount}", color = Color.White, fontSize = 14.sp)
                
                IconButton(onClick = onComment) {
                    Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = Color.White)
                }
                Text("${post.commentCount}", color = Color.White, fontSize = 14.sp)
                
                Spacer(Modifier.weight(1f))
                
                IconButton(onClick = {}) {
                    Icon(Icons.Outlined.BookmarkBorder, contentDescription = null, tint = Color.White)
                }
            }

            // Caption
            if (post.caption.isNotBlank()) {
                Text(
                    text = post.caption,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    color = Color.White,
                    fontSize = 14.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EmptyFeed(onAddClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(80.dp), tint = Color.DarkGray)
        Spacer(Modifier.height(16.dp))
        Text("No posts yet", color = Color.Gray, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Button(onClick = onAddClick) {
            Text("Create First Post")
        }
    }
}
