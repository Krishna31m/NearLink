package com.nearlink.features.social.presentation.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.nearlink.features.social.domain.model.Comment
import com.nearlink.features.social.presentation.viewmodel.FeedViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostDetailScreen(
    postId: String,
    onNavigateBack: () -> Unit,
    viewModel: FeedViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val post = uiState.posts.find { it.id == postId }
    var commentText by remember { mutableStateOf("") }

    Scaffold(
        containerColor = Color(0xFF0A0A0F),
        topBar = {
            TopAppBar(
                title = { Text("Post", color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = null, tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0A0A0F))
            )
        },
        bottomBar = {
            Surface(color = Color(0xFF161622), modifier = Modifier.imePadding()) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        placeholder = { Text("Add a comment...", color = Color.Gray) },
                        modifier = Modifier.weight(1f),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        )
                    )
                    TextButton(
                        onClick = {
                            // viewModel.addComment(postId, commentText)
                            commentText = ""
                        },
                        enabled = commentText.isNotBlank()
                    ) {
                        Text("Post", color = Color(0xFF7C4DFF))
                    }
                }
            }
        }
    ) { padding ->
        post?.let { p ->
            LazyColumn(modifier = Modifier.padding(padding).fillMaxSize()) {
                item {
                    // Post content (simplified reuse of FeedPostItem logic)
                    Column(Modifier.padding(16.dp)) {
                        AsyncImage(
                            model = p.imageUrls.firstOrNull(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxWidth().aspectRatio(p.aspectRatio).clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(p.caption, color = Color.White)
                        Spacer(Modifier.height(24.dp))
                        HorizontalDivider(color = Color.DarkGray)
                        Spacer(Modifier.height(16.dp))
                        Text("Comments", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
                
                // Mock comments for now
                val mockComments = listOf(
                    Comment(username = "User1", text = "Amazing view!"),
                    Comment(username = "User2", text = "Where is this?")
                )
                
                items(mockComments) { comment ->
                    CommentItem(comment)
                }
            }
        }
    }
}

@Composable
private fun CommentItem(comment: Comment) {
    Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(Color.Gray))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(comment.username, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
            Text(comment.text, color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
        }
    }
}
