package com.nearlink.features.chat.presentation.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.nearlink.features.chat.domain.model.*
import com.nearlink.core.utils.ChatUtils
import com.nearlink.features.chat.presentation.viewmodel.ChatListViewModel
import com.nearlink.features.chat.presentation.viewmodel.ChatListUiState
import com.nearlink.features.chat.presentation.viewmodel.ChatListEvent
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatListScreen(
    onNavigateToChat: (String, String) -> Unit,
    onNavigateToArchived: () -> Unit,
    viewModel: ChatListViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is ChatListEvent.NavigateToChat -> onNavigateToChat(event.chatId, event.otherUserId)
                else -> {}
            }
        }
    }

    Scaffold(
        containerColor = Color(0xFF0A0A0F),
        topBar = {
            ChatListTopBar(
                searchQuery = uiState.searchQuery,
                onSearchQueryChanged = viewModel::onSearchQueryChanged,
                onClearSearch = viewModel::onClearSearch,
                totalUnread = uiState.totalUnreadCount
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (uiState.isSearchActive) {
                ChatSearchResultsList(
                    results = uiState.searchResults,
                    onChatClicked = { viewModel.onChatClicked(it) }
                )
            } else {
                ChatList(
                    pinnedChats = uiState.pinnedChats,
                    chats = uiState.chats,
                    isLoading = uiState.isLoading,
                    onChatClicked = { viewModel.onChatClicked(it) },
                    onPinChat = { chatId, isPinned -> viewModel.onPinChat(chatId, isPinned) },
                    onArchiveChat = { viewModel.onArchiveChat(it) },
                    onNavigateToArchived = onNavigateToArchived
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatListTopBar(
    searchQuery: String,
    onSearchQueryChanged: (String) -> Unit,
    onClearSearch: () -> Unit,
    totalUnread: Int
) {
    var isSearchExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0A0A0F))
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        AnimatedContent(
            targetState = isSearchExpanded,
            transitionSpec = {
                fadeIn(tween(200)) togetherWith fadeOut(tween(200))
            }
        ) { expanded ->
            if (expanded) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChanged,
                        placeholder = {
                            Text(
                                "Search chats & messages...",
                                color = Color(0xFF888899),
                                fontSize = 15.sp
                            )
                        },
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
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true,
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF888899))
                        },
                        trailingIcon = if (searchQuery.isNotBlank()) {
                            {
                                IconButton(onClick = onClearSearch) {
                                    Icon(Icons.Default.Close, contentDescription = null, tint = Color(0xFF888899))
                                }
                            }
                        } else null
                    )
                    Spacer(Modifier.width(12.dp))
                    TextButton(
                        onClick = {
                            isSearchExpanded = false
                            onClearSearch()
                        }
                    ) {
                        Text("Cancel", color = Color(0xFF7C4DFF), fontSize = 15.sp)
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Messages",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        if (totalUnread > 0) {
                            Text(
                                "$totalUnread unread",
                                fontSize = 13.sp,
                                color = Color(0xFF7C4DFF)
                            )
                        }
                    }
                    IconButton(
                        onClick = { isSearchExpanded = true },
                        modifier = Modifier
                            .size(40.dp)
                            .background(Color(0xFF1A1A2E), CircleShape)
                    ) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = "Search",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {},
                        modifier = Modifier
                            .size(40.dp)
                            .background(Color(0xFF1A1A2E), CircleShape)
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "New chat",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatList(
    pinnedChats: List<Chat>,
    chats: List<Chat>,
    isLoading: Boolean,
    onChatClicked: (Chat) -> Unit,
    onPinChat: (String, Boolean) -> Unit,
    onArchiveChat: (String) -> Unit,
    onNavigateToArchived: () -> Unit
) {
    if (isLoading) {
        ChatListShimmer()
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 80.dp)
    ) {
        if (pinnedChats.isNotEmpty()) {
            item {
                SectionHeader("PINNED")
            }
            itemsIndexed(pinnedChats) { _, chat ->
                SwipeableChatItem(
                    chat = chat,
                    onClick = { onChatClicked(chat) },
                    onPin = { onPinChat(chat.id, chat.isPinned) },
                    onArchive = { onArchiveChat(chat.id) }
                )
            }
            item { Divider(color = Color(0xFF1A1A2E), thickness = 1.dp, modifier = Modifier.padding(horizontal = 20.dp)) }
        }

        if (chats.isNotEmpty()) {
            item {
                SectionHeader("RECENT")
            }
            itemsIndexed(chats) { _, chat ->
                SwipeableChatItem(
                    chat = chat,
                    onClick = { onChatClicked(chat) },
                    onPin = { onPinChat(chat.id, chat.isPinned) },
                    onArchive = { onArchiveChat(chat.id) }
                )
            }
        }

        item {
            ArchivedChatsButton(onClick = onNavigateToArchived)
        }

        if (pinnedChats.isEmpty() && chats.isEmpty()) {
            item {
                EmptyChatList()
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color(0xFF555566),
        letterSpacing = 1.5.sp
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableChatItem(
    chat: Chat,
    onClick: () -> Unit,
    onPin: () -> Unit,
    onArchive: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.EndToStart -> { onArchive(); false }
                SwipeToDismissBoxValue.StartToEnd -> { onPin(); false }
                else -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val color by animateColorAsState(
                when (dismissState.targetValue) {
                    SwipeToDismissBoxValue.StartToEnd -> Color(0xFF1A6B3C)
                    SwipeToDismissBoxValue.EndToStart -> Color(0xFF6B1A1A)
                    SwipeToDismissBoxValue.Settled -> Color.Transparent
                }
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(color)
                    .padding(horizontal = 24.dp),
                contentAlignment = if (direction == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd
            ) {
                Icon(
                    imageVector = if (direction == SwipeToDismissBoxValue.StartToEnd) Icons.Default.PushPin else Icons.Default.Archive,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    ) {
        ChatItem(chat = chat, onClick = onClick)
    }
}

@Composable
fun ChatItem(chat: Chat, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            AsyncImage(
                model = chat.otherUserPhotoUrl,
                contentDescription = null,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1A1A2E)),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .background(Color(0xFF0A0A0F), CircleShape)
                    .align(Alignment.BottomEnd)
                    .padding(2.dp)
                    .background(Color(0xFF00E676), CircleShape)
            )
            if (chat.unreadCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-4).dp)
                        .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                        .background(Color(0xFF7C4DFF), CircleShape)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (chat.unreadCount > 99) "99+" else chat.unreadCount.toString(),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (chat.isPinned) {
                    Icon(
                        Icons.Default.PushPin,
                        contentDescription = null,
                        tint = Color(0xFF7C4DFF),
                        modifier = Modifier.size(12.dp).padding(end = 2.dp)
                    )
                }
                Text(
                    text = chat.otherUserName,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = if (chat.unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = ChatUtils.formatTimestamp(chat.lastMessageTimestamp),
                    color = if (chat.unreadCount > 0) Color(0xFF7C4DFF) else Color(0xFF555566),
                    fontSize = 12.sp
                )
            }
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val lastMsgPrefix = when (chat.lastMessageType) {
                    MessageType.IMAGE -> "📷 "
                    MessageType.VOICE -> "🎤 "
                    else -> ""
                }
                Text(
                    text = "$lastMsgPrefix${chat.lastMessage}",
                    color = if (chat.unreadCount > 0) Color(0xFFCCCCDD) else Color(0xFF666677),
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ArchivedChatsButton(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .background(Color(0xFF1A1A2E), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Archive, contentDescription = null, tint = Color(0xFF7C4DFF), modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text("Archived", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Normal)
        Spacer(Modifier.weight(1f))
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color(0xFF555566))
    }
}

@Composable
private fun ChatSearchResultsList(results: List<Chat>, onChatClicked: (Chat) -> Unit) {
    if (results.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.SearchOff, contentDescription = null, tint = Color(0xFF555566), modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(12.dp))
                Text("No results found", color = Color(0xFF555566), fontSize = 16.sp)
            }
        }
        return
    }
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        itemsIndexed(results) { _, chat ->
            ChatItem(chat = chat, onClick = { onChatClicked(chat) })
        }
    }
}

@Composable
private fun EmptyChatList() {
    Box(modifier = Modifier.fillMaxSize().padding(top = 120.dp), contentAlignment = Alignment.TopCenter) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("💬", fontSize = 64.sp)
            Spacer(Modifier.height(16.dp))
            Text("No messages yet", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text(
                "Connect with people nearby\nand start chatting",
                color = Color(0xFF555566),
                fontSize = 14.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun ChatListShimmer() {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(8) {
            ShimmerChatItem()
        }
    }
}

@Composable
private fun ShimmerChatItem() {
    val infiniteTransition = rememberInfiniteTransition()
    val shimmerAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f, targetValue = 0.7f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(Color(0xFF1A1A2E).copy(alpha = shimmerAlpha))
        )
        Spacer(Modifier.width(14.dp))
        Column {
            Box(modifier = Modifier.fillMaxWidth(0.5f).height(14.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF1A1A2E).copy(alpha = shimmerAlpha)))
            Spacer(Modifier.height(6.dp))
            Box(modifier = Modifier.fillMaxWidth(0.75f).height(12.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF1A1A2E).copy(alpha = shimmerAlpha)))
        }
    }
}
