package com.nearlink.features.nearby.presentation.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.nearlink.features.nearby.domain.model.*
import com.nearlink.features.nearby.domain.usecase.GetNearbyUserDetailUseCase
import com.nearlink.features.nearby.domain.usecase.SendFriendRequestUseCase
import com.nearlink.features.nearby.domain.usecase.BlockNearbyUserUseCase
import com.nearlink.core.ui.components.*
import com.nearlink.features.nearby.presentation.components.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class UserDetailUiState(
    val user: NearbyUser? = null,
    val isLoading: Boolean = true,
    val error: String? = null
)

@HiltViewModel
class NearbyUserDetailViewModel @Inject constructor(
    private val getNearbyUserDetailUseCase: GetNearbyUserDetailUseCase,
    private val sendFriendRequestUseCase: SendFriendRequestUseCase,
    private val blockNearbyUserUseCase: BlockNearbyUserUseCase
) : androidx.lifecycle.ViewModel() {

    private val _uiState = MutableStateFlow(UserDetailUiState())
    val uiState: StateFlow<UserDetailUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events.asSharedFlow()

    fun loadUser(userId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val result = getNearbyUserDetailUseCase(userId)
            if (result.isSuccess) {
                _uiState.update { it.copy(user = result.getOrNull(), isLoading = false) }
            } else {
                _uiState.update { it.copy(error = result.exceptionOrNull()?.message, isLoading = false) }
            }
        }
    }

    fun sendFriendRequest(userId: String) {
        viewModelScope.launch {
            sendFriendRequestUseCase(userId)
            _uiState.update { s ->
                s.copy(user = s.user?.copy(friendStatus = FriendStatus.REQUEST_SENT))
            }
            _events.emit("friend_request_sent")
        }
    }

    fun blockUser(userId: String) {
        viewModelScope.launch {
            blockNearbyUserUseCase(userId)
            _events.emit("user_blocked")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NearbyUserDetailScreen(
    userId: String,
    onNavigateBack: () -> Unit,
    onNavigateToChat: (String) -> Unit,
    viewModel: NearbyUserDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(userId) { viewModel.loadUser(userId) }
    LaunchedEffect(viewModel.events) {
        viewModel.events.collect { event ->
            if (event == "user_blocked") onNavigateBack()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A14))
    ) {
        if (uiState.isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = Color(0xFF6C63FF)
            )
        } else {
            uiState.user?.let { user ->
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    // Hero image
                    Box(Modifier.fillMaxWidth().height(380.dp)) {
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
                                        colors = listOf(Color.Transparent, Color(0xFF0A0A14))
                                    )
                                )
                        )

                        // Back button
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier
                                .statusBarsPadding()
                                .padding(8.dp)
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.4f))
                        ) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }

                        // Name bottom
                        Column(
                            Modifier
                                .align(Alignment.BottomStart)
                                .padding(20.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${user.displayName}, ${user.age}",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 26.sp
                                )
                                Spacer(Modifier.width(8.dp))
                                OnlineIndicator(isOnline = user.isOnline)
                            }
                            Text(
                                "@${user.username}",
                                color = Color.White.copy(alpha = 0.5f),
                                fontSize = 14.sp
                            )
                        }
                    }

                    // Info section
                    Column(Modifier.padding(horizontal = 20.dp)) {
                        Spacer(Modifier.height(16.dp))

                        // Distance & city row
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            DistanceBadge(user.distanceKm)
                            if (user.city.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(14.dp))
                                    Text(user.city, color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
                                }
                            }
                            if (user.mutualFriendsCount > 0) {
                                Text(
                                    "${user.mutualFriendsCount} mutual",
                                    color = Color(0xFF6C63FF),
                                    fontSize = 13.sp
                                )
                            }
                        }

                        if (user.bio.isNotBlank()) {
                            Spacer(Modifier.height(16.dp))
                            Text("About", color = Color.White.copy(alpha = 0.4f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(4.dp))
                            Text(user.bio, color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp, lineHeight = 22.sp)
                        }

                        if (user.interests.isNotEmpty()) {
                            Spacer(Modifier.height(20.dp))
                            Text("Interests", color = Color.White.copy(alpha = 0.4f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                user.interests.forEach { interest ->
                                    InterestChip(text = interest, selected = false)
                                }
                            }
                        }

                        Spacer(Modifier.height(32.dp))

                        // Action buttons
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            when (user.friendStatus) {
                                FriendStatus.NONE -> {
                                    Button(
                                        onClick = { viewModel.sendFriendRequest(user.userId) },
                                        modifier = Modifier.weight(1f).height(52.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6C63FF)),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Add Friend", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                FriendStatus.REQUEST_SENT -> {
                                    OutlinedButton(
                                        onClick = {},
                                        modifier = Modifier.weight(1f).height(52.dp),
                                        border = BorderStroke(1.dp, Color(0xFF3A3A5C)),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Text("Request Sent", color = Color.White.copy(alpha = 0.5f))
                                    }
                                }
                                FriendStatus.FRIENDS -> {
                                    Button(
                                        onClick = { onNavigateToChat(user.userId) },
                                        modifier = Modifier.weight(1f).height(52.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C9A7)),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Icon(Icons.Default.Message, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Message", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                else -> {}
                            }

                            if (user.friendStatus == FriendStatus.FRIENDS) {
                                Button(
                                    onClick = { onNavigateToChat(user.userId) },
                                    modifier = Modifier.weight(1f).height(52.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E1E30)),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Icon(Icons.Default.ChatBubble, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Chat")
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        // Block option
                        TextButton(
                            onClick = { viewModel.blockUser(user.userId) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Block User", color = Color(0xFFFF6B6B).copy(alpha = 0.7f), fontSize = 13.sp)
                        }

                        Spacer(Modifier.height(40.dp))
                    }
                }
            }
        }
    }
}
