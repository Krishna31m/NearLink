package com.nearlink.features.nearby.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nearlink.features.nearby.domain.model.*
import com.nearlink.features.nearby.domain.usecase.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FilterUiState(
    val filter: NearbyFilter = NearbyFilter(),
    val preferences: DiscoveryPreferences? = null,
    val availableInterests: List<String> = listOf(
        "Music", "Travel", "Gaming", "Fitness", "Art", "Food",
        "Tech", "Books", "Movies", "Sports", "Photography", "Hiking",
        "Dancing", "Yoga", "Coffee", "Fashion", "Coding", "Cooking"
    ),
    val isLoading: Boolean = false,
    val saved: Boolean = false
)

sealed class FilterAction {
    data class SetRadius(val radius: DiscoveryRadius) : FilterAction()
    data class SetMinAge(val age: Int) : FilterAction()
    data class SetMaxAge(val age: Int) : FilterAction()
    val onlineOnlyToggle: Boolean = false
    data class ToggleOnlineOnly(val value: Boolean) : FilterAction()
    data class ToggleInterest(val interest: String) : FilterAction()
    object SaveFilter : FilterAction()
    object ResetFilter : FilterAction()
}

@HiltViewModel
class DiscoveryFilterViewModel @Inject constructor(
    private val radiusFilterUseCase: RadiusFilterUseCase,
    private val getDiscoveryPreferencesUseCase: GetDiscoveryPreferencesUseCase,
    private val updateDiscoveryPreferencesUseCase: UpdateDiscoveryPreferencesUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(FilterUiState())
    val uiState: StateFlow<FilterUiState> = _uiState.asStateFlow()

    fun onAction(action: FilterAction) {
        when (action) {
            is FilterAction.SetRadius -> {
                val updated = _uiState.value.filter.copy(radius = action.radius)
                _uiState.update { it.copy(filter = updated) }
            }
            is FilterAction.SetMinAge -> {
                val updated = _uiState.value.filter.copy(minAge = action.age)
                _uiState.update { it.copy(filter = updated) }
            }
            is FilterAction.SetMaxAge -> {
                val updated = _uiState.value.filter.copy(maxAge = action.age)
                _uiState.update { it.copy(filter = updated) }
            }
            is FilterAction.ToggleOnlineOnly -> {
                val updated = _uiState.value.filter.copy(showOnlineOnly = action.value)
                _uiState.update { it.copy(filter = updated) }
            }
            is FilterAction.ToggleInterest -> {
                val current = _uiState.value.filter.interests.toMutableList()
                if (action.interest in current) current.remove(action.interest)
                else current.add(action.interest)
                val updated = _uiState.value.filter.copy(interests = current)
                _uiState.update { it.copy(filter = updated) }
            }
            FilterAction.SaveFilter -> saveFilter()
            FilterAction.ResetFilter -> _uiState.update { it.copy(filter = NearbyFilter()) }
        }
    }

    private fun saveFilter() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            radiusFilterUseCase(_uiState.value.filter.radius)
            _uiState.update { it.copy(isLoading = false, saved = true) }
        }
    }
}
