package com.nearlink.features.social.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nearlink.features.social.data.repository.FeedRepository
import com.nearlink.features.social.domain.model.Post
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FeedUiState(
    val posts: List<Post> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val hasMore: Boolean = true,
    val error: String? = null
)

sealed class FeedEvent {
    data class ShowError(val message: String) : FeedEvent()
    data object PostCreated : FeedEvent()
}

@HiltViewModel
class FeedViewModel @Inject constructor(
    private val repository: FeedRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FeedUiState())
    val uiState: StateFlow<FeedUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<FeedEvent>()
    val events = _events.asSharedFlow()

    private var lastDocId: String? = null

    init {
        loadFeed()
    }

    fun loadFeed(isRefresh: Boolean = false) {
        if (isRefresh) {
            lastDocId = null
            _uiState.update { it.copy(isRefreshing = true, posts = emptyList()) }
        } else {
            if (!_uiState.value.hasMore || _uiState.value.isLoading) return
            _uiState.update { it.copy(isLoading = true) }
        }

        viewModelScope.launch {
            repository.getHomeFeed(lastDocId).collect { result ->
                result.onSuccess { page ->
                    lastDocId = page.lastDocumentId
                    _uiState.update { 
                        it.copy(
                            posts = if (isRefresh) page.posts else it.posts + page.posts,
                            isLoading = false,
                            isRefreshing = false,
                            hasMore = page.hasMore
                        )
                    }
                }.onFailure { e ->
                    _uiState.update { it.copy(isLoading = false, isRefreshing = false, error = e.message) }
                    _events.emit(FeedEvent.ShowError(e.message ?: "Failed to load feed"))
                }
            }
        }
    }

    fun toggleLike(postId: String) {
        viewModelScope.launch {
            repository.toggleLike(postId).onFailure { e ->
                _events.emit(FeedEvent.ShowError("Action failed"))
            }
        }
    }

    fun createPost(caption: String, imageUris: List<android.net.Uri>, location: String = "") {
        if (imageUris.isEmpty()) return
        
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val request = com.nearlink.features.social.domain.model.CreatePostRequest(
                imageUris = imageUris,
                caption = caption,
                location = location
            )
            repository.createPost(request).onSuccess {
                _events.emit(FeedEvent.PostCreated)
                loadFeed(isRefresh = true)
            }.onFailure { e ->
                _events.emit(FeedEvent.ShowError(e.message ?: "Failed to create post"))
            }
            _uiState.update { it.copy(isLoading = false) }
        }
    }
}
