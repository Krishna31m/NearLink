package com.nearlink.features.chat.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.net.Uri
import com.google.firebase.auth.FirebaseAuth
import com.nearlink.features.chat.domain.model.*
import com.nearlink.features.chat.domain.usecase.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChatDetailUiState(
    val chat: Chat? = null,
    val messages: List<Message> = emptyList(),
    val otherUserPresence: UserPresence? = null,
    val isTyping: Boolean = false,
    val typingUserId: String? = null,
    val isLoading: Boolean = true,
    val isSending: Boolean = false,
    val error: String? = null,
    val replyToMessage: Message? = null,
    val selectedMessages: Set<String> = emptySet(),
    val isSelectionMode: Boolean = false,
    val inputText: String = "",
    val mediaPickerVisible: Boolean = false,
    val isRecordingVoice: Boolean = false,
    val showEmojiPicker: Boolean = false
)

sealed class ChatDetailEvent {
    data class ShowError(val message: String) : ChatDetailEvent()
    data class MessageSent(val message: Message) : ChatDetailEvent()
    data class NavigateToMediaViewer(val url: String, val messageId: String) : ChatDetailEvent()
    object ScrollToBottom : ChatDetailEvent()
    object MessageDeleted : ChatDetailEvent()
    object ReactionAdded : ChatDetailEvent()
}

