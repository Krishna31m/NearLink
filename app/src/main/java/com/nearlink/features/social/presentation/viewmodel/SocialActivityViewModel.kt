package com.nearlink.features.social.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nearlink.features.social.domain.model.*
import com.nearlink.features.social.domain.usecase.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SocialActivityUiState(
    val activities: List<SocialActivity> = emptyList(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val hasMore: Boolean = false,
    val isLoadingMore: Boolean = false,
    val unreadCount: Int = 0,
    val error: String? = null
)

sealed class SocialActivityEvent {
    data class ShowSnackbar(val message: String) : SocialActivityEvent()
    data class NavigateToProfile(val userId: String) : SocialActivityEvent()
}

@HiltViewModel
class SocialActivityViewModel @Inject constructor(
    private val getSocialActivityUseCase: GetSocialActivityUseCase,
    private val observeUnreadActivityCountUseCase: ObserveUnreadActivityCountUseCase,
    private val markAllActivitiesAsReadUseCase: MarkAllActivitiesAsReadUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(SocialActivityUiState())
    val uiState: StateFlow<SocialActivityUiState> = _uiState.asStateFlow()

    private val _events = Channel<SocialActivityEvent>(Channel.BUFFERED)
    val events: Flow<SocialActivityEvent> = _events.receiveAsFlow()

    private var nextPageToken: String? = null

    init {
        loadActivity()
        observeUnreadCount()
    }

    private fun observeUnreadCount() {
        viewModelScope.launch {
            observeUnreadActivityCountUseCase()
                .catch { }
                .collect { count -> _uiState.update { it.copy(unreadCount = count) } }
        }
    }

    fun loadActivity() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            nextPageToken = null
            getSocialActivityUseCase()
                .onSuccess { result ->
                    nextPageToken = result.nextPageToken
                    _uiState.update {
                        it.copy(activities = result.items, isLoading = false, isRefreshing = false, hasMore = result.hasMore)
                    }
                }
                .onFailure { e -> _uiState.update { it.copy(error = e.message, isLoading = false, isRefreshing = false) } }
        }
    }

    fun loadMore() {
        val state = _uiState.value
        if (state.isLoadingMore || !state.hasMore) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            getSocialActivityUseCase(nextPageToken)
                .onSuccess { result ->
                    nextPageToken = result.nextPageToken
                    _uiState.update {
                        it.copy(activities = it.activities + result.items, isLoadingMore = false, hasMore = result.hasMore)
                    }
                }
                .onFailure { _uiState.update { it.copy(isLoadingMore = false) } }
        }
    }

    fun markAllRead() {
        viewModelScope.launch {
            markAllActivitiesAsReadUseCase()
                .onFailure { e -> _events.send(SocialActivityEvent.ShowSnackbar(e.message ?: "Error")) }
        }
    }

    fun navigateToProfile(userId: String) {
        viewModelScope.launch { _events.send(SocialActivityEvent.NavigateToProfile(userId)) }
    }

    fun refresh() {
        _uiState.update { it.copy(isRefreshing = true) }
        loadActivity()
    }

    fun dismissError() { _uiState.update { it.copy(error = null) } }
}

class MarkAllActivitiesAsReadUseCase @Inject constructor(
    private val socialRepository: com.nearlink.features.social.domain.repository.SocialRepository
) {
    suspend operator fun invoke(): Result<Unit> = socialRepository.markAllActivitiesAsRead()
}
