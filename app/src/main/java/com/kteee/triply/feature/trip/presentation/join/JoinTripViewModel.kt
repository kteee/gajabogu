package com.kteee.triply.feature.trip.presentation.join

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kteee.triply.core.navigation.Screen
import com.kteee.triply.feature.trip.domain.usecase.AcceptInviteUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface JoinTripUiState {
    data object Loading : JoinTripUiState
    data class Success(val tripId: String) : JoinTripUiState
    data class Error(val message: String) : JoinTripUiState
}

@HiltViewModel
class JoinTripViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val acceptInviteUseCase: AcceptInviteUseCase,
) : ViewModel() {

    private val token: String = savedStateHandle.toRoute<Screen.JoinTrip>().token

    private val _uiState = MutableStateFlow<JoinTripUiState>(JoinTripUiState.Loading)
    val uiState: StateFlow<JoinTripUiState> = _uiState.asStateFlow()

    init {
        joinTrip()
    }

    fun joinTrip() {
        _uiState.value = JoinTripUiState.Loading
        viewModelScope.launch {
            acceptInviteUseCase(token)
                .onSuccess { tripId -> _uiState.value = JoinTripUiState.Success(tripId) }
                .onFailure { e ->
                    _uiState.value = JoinTripUiState.Error(e.message ?: "초대를 처리할 수 없어요")
                }
        }
    }
}
