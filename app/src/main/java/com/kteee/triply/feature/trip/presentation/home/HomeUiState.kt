package com.kteee.triply.feature.trip.presentation.home

import com.kteee.triply.feature.trip.domain.model.Trip

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Success(val trips: List<Trip>) : HomeUiState
    data class Error(val message: String) : HomeUiState
}
