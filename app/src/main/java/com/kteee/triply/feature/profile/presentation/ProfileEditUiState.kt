package com.kteee.triply.feature.profile.presentation

import android.net.Uri

data class ProfileEditUiState(
    val nickname: String = "",
    val email: String? = null,
    val existingPhotoUrl: String? = null,
    val newPhotoUri: Uri? = null,
    /** 사용자가 사진 삭제를 눌렀는지 — 저장 시 photoUrl을 비울지 결정 */
    val photoRemoved: Boolean = false,
    val avatarColor: String? = null,
    val isSaving: Boolean = false,
    val isDeleting: Boolean = false,
    val error: String? = null,
) {
    val hasPhoto: Boolean
        get() = newPhotoUri != null || (!existingPhotoUrl.isNullOrBlank())

    val isValid: Boolean
        get() = nickname.isNotBlank()
}

sealed interface ProfileEditEvent {
    data object Saved : ProfileEditEvent
    data object Deleted : ProfileEditEvent
    data object RequireReauth : ProfileEditEvent
}
