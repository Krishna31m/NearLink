package com.nearlink.features.chat.presentation.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.nearlink.features.chat.domain.model.*
import com.nearlink.core.utils.ChatUtils
import com.nearlink.features.chat.presentation.viewmodel.ChatDetailViewModel
import com.nearlink.features.chat.presentation.viewmodel.ChatDetailUiState
import com.nearlink.features.chat.presentation.viewmodel.ChatDetailEvent
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatDetailScreen(
    chatId: String,
    otherUserId: String,
    onNavigateBack: () -> Unit,
    onNavigateToMediaViewer: (String, String) -> Unit,
    viewModel: ChatDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is ChatDetailEvent.NavigateToMediaViewer -> onNavigateToMediaViewer(event.url, event.messageId)
                ChatDetailEvent.ScrollToBottom -> scope.launch { listState.animateScrollToItem(0) }
                is ChatDetailEvent.ShowError -> { /* show snackbar */ }
                else -> {}
            }
        }
    }

    Scaffold(
        containerColor = Color(0xFF0A0A0F),
        topBar = {
            ChatDetailTopBar(
                presence = uiState.otherUserPresence,
                isTyping = uiState.isTyping,
                onBack = onNavigateBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                MessageList(
                    messages = uiState.messages,
                    currentUserId = viewModel.currentUserId,
                    listState = listState,
                    onImageClick = viewModel::onImageClicked,
                    onLongPress = viewModel::onLongPressMessage
                )
                
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = Color(0xFF7C4DFF)
                    )
                }
            }

            ChatInput(
                text = uiState.inputText,
                onTextChanged = viewModel::onInputTextChanged,
                onSend = viewModel::onSendText,
                onAttach = viewModel::onToggleMediaPicker,
                isSending = uiState.isSending
            )
        }
    }
}

@Composable
private fun ChatDetailTopBar(
    presence: UserPresence?,
    isTyping: Boolean,
    onBack: () -> Unit
) {
    TopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = null, // other user photo
                    contentDescription = null,
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF1A1A2E))
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("User Name", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(
                        text = if (isTyping) "typing..." else if (presence?.isOnline == true) "online" else "offline",
                        fontSize = 12.sp,
                        color = if (isTyping || presence?.isOnline == true) Color(0xFF00E676) else Color(0xFF888899)
                    )
                }
            }
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = null, tint = Color.White)
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0A0A0F))
    )
}

@Composable
private fun MessageList(
    messages: List<Message>,
    currentUserId: String,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onImageClick: (Message) -> Unit,
    onLongPress: (String) -> Unit
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        reverseLayout = true
    ) {
        itemsIndexed(messages, key = { _, m -> m.id }) { index, message ->
            val isMe = message.senderId == currentUserId
            MessageBubble(
                message = message,
                isMe = isMe,
                showAvatar = ChatUtils.shouldShowSenderAvatar(messages, index),
                onImageClick = { onImageClick(message) },
                onLongPress = { onLongPress(message.id) }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubble(
    message: Message,
    isMe: Boolean,
    showAvatar: Boolean,
    onImageClick: () -> Unit,
    onLongPress: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!isMe && showAvatar) {
            AsyncImage(
                model = null,
                contentDescription = null,
                modifier = Modifier.size(32.dp).clip(CircleShape).background(Color(0xFF1A1A2E))
            )
            Spacer(Modifier.width(8.dp))
        } else if (!isMe) {
            Spacer(Modifier.width(40.dp))
        }

        Column(horizontalAlignment = if (isMe) Alignment.End else Alignment.Start) {
            Surface(
                color = if (isMe) Color(0xFF7C4DFF) else Color(0xFF1A1A2E),
                shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = if (isMe) 16.dp else 4.dp,
                    bottomEnd = if (isMe) 4.dp else 16.dp
                ),
                modifier = Modifier.combinedClickable(
                    onClick = { if (message.type == MessageType.IMAGE) onImageClick() },
                    onLongClick = onLongPress
                )
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    if (message.type == MessageType.IMAGE) {
                        AsyncImage(
                            model = message.mediaUrl,
                            contentDescription = null,
                            modifier = Modifier.sizeIn(maxWidth = 240.dp, maxHeight = 320.dp).clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                        if (message.content.isNotBlank()) Spacer(Modifier.height(4.dp))
                    }
                    
                    if (message.content.isNotBlank()) {
                        Text(text = message.content, color = Color.White, fontSize = 15.sp)
                    }
                }
            }
            Text(
                text = ChatUtils.formatMessageTimestamp(message.timestamp),
                fontSize = 10.sp,
                color = Color(0xFF888899),
                modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp)
            )
        }
    }
}

@Composable
private fun ChatInput(
    text: String,
    onTextChanged: (String) -> Unit,
    onSend: () -> Unit,
    onAttach: () -> Unit,
    isSending: Boolean
) {
    Surface(
        color = Color(0xFF0A0A0F),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp).navigationBarsPadding().imePadding(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onAttach) {
                Icon(Icons.Default.Add, contentDescription = null, tint = Color(0xFF7C4DFF))
            }
            
            TextField(
                value = text,
                onValueChange = onTextChanged,
                placeholder = { Text("Message...", color = Color(0xFF888899)) },
                modifier = Modifier.weight(1f),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFF1A1A2E),
                    unfocusedContainerColor = Color(0xFF1A1A2E),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = Color(0xFF7C4DFF)
                ),
                shape = RoundedCornerShape(24.dp),
                maxLines = 4
            )
            
            Spacer(Modifier.width(4.dp))
            
            IconButton(
                onClick = onSend,
                enabled = text.isNotBlank() && !isSending,
                modifier = Modifier.background(
                    if (text.isNotBlank()) Color(0xFF7C4DFF) else Color(0xFF1A1A2E),
                    CircleShape
                )
            ) {
                if (isSending) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
