package com.kteee.triply.feature.trip.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kteee.triply.feature.auth.domain.AuthRepository
import com.kteee.triply.feature.profile.domain.usecase.EnsureUserUseCase
import com.kteee.triply.feature.profile.domain.usecase.GetAvatarColorUseCase
import com.kteee.triply.feature.profile.domain.usecase.GetCachedAvatarColorUseCase
import com.kteee.triply.feature.profile.domain.usecase.GetProfileUseCase
import com.kteee.triply.feature.trip.domain.model.Trip
import com.kteee.triply.feature.trip.domain.usecase.DeleteTripUseCase
import com.kteee.triply.feature.trip.domain.usecase.GetTripsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getTripsUseCase: GetTripsUseCase,
    private val deleteTripUseCase: DeleteTripUseCase,
    private val getAvatarColorUseCase: GetAvatarColorUseCase,
    getCachedAvatarColorUseCase: GetCachedAvatarColorUseCase,
    private val ensureUserUseCase: EnsureUserUseCase,
    private val getProfileUseCase: GetProfileUseCase,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _userInitial = MutableStateFlow(computeInitial())
    val userInitial: StateFlow<String> = _userInitial.asStateFlow()

    // 캐시된 색이 있으면 즉시 사용 → 첫 그림 시점부터 진짜 색으로 표시 (mint 깜빡임 방지)
    private val _avatarColor = MutableStateFlow(getCachedAvatarColorUseCase())
    val avatarColor: StateFlow<String?> = _avatarColor.asStateFlow()

    private val _photoUrl = MutableStateFlow(computePhotoUrl())
    val photoUrl: StateFlow<String?> = _photoUrl.asStateFlow()

    init {
        loadTrips()
        viewModelScope.launch {
            // 색이 비어 있으면 (가입 hook 누락 케이스) 그 자리에서 ensureUser 한 번 시도 후 재읽기
            var color = getAvatarColorUseCase()
            if (color == null) {
                ensureUserUseCase()
                color = getAvatarColorUseCase()
            }
            _avatarColor.value = color
        }
    }

    /** 프로필(닉네임/사진) 변경 후 홈에 즉시 반영하기 위해 호출. */
    fun reloadProfile() {
        _userInitial.value = computeInitial()
        _photoUrl.value = computePhotoUrl()
    }

    private fun computeInitial(): String =
        authRepository.currentUserName?.firstOrNull()?.uppercaseChar()?.toString() ?: "?"

    private fun computePhotoUrl(): String? =
        getProfileUseCase()?.photoUrl?.takeUnless { url ->
            // Google 자동 사진은 무시 — 본인이 업로드한 사진만 표시
            url.contains("googleusercontent.com") || url.contains("googleapis.com/oauth")
        }

    fun loadTrips() {
        viewModelScope.launch {
            _uiState.value = HomeUiState.Loading
            getTripsUseCase()
                .onSuccess { trips ->
                    _uiState.value = HomeUiState.Success(trips)
                }
                .onFailure {
                    _uiState.value = HomeUiState.Success(emptyList())
                }
        }
    }

    /** 여행 삭제. 성공 시 silent로 리스트 갱신. */
    fun deleteTrip(id: String) {
        viewModelScope.launch {
            deleteTripUseCase(id).onSuccess { refreshTrips() }
        }
    }

    /** Loading 화면 깜빡임 없이 백그라운드 갱신 — refresh 신호 받을 때만 사용. */
    fun refreshTrips() {
        viewModelScope.launch {
            getTripsUseCase()
                .onSuccess { trips ->
                    _uiState.value = HomeUiState.Success(trips)
                }
                // 실패하면 기존 데이터 유지 (silent)
        }
    }

}
