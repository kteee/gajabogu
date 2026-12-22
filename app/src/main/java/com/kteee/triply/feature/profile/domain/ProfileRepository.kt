package com.kteee.triply.feature.profile.domain

import android.net.Uri
import com.kteee.triply.feature.profile.domain.model.UserProfile

/**
 * 회원탈퇴 시 최근 로그인 토큰이 만료돼서 재인증이 필요한 상태.
 * 도메인 레벨에서 Firebase의 FirebaseAuthRecentLoginRequiredException을 감싼 형태.
 */
class ReauthRequiredException : Exception("재인증이 필요해요")

interface ProfileRepository {
    fun getCurrentProfile(): UserProfile?

    suspend fun updateProfile(
        displayName: String,
        photoUri: Uri?,
        removePhoto: Boolean = false,
    ): Result<Unit>

    /** 현재 토큰으로 바로 삭제 시도. stale 토큰이면 [ReauthRequiredException]을 담은 failure 반환. */
    suspend fun deleteAccount(): Result<Unit>

    /** 재인증 후 삭제. */
    suspend fun reauthenticateAndDeleteAccount(googleIdToken: String): Result<Unit>

    /**
     * users/{uid} 문서가 없으면 랜덤 avatarColor와 함께 생성. 이미 있으면 no-op.
     * 첫 로그인(가입) 직후 1회 호출.
     */
    suspend fun ensureUser(): Result<Unit>

    /** users/{uid}.avatarColor 조회. 문서/필드가 없으면 null. 결과는 로컬 캐시에 저장. */
    suspend fun getAvatarColor(): String?

    /** 마지막으로 받아온 avatarColor를 동기적으로 반환 (SharedPreferences). 첫 진입 시 깜빡임 방지용. */
    fun getCachedAvatarColor(): String?
}
