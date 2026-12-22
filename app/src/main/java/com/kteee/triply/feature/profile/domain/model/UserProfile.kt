package com.kteee.triply.feature.profile.domain.model

data class UserProfile(
    val uid: String,
    val displayName: String,
    val email: String?,
    val photoUrl: String?,
    /** Firestore users/{uid}.avatarColor — 사진 없을 때 표시할 아바타 배경색 (hex). null이면 아직 로드 전. */
    val avatarColor: String? = null,
)
