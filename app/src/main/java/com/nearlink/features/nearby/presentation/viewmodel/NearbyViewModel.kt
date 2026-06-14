package com.nearlink.features.nearby.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.nearlink.features.nearby.domain.model.*
import com.nearlink.features.nearby.domain.usecase.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NearbyUiState(
    val isLoading: Boolean = false,
    val nearbyUsers: List<NearbyUser> = emptyList(),
    val filter: NearbyFilter = NearbyFilter(),
    val discoveryMode: DiscoveryMode = DiscoveryMode.MAP,
    val visibilityState: VisibilityState = VisibilityState.EVERYONE,
    val locationPermissionGranted: Boolean = false,
    val gpsEnabled: Boolean = false,
    val isTracking: Boolean = false,
    val error: String? = null,
    val currentUserLat: Double = 0.0,
    val currentUserLon: Double = 0.0,
    val preferences: DiscoveryPreferences? = null,
    val onlinePresence: Map<String, Boolean> = emptyMap()
)

sealed class NearbyEvent {
    object LocationPermissionRequired : NearbyEvent()
    object BackgroundPermissionRequired : NearbyEvent()
    object GpsDisabled : NearbyEvent()
    data class Error(val message: String) : NearbyEvent()
    data class FriendRequestSent(val userId: String) : NearbyEvent()
    data class UserBlocked(val userId: String) : NearbyEvent()
    data class NavigateToChat(val userId: String) : NearbyEvent()
    data class NavigateToProfile(val userId: String) : NearbyEvent()
}

sealed class NearbyAction {
    data class SetDiscoveryMode(val mode: DiscoveryMode) : NearbyAction()
    data class SetFilter(val filter: NearbyFilter) : NearbyAction()
    data class SetRadius(val radius: DiscoveryRadius) : NearbyAction()
    data class SetVisibility(val state: VisibilityState) : NearbyAction()
    data class SendFriendRequest(val userId: String) : NearbyAction()
    data class BlockUser(val userId: String) : NearbyAction()
    data class OpenChat(val userId: String) : NearbyAction()
    data class OpenProfile(val userId: String) : NearbyAction()
    data class UpdateLocation(val lat: Double, val lon: Double) : NearbyAction()
    object StartTracking : NearbyAction()
    object StopTracking : NearbyAction()
    object ClearError : NearbyAction()
    data class PermissionsGranted(val background: Boolean) : NearbyAction()
}

