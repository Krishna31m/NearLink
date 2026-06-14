package com.nearlink.features.profile.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.nearlink.features.profile.domain.model.UserProfile
import com.nearlink.features.profile.domain.repository.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val profile: UserProfile? = null,
    val isLoading: Boolean = false,
    val isMyProfile: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val repository: ProfileRepository,
    private val auth: FirebaseAuth
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    fun loadProfile(userId: String?) {
        val currentUid = auth.currentUser?.uid ?: return
        val targetUid = userId ?: currentUid
        val isMe = targetUid == currentUid
        
        _uiState.update { it.copy(isLoading = true, isMyProfile = isMe) }
        
        viewModelScope.launch {
            repository.observeProfile(targetUid).collect { result ->
                result.onSuccess { profile ->
                    _uiState.update { it.copy(profile = profile, isLoading = false, error = null) }
                }.onFailure { e ->
                    _uiState.update { it.copy(isLoading = false, error = e.message, profile = null) }
                }
            }
        }
    }

    fun saveProfile(
        username: String,
        fullName: String,
        bio: String,
        age: String,
        gender: com.nearlink.features.profile.domain.model.Gender,
        city: String,
        collegeJob: String,
        status: com.nearlink.features.profile.domain.model.RelationshipStatus,
        profileImageUri: android.net.Uri?,
        onSuccess: () -> Unit
    ) {
        val uid = auth.currentUser?.uid ?: return
        
        _uiState.update { it.copy(isLoading = true) }
        
        viewModelScope.launch {
            try {
                var profileImageUrl = ""
                if (profileImageUri != null) {
                    profileImageUrl = repository.uploadProfileImage(uid, profileImageUri).getOrThrow()
                }

                val profile = UserProfile(
                    uid = uid,
                    username = username,
                    fullName = fullName,
                    bio = bio,
                    age = age.toIntOrNull() ?: 0,
                    gender = gender,
                    city = city,
                    collegeOrJob = collegeJob,
                    relationshipStatus = status,
                    profileImageUrl = profileImageUrl
                )

                repository.saveProfile(profile).getOrThrow()
                _uiState.update { it.copy(isLoading = false, profile = profile) }
                onSuccess()
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }
}