@HiltViewModel
class ChatDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val sendMessageUseCase: SendMessageUseCase,
    private val receiveMessagesUseCase: ReceiveMessagesUseCase,
    private val typingStatusUseCase: TypingStatusUseCase,
    private val presenceUseCase: PresenceUseCase,
    private val markSeenUseCase: MarkSeenUseCase,
    private val deleteMessageUseCase: DeleteMessageUseCase,
    private val messageReactionUseCase: MessageReactionUseCase,
    private val retryMessageUseCase: RetryMessageUseCase,
    private val auth: FirebaseAuth,
    private val securityUtils: com.nearlink.core.utils.SecurityUtils
) : ViewModel() {

    val chatId: String = savedStateHandle["chatId"] ?: ""
    val otherUserId: String = savedStateHandle["otherUserId"] ?: ""

    private val _uiState = MutableStateFlow(ChatDetailUiState())
    val uiState: StateFlow<ChatDetailUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<ChatDetailEvent>()
    val events: SharedFlow<ChatDetailEvent> = _events.asSharedFlow()

    val currentUserId: String get() = auth.currentUser?.uid ?: ""
    private var typingJob: Job? = null

    init {
        observeMessages()
        observeTypingStatus()
        observePresence()
        markAsSeen()
    }

    private fun observeMessages() {
        viewModelScope.launch {
            receiveMessagesUseCase(chatId).collect { messages ->
                _uiState.update { it.copy(messages = messages, isLoading = false) }
                markAsSeen()
            }
        }
    }

    private fun observeTypingStatus() {
        viewModelScope.launch {
            typingStatusUseCase.observe(chatId, currentUserId).collect { status ->
                _uiState.update {
                    it.copy(
                        isTyping = status?.isTyping == true,
                        typingUserId = status?.userId
                    )
                }
            }
        }
    }

    private fun observePresence() {
        viewModelScope.launch {
            presenceUseCase.observe(otherUserId).collect { presence ->
                _uiState.update { it.copy(otherUserPresence = presence) }
            }
        }
    }

    private fun markAsSeen() {
        viewModelScope.launch {
            markSeenUseCase(chatId, currentUserId)
        }
    }

    fun onInputTextChanged(text: String) {
        _uiState.update { it.copy(inputText = text) }
        handleTypingIndicator(text.isNotBlank())
    }

    private fun handleTypingIndicator(isTyping: Boolean) {
        typingJob?.cancel()
        typingJob = viewModelScope.launch {
            typingStatusUseCase.setTyping(chatId, currentUserId, isTyping)
            if (isTyping) {
                delay(3000)
                typingStatusUseCase.setTyping(chatId, currentUserId, false)
            }
        }
    }

    fun onSendText() {
        val rawText = _uiState.value.inputText.trim()
        if (rawText.isBlank()) return
        val text = securityUtils.sanitizeInput(rawText)
        val replyTo = _uiState.value.replyToMessage

        _uiState.update { it.copy(inputText = "", replyToMessage = null, isSending = true) }
        typingJob?.cancel()

        viewModelScope.launch {
            typingStatusUseCase.setTyping(chatId, currentUserId, false)
            sendMessageUseCase.sendText(chatId, currentUserId, otherUserId, text, replyTo?.id)
                .onSuccess { msg ->
                    _uiState.update { it.copy(isSending = false) }
                    _events.emit(ChatDetailEvent.MessageSent(msg))
                    _events.emit(ChatDetailEvent.ScrollToBottom)
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isSending = false) }
                    _events.emit(ChatDetailEvent.ShowError(e.message ?: "Failed to send"))
                }
        }
    }

    fun onSendImage(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSending = true, mediaPickerVisible = false) }
            sendMessageUseCase.sendImage(chatId, currentUserId, otherUserId, uri)
                .onSuccess { msg ->
                    _uiState.update { it.copy(isSending = false) }
                    _events.emit(ChatDetailEvent.MessageSent(msg))
                    _events.emit(ChatDetailEvent.ScrollToBottom)
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isSending = false) }
                    _events.emit(ChatDetailEvent.ShowError(e.message ?: "Failed to send image"))
                }
        }
    }

    fun onSendVoice(path: String, durationMs: Long, waveform: List<Int>) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSending = true, isRecordingVoice = false) }
            sendMessageUseCase.sendVoice(chatId, currentUserId, otherUserId, path, durationMs, waveform)
                .onSuccess { msg ->
                    _uiState.update { it.copy(isSending = false) }
                    _events.emit(ChatDetailEvent.MessageSent(msg))
                    _events.emit(ChatDetailEvent.ScrollToBottom)
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isSending = false) }
                    _events.emit(ChatDetailEvent.ShowError(e.message ?: "Failed to send voice"))
                }
        }
    }

    fun onReplyToMessage(message: Message) {
        _uiState.update { it.copy(replyToMessage = message) }
    }

    fun onCancelReply() {
        _uiState.update { it.copy(replyToMessage = null) }
    }

    fun onDeleteMessageForMe(messageId: String) {
        viewModelScope.launch {
            deleteMessageUseCase.forMe(messageId, chatId, currentUserId)
                .onSuccess { _events.emit(ChatDetailEvent.MessageDeleted) }
                .onFailure { e -> _events.emit(ChatDetailEvent.ShowError(e.message ?: "Delete failed")) }
        }
    }

    fun onDeleteMessageForEveryone(messageId: String) {
        viewModelScope.launch {
            deleteMessageUseCase.forEveryone(messageId, chatId, currentUserId)
                .onSuccess { _events.emit(ChatDetailEvent.MessageDeleted) }
                .onFailure { e -> _events.emit(ChatDetailEvent.ShowError(e.message ?: "Delete failed")) }
        }
    }

    fun onAddReaction(messageId: String, emoji: String) {
        viewModelScope.launch {
            messageReactionUseCase.add(messageId, chatId, currentUserId, emoji)
                .onSuccess { _events.emit(ChatDetailEvent.ReactionAdded) }
        }
    }

    fun onRemoveReaction(messageId: String) {
        viewModelScope.launch {
            messageReactionUseCase.remove(messageId, chatId, currentUserId)
        }
    }

    fun onRetryMessage(messageId: String) {
        viewModelScope.launch {
            retryMessageUseCase(messageId)
        }
    }

    fun onToggleMediaPicker() {
        _uiState.update { it.copy(mediaPickerVisible = !it.mediaPickerVisible, showEmojiPicker = false) }
    }

    fun onToggleEmojiPicker() {
        _uiState.update { it.copy(showEmojiPicker = !it.showEmojiPicker, mediaPickerVisible = false) }
    }

    fun onStartVoiceRecording() {
        _uiState.update { it.copy(isRecordingVoice = true) }
    }

    fun onCancelVoiceRecording() {
        _uiState.update { it.copy(isRecordingVoice = false) }
    }

    fun onImageClicked(message: Message) {
        viewModelScope.launch {
            message.mediaUrl?.let { url ->
                _events.emit(ChatDetailEvent.NavigateToMediaViewer(url, message.id))
            }
        }
    }

    fun onLongPressMessage(messageId: String) {
        _uiState.update {
            val newSelected = if (it.selectedMessages.contains(messageId)) {
                it.selectedMessages - messageId
            } else {
                it.selectedMessages + messageId
            }
            it.copy(
                selectedMessages = newSelected,
                isSelectionMode = newSelected.isNotEmpty()
            )
        }
    }

    fun onClearSelection() {
        _uiState.update { it.copy(selectedMessages = emptySet(), isSelectionMode = false) }
    }

    override fun onCleared() {
        super.onCleared()
        viewModelScope.launch {
            typingStatusUseCase.setTyping(chatId, currentUserId, false)
        }
    }
}
