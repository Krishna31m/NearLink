package com.nearlink.features.social.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nearlink.features.social.domain.model.*
import com.nearlink.features.social.domain.usecase.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SocialSearchUiState(
    val query: String = "",
    val results: List<UserProfile> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val hasMore: Boolean = false,
    val isLoadingMore: Boolean = false,
    val sendingRequestIds: Set<String> = emptySet(),
    val cancellingRequestIds: Set<String> = emptySet(),
    val relationshipStatuses: Map<String, RelationshipStatus> = emptyMap()
)

sealed class SocialSearchEvent {
    data class ShowSnackbar(val message: String) : SocialSearchEvent()
    data class NavigateToProfile(val userId: String) : SocialSearchEvent()
    data class RequestSent(val userName: String) : SocialSearchEvent()
}

@HiltViewModel
class SocialSearchViewModel @Inject constructor(
    private val searchUsersUseCase: SearchUsersUseCase,
    private val sendFriendRequestUseCase: SendFriendRequestUseCase,
    private val cancelFriendRequestUseCase: CancelFriendRequestUseCase,
    private val observeRelationshipStatusUseCase: ObserveRelationshipStatusUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(SocialSearchUiState())
    val uiState: StateFlow<SocialSearchUiState> = _uiState.asStateFlow()

    private val _events = Channel<SocialSearchEvent>(Channel.BUFFERED)
    val events: Flow<SocialSearchEvent> = _events.receiveAsFlow()

    private var searchJob: Job? = null
    private var nextPageToken: String? = null
    private val relationshipJobs = mutableMapOf<String, Job>()

    fun onQueryChanged(query: String) {
        _uiState.update { it.copy(query = query, results = if (query.isBlank()) emptyList() else it.results) }
        searchJob?.cancel()
        if (query.isBlank()) {
            _uiState.update { it.copy(results = emptyList(), isLoading = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(400)
            performSearch(query)
        }
    }

    private suspend fun performSearch(query: String) {
        _uiState.update { it.copy(isLoading = true, error = null) }
        nextPageToken = null
        searchUsersUseCase(query)
            .onSuccess { result ->
                nextPageToken = result.nextPageToken
                _uiState.update {
                    it.copy(
                        results = result.items,
                        isLoading = false,
                        hasMore = result.hasMore
                    )
                }
                result.items.forEach { observeRelationshipForUser(it.userId) }
            }
            .onFailure { e ->
                _uiState.update { it.copy(error = e.message, isLoading = false) }
            }
    }

    fun loadMore() {
        val state = _uiState.value
        if (state.isLoadingMore || !state.hasMore || state.query.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            searchUsersUseCase(state.query, nextPageToken)
                .onSuccess { result ->
                    nextPageToken = result.nextPageToken
                    _uiState.update {
                        it.copy(
                            results = it.results + result.items,
                            isLoadingMore = false,
                            hasMore = result.hasMore
                        )
                    }
                    result.items.forEach { observeRelationshipForUser(it.userId) }
                }
                .onFailure { _uiState.update { it.copy(isLoadingMore = false) } }
        }
    }

    private fun observeRelationshipForUser(userId: String) {
        if (relationshipJobs.containsKey(userId)) return
        val job = viewModelScope.launch {
            observeRelationshipStatusUseCase(userId)
                .catch { }
                .collect { status ->
                    _uiState.update {
                        it.copy(relationshipStatuses = it.relationshipStatuses + (userId to status))
                    }
                }
        }
        relationshipJobs[userId] = job
    }

    fun sendFriendRequest(userId: String, userName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(sendingRequestIds = it.sendingRequestIds + userId) }
            sendFriendRequestUseCase(userId)
                .onSuccess { _events.send(SocialSearchEvent.RequestSent(userName)) }
                .onFailure { e -> _events.send(SocialSearchEvent.ShowSnackbar(e.message ?: "Failed to send request")) }
            _uiState.update { it.copy(sendingRequestIds = it.sendingRequestIds - userId) }
        }
    }

    fun cancelRequest(requestId: String, userId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(cancellingRequestIds = it.cancellingRequestIds + userId) }
            cancelFriendRequestUseCase(requestId)
                .onSuccess { _events.send(SocialSearchEvent.ShowSnackbar("Request cancelled")) }
                .onFailure { e -> _events.send(SocialSearchEvent.ShowSnackbar(e.message ?: "Failed to cancel")) }
            _uiState.update { it.copy(cancellingRequestIds = it.cancellingRequestIds - userId) }
        }
    }

    fun navigateToProfile(userId: String) {
        viewModelScope.launch { _events.send(SocialSearchEvent.NavigateToProfile(userId)) }
    }

    override fun onCleared() {
        super.onCleared()
        relationshipJobs.values.forEach { it.cancel() }
    }
}
