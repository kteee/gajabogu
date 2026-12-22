package com.kteee.triply.feature.trip.presentation.detail

import com.kteee.triply.feature.trip.domain.model.Trip

enum class DetailTab(val label: String) {
    OVERVIEW("개요"),
    SCHEDULE("일정"),
    EXPENSE("경비"),
    ITEMS("준비물"),
    ATTACHMENTS("첨부파일"),
}

sealed interface TripDetailUiState {
    data object Loading : TripDetailUiState
    data class Success(
        val trip: Trip,
        val selectedTab: DetailTab = DetailTab.SCHEDULE,
        val selectedDayIndex: Int = 0,
    ) : TripDetailUiState
    data class Error(val message: String) : TripDetailUiState
}
