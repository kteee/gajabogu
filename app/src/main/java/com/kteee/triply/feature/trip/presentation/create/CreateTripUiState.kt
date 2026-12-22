package com.kteee.triply.feature.trip.presentation.create

import android.net.Uri
import java.time.LocalDate

data class CreateTripUiState(
    val tripName: String = "",
    val destination: String = "",
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    /** 사용자가 새로 picker에서 고른 사진 URI */
    val coverImageUri: Uri? = null,
    val description: String = "",
    /** 수정 모드에서 서버에 이미 저장돼 있는 커버 URL */
    val existingCoverImageUrl: String? = null,
    /** 수정 모드에서 사용자가 기존 커버를 X로 제거했는지 */
    val coverImageRemoved: Boolean = false,
    val isEditMode: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
) {
    val tripNameError: String?
        get() = if (tripName.length > 50) "여행 이름은 50자 이내로 입력해주세요" else null

    val destinationError: String?
        get() = if (destination.length > 100) "목적지는 100자 이내로 입력해주세요" else null

    val dateOrderError: String?
        get() = if (startDate != null && endDate != null && endDate.isBefore(startDate))
            "종료일은 시작일 이후여야 해요" else null

    val isValid: Boolean
        get() {
            val start = startDate ?: return false
            val end = endDate ?: return false
            return tripName.isNotBlank() && tripName.length <= 50
                    && destination.isNotBlank() && destination.length <= 100
                    && !end.isBefore(start)
        }

    /** 화면에 보여줄 커버 — 새 사진 우선, 없으면 기존 URL (제거 안 했을 때) */
    val displayCoverModel: Any?
        get() = when {
            coverImageUri != null -> coverImageUri
            existingCoverImageUrl != null && !coverImageRemoved -> existingCoverImageUrl
            else -> null
        }
}

sealed interface CreateTripEvent {
    data object NavigateBack : CreateTripEvent
}
