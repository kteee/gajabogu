package com.kteee.triply.feature.trip.presentation.create

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kteee.triply.core.navigation.Screen
import com.kteee.triply.feature.trip.domain.usecase.CreateTripUseCase
import com.kteee.triply.feature.trip.domain.usecase.GetTripByIdUseCase
import com.kteee.triply.feature.trip.domain.usecase.UpdateTripUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@HiltViewModel
class CreateTripViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val createTripUseCase: CreateTripUseCase,
    private val updateTripUseCase: UpdateTripUseCase,
    private val getTripByIdUseCase: GetTripByIdUseCase,
) : ViewModel() {

    private val tripDateFormatter = DateTimeFormatter.ofPattern("yyyy.MM.dd")

    /** EditTrip 라우트로 진입했으면 tripId 추출, CreateTrip이면 null */
    private val editingTripId: String? = runCatching {
        savedStateHandle.toRoute<Screen.EditTrip>().tripId
    }.getOrNull()

    private val _uiState = MutableStateFlow(CreateTripUiState(isEditMode = editingTripId != null))
    val uiState: StateFlow<CreateTripUiState> = _uiState.asStateFlow()

    private val _events = Channel<CreateTripEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        if (editingTripId != null) loadExistingTrip(editingTripId)
    }

    private fun loadExistingTrip(id: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            getTripByIdUseCase(id)
                .onSuccess { trip ->
                    _uiState.update {
                        it.copy(
                            tripName = trip.name,
                            destination = trip.destination,
                            startDate = runCatching {
                                LocalDate.parse(trip.startDate, tripDateFormatter)
                            }.getOrNull(),
                            endDate = runCatching {
                                LocalDate.parse(trip.endDate, tripDateFormatter)
                            }.getOrNull(),
                            existingCoverImageUrl = trip.coverImageUrl,
                            description = trip.description ?: "",
                            isLoading = false,
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(isLoading = false, error = e.message ?: "여행 정보를 불러오지 못했어요")
                    }
                }
        }
    }

    fun onTripNameChange(value: String) = _uiState.update { it.copy(tripName = value) }
    fun onDestinationChange(value: String) = _uiState.update { it.copy(destination = value) }
    fun onDescriptionChange(value: String) = _uiState.update { it.copy(description = value) }
    fun onStartDateChange(date: LocalDate) = _uiState.update { it.copy(startDate = date) }
    fun onEndDateChange(date: LocalDate) = _uiState.update { it.copy(endDate = date) }
    fun onDateRangeChange(start: LocalDate, end: LocalDate) =
        _uiState.update { it.copy(startDate = start, endDate = end) }
    fun onCoverImageSelected(uri: Uri) =
        _uiState.update { it.copy(coverImageUri = uri, coverImageRemoved = false) }
    fun onCoverImageRemoved() =
        _uiState.update { it.copy(coverImageUri = null, coverImageRemoved = true) }

    fun saveTrip() {
        val state = _uiState.value
        if (!state.isValid) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val startStr = state.startDate!!.format(tripDateFormatter)
            val endStr = state.endDate!!.format(tripDateFormatter)

            val descriptionOrNull = state.description.trim().takeIf { it.isNotEmpty() }
            val result: Result<*> = if (editingTripId != null) {
                updateTripUseCase(
                    id = editingTripId,
                    name = state.tripName,
                    destination = state.destination,
                    startDate = startStr,
                    endDate = endStr,
                    newCoverImageUri = state.coverImageUri,
                    removeCover = state.coverImageRemoved && state.coverImageUri == null,
                    description = descriptionOrNull,
                )
            } else {
                createTripUseCase(
                    name = state.tripName,
                    destination = state.destination,
                    startDate = startStr,
                    endDate = endStr,
                    coverImageUri = state.coverImageUri,
                    description = descriptionOrNull,
                )
            }

            result
                .onSuccess { _events.send(CreateTripEvent.NavigateBack) }
                .onFailure { e ->
                    _uiState.update { it.copy(isLoading = false, error = e.message ?: "오류가 발생했어요") }
                }
        }
    }

    /** 기존 코드 호환용 — CreateTripScreen이 이 이름으로 호출 */
    fun createTrip() = saveTrip()
}