@HiltViewModel
class NearbyViewModel @Inject constructor(
    private val getNearbyUsersUseCase: GetNearbyUsersUseCase,
    private val updateLocationUseCase: UpdateLocationUseCase,
    private val toggleVisibilityUseCase: ToggleVisibilityUseCase,
    private val radiusFilterUseCase: RadiusFilterUseCase,
    private val sendFriendRequestUseCase: SendFriendRequestUseCase,
    private val blockNearbyUserUseCase: BlockNearbyUserUseCase,
    private val getDiscoveryPreferencesUseCase: GetDiscoveryPreferencesUseCase,
    private val updateDiscoveryPreferencesUseCase: UpdateDiscoveryPreferencesUseCase,
    private val observeOnlinePresenceUseCase: ObserveOnlinePresenceUseCase,
    private val auth: FirebaseAuth
) : ViewModel() {

    private val _uiState = MutableStateFlow(NearbyUiState())
    val uiState: StateFlow<NearbyUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<NearbyEvent>()
    val events: SharedFlow<NearbyEvent> = _events.asSharedFlow()

    private var nearbyUsersJob: kotlinx.coroutines.Job? = null
    private var onlinePresenceJob: kotlinx.coroutines.Job? = null

    init {
        loadPreferences()
    }

    fun onAction(action: NearbyAction) {
        when (action) {
            is NearbyAction.SetDiscoveryMode -> setMode(action.mode)
            is NearbyAction.SetFilter -> applyFilter(action.filter)
            is NearbyAction.SetRadius -> setRadius(action.radius)
            is NearbyAction.SetVisibility -> setVisibility(action.state)
            is NearbyAction.SendFriendRequest -> sendFriendRequest(action.userId)
            is NearbyAction.BlockUser -> blockUser(action.userId)
            is NearbyAction.OpenChat -> viewModelScope.launch { _events.emit(NearbyEvent.NavigateToChat(action.userId)) }
            is NearbyAction.OpenProfile -> viewModelScope.launch { _events.emit(NearbyEvent.NavigateToProfile(action.userId)) }
            is NearbyAction.UpdateLocation -> onLocationUpdated(action.lat, action.lon)
            is NearbyAction.StartTracking -> startTracking()
            is NearbyAction.StopTracking -> stopTracking()
            is NearbyAction.ClearError -> _uiState.update { it.copy(error = null) }
            is NearbyAction.PermissionsGranted -> onPermissionsGranted(action.background)
        }
    }

    private fun loadPreferences() {
        viewModelScope.launch {
            val uid = auth.currentUser?.uid ?: return@launch
            getDiscoveryPreferencesUseCase(uid).onSuccess { prefs ->
                _uiState.update { it.copy(preferences = prefs, visibilityState = prefs.visibilityState) }
            }
        }
    }

    private fun startTracking() {
        _uiState.update { it.copy(isTracking = true, isLoading = true) }
        startObservingNearbyUsers()
    }

    private fun stopTracking() {
        nearbyUsersJob?.cancel()
        onlinePresenceJob?.cancel()
        _uiState.update { it.copy(isTracking = false) }
    }

    private fun startObservingNearbyUsers() {
        nearbyUsersJob?.cancel()
        nearbyUsersJob = viewModelScope.launch {
            val filter = _uiState.value.filter
            getNearbyUsersUseCase(filter)
                .catch { e -> _uiState.update { it.copy(error = e.message, isLoading = false) } }
                .collect { users ->
                    _uiState.update { it.copy(nearbyUsers = users, isLoading = false) }
                    startObservingOnlinePresence(users.map { it.userId })
                }
        }
    }

    private fun startObservingOnlinePresence(userIds: List<String>) {
        onlinePresenceJob?.cancel()
        if (userIds.isEmpty()) return
        onlinePresenceJob = viewModelScope.launch {
            observeOnlinePresenceUseCase(userIds).collect { presence ->
                _uiState.update { it.copy(onlinePresence = presence) }
            }
        }
    }

    private fun onLocationUpdated(lat: Double, lon: Double) {
        _uiState.update { it.copy(currentUserLat = lat, currentUserLon = lon) }
        viewModelScope.launch {
            updateLocationUseCase(lat, lon, 10f)
        }
    }

    private fun setMode(mode: DiscoveryMode) {
        _uiState.update { it.copy(discoveryMode = mode) }
    }

    private fun applyFilter(filter: NearbyFilter) {
        _uiState.update { it.copy(filter = filter, isLoading = true) }
        startObservingNearbyUsers()
    }

    private fun setRadius(radius: DiscoveryRadius) {
        viewModelScope.launch {
            radiusFilterUseCase(radius)
            val newFilter = _uiState.value.filter.copy(radius = radius)
            _uiState.update { it.copy(filter = newFilter, isLoading = true) }
            startObservingNearbyUsers()
        }
    }

    private fun setVisibility(state: VisibilityState) {
        viewModelScope.launch {
            val result = toggleVisibilityUseCase(state)
            if (result.isSuccess) {
                _uiState.update { it.copy(visibilityState = state) }
            } else {
                _events.emit(NearbyEvent.Error(result.exceptionOrNull()?.message ?: "Failed to update visibility"))
            }
        }
    }

    private fun sendFriendRequest(userId: String) {
        viewModelScope.launch {
            val result = sendFriendRequestUseCase(userId)
            if (result.isSuccess) {
                _events.emit(NearbyEvent.FriendRequestSent(userId))
                _uiState.update { state ->
                    state.copy(
                        nearbyUsers = state.nearbyUsers.map { user ->
                            if (user.userId == userId) user.copy(friendStatus = FriendStatus.REQUEST_SENT)
                            else user
                        }
                    )
                }
            } else {
                _events.emit(NearbyEvent.Error("Failed to send friend request"))
            }
        }
    }

    private fun blockUser(userId: String) {
        viewModelScope.launch {
            val result = blockNearbyUserUseCase(userId)
            if (result.isSuccess) {
                _events.emit(NearbyEvent.UserBlocked(userId))
                _uiState.update { state ->
                    state.copy(nearbyUsers = state.nearbyUsers.filter { it.userId != userId })
                }
            } else {
                _events.emit(NearbyEvent.Error("Failed to block user"))
            }
        }
    }

    private fun onPermissionsGranted(backgroundGranted: Boolean) {
        _uiState.update { it.copy(locationPermissionGranted = true, gpsEnabled = true) }
        startTracking()
    }

    override fun onCleared() {
        super.onCleared()
        nearbyUsersJob?.cancel()
        onlinePresenceJob?.cancel()
    }
}
