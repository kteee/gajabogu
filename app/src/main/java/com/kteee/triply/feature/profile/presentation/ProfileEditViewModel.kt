package com.kteee.triply.feature.profile.presentation

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kteee.triply.feature.profile.domain.ReauthRequiredException
import com.kteee.triply.feature.profile.domain.usecase.DeleteAccountUseCase
import com.kteee.triply.feature.profile.domain.usecase.GetAvatarColorUseCase
import com.kteee.triply.feature.profile.domain.usecase.GetCachedAvatarColorUseCase
import com.kteee.triply.feature.profile.domain.usecase.GetProfileUseCase
import com.kteee.triply.feature.profile.domain.usecase.ReauthenticateAndDeleteAccountUseCase
import com.kteee.triply.feature.profile.domain.usecase.UpdateProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileEditViewModel @Inject constructor(
    getProfileUseCase: GetProfileUseCase,
    private val getAvatarColorUseCase: GetAvatarColorUseCase,
    getCachedAvatarColorUseCase: GetCachedAvatarColorUseCase,
    private val updateProfileUseCase: UpdateProfileUseCase,
    private val deleteAccountUseCase: DeleteAccountUseCase,
    private val reauthenticateAndDeleteAccountUseCase: ReauthenticateAndDeleteAccountUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        // 캐시된 색을 초기값으로 — 첫 그림 시점부터 진짜 색 (mint 깜빡임 방지)
        ProfileEditUiState(avatarColor = getCachedAvatarColorUseCase())
    )
    val uiState: StateFlow<ProfileEditUiState> = _uiState.asStateFlow()

    private val _events = Channel<ProfileEditEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        getProfileUseCase()?.let { profile ->
            // Google 로그인이 자동으로 채운 프로필 사진은 무시 — 본인이 직접 업로드한 사진만 표시
            // (홈 아이콘처럼 색 + 이니셜로 통일하기 위함)
            val customPhotoUrl = profile.photoUrl?.takeUnless { url ->
                url.contains("googleusercontent.com") || url.contains("googleapis.com/oauth")
            }
            _uiState.update {
                it.copy(
                    nickname = profile.displayName,
                    email = profile.email,
                    existingPhotoUrl = customPhotoUrl,
                )
            }
        }
        viewModelScope.launch {
            val color = getAvatarColorUseCase()
            _uiState.update { it.copy(avatarColor = color) }
        }
    }

    fun onNicknameChange(value: String) =
        _uiState.update { it.copy(nickname = value) }

    fun onPhotoSelected(uri: Uri) =
        _uiState.update { it.copy(newPhotoUri = uri, photoRemoved = false) }

    fun onPhotoCleared() =
        _uiState.update {
            it.copy(
                newPhotoUri = null,
                existingPhotoUrl = null,
                photoRemoved = true,
            )
        }

    fun save() {
        val state = _uiState.value
        if (!state.isValid || state.isSaving) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            updateProfileUseCase(
                displayName = state.nickname.trim(),
                photoUri = state.newPhotoUri,
                removePhoto = state.photoRemoved && state.newPhotoUri == null,
            ).onSuccess {
                _uiState.update { it.copy(isSaving = false) }
                _events.send(ProfileEditEvent.Saved)
            }.onFailure { e ->
                _uiState.update {
                    it.copy(isSaving = false, error = e.message ?: "저장에 실패했어요")
                }
            }
        }
    }

    fun deleteAccount() {
        if (_uiState.value.isDeleting) return

        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true, error = null) }
            deleteAccountUseCase().onSuccess {
                _events.send(ProfileEditEvent.Deleted)
            }.onFailure { e ->
                if (e is ReauthRequiredException) {
                    // 토큰이 stale — 재인증 필요. isDeleting은 유지해서 사용자가 다시 누르지 못하게.
                    _events.send(ProfileEditEvent.RequireReauth)
                } else {
                    _uiState.update {
                        it.copy(isDeleting = false, error = e.message ?: "탈퇴에 실패했어요")
                    }
                }
            }
        }
    }

    fun deleteAccountAfterReauth(googleIdToken: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true, error = null) }
            reauthenticateAndDeleteAccountUseCase(googleIdToken).onSuccess {
                _events.send(ProfileEditEvent.Deleted)
            }.onFailure { e ->
                _uiState.update {
                    it.copy(isDeleting = false, error = e.message ?: "탈퇴에 실패했어요")
                }
            }
        }
    }

    fun onReauthCancelled() {
        _uiState.update { it.copy(isDeleting = false) }
    }

    fun onReauthFailed(message: String?) {
        _uiState.update {
            it.copy(isDeleting = false, error = message ?: "재인증에 실패했어요")
        }
    }
}
