package com.nearlink.features.chat.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.nearlink.features.chat.domain.model.Chat
import com.nearlink.features.chat.domain.usecase.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChatListUiState(
    val chats: List<Chat> = emptyList(),
    val pinnedChats: List<Chat> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
    val totalUnreadCount: Int = 0,
    val searchQuery: String = "",
    val searchResults: List<Chat> = emptyList(),
    val isSearchActive: Boolean = false
)

sealed class ChatListEvent {
    data class NavigateToChat(val chatId: String, val otherUserId: String) : ChatListEvent()
    data class ShowError(val message: String) : ChatListEvent()
    object ChatPinned : ChatListEvent()
    object ChatArchived : ChatListEvent()
}

@HiltViewModel
class ChatListViewModel @Inject constructor(
    private val observeChatsUseCase: ObserveChatsUseCase,
    private val pinChatUseCase: PinChatUseCase,
    private val archiveChatUseCase: ArchiveChatUseCase,
    private val searchMessagesUseCase: SearchMessagesUseCase,
    private val observeUnreadCountUseCase: ObserveUnreadCountUseCase,
    private val getOrCreateChatUseCase: GetOrCreateChatUseCase,
    private val auth: FirebaseAuth
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatListUiState())
    val uiState: StateFlow<ChatListUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<ChatListEvent>()
    val events: SharedFlow<ChatListEvent> = _events.asSharedFlow()

    private val currentUserId: String get() = auth.currentUser?.uid ?: ""
    private var searchJob: Job? = null

    init {
        observeChats()
        observeUnreadCount()
    }

    private fun observeChats() {
        viewModelScope.launch {
            combine(
                observeChatsUseCase(currentUserId),
                observeChatsUseCase.pinned(currentUserId)
            ) { chats, pinned ->
                _uiState.update { state ->
                    state.copy(
                        chats = chats.filter { !it.isPinned },
                        pinnedChats = pinned,
                        isLoading = false,
                        error = null
                    )
                }
            }.catch { e ->
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }.collect()
        }
    }

    private fun observeUnreadCount() {
        viewModelScope.launch {
            observeUnreadCountUseCase(currentUserId).collect { count ->
                _uiState.update { it.copy(totalUnreadCount = count) }
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query, isSearchActive = query.isNotBlank()) }
        searchJob?.cancel()
        if (query.isBlank()) {
            _uiState.update { it.copy(searchResults = emptyList()) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(300)
            searchMessagesUseCase.chats(currentUserId, query).onSuccess { results ->
                _uiState.update { it.copy(searchResults = results) }
            }
        }
    }

    fun onClearSearch() {
        _uiState.update { it.copy(searchQuery = "", searchResults = emptyList(), isSearchActive = false) }
    }

    fun onChatClicked(chat: Chat) {
        viewModelScope.launch {
            _events.emit(ChatListEvent.NavigateToChat(chat.id, chat.otherUserId))
        }
    }

    fun onOpenChat(otherUserId: String) {
        viewModelScope.launch {
            getOrCreateChatUseCase(currentUserId, otherUserId).onSuccess { chat ->
                _events.emit(ChatListEvent.NavigateToChat(chat.id, otherUserId))
            }.onFailure { e ->
                _events.emit(ChatListEvent.ShowError(e.message ?: "Failed to open chat"))
            }
        }
    }

    fun onPinChat(chatId: String, isPinned: Boolean) {
        viewModelScope.launch {
            if (isPinned) {
                pinChatUseCase.unpin(chatId, currentUserId)
            } else {
                pinChatUseCase.pin(chatId, currentUserId)
            }
            _events.emit(ChatListEvent.ChatPinned)
        }
    }

    fun onArchiveChat(chatId: String) {
        viewModelScope.launch {
            archiveChatUseCase.archive(chatId, currentUserId)
            _events.emit(ChatListEvent.ChatArchived)
        }
    }
}
