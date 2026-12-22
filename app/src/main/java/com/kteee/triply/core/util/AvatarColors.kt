package com.kteee.triply.core.util

import androidx.compose.ui.graphics.Color

/**
 * 사용자 아바타 색상 팔레트.
 * 가입 시점에 랜덤으로 한 가지가 부여되어 Firestore users/{uid}.avatarColor 에 저장됨.
 */
object AvatarColors {
    /** 디자인 컨벤션의 mint와 어울리는 6색 */
    val palette: List<String> = listOf(
        "#3CC8A1", // 민트 (default mint)
        "#E37070", // 산호
        "#A76CE3", // 라일락
        "#6C8EE3", // 코발트
        "#58B97D", // 그린
        "#FFB347", // 망고
    )

    /** 팔레트에서 랜덤 색상 반환 (가입 시 1회 사용) */
    fun random(): String = palette.random()

    /** "#3CC8A1" 같은 hex 문자열을 Compose Color로. null/빈 문자열/파싱 실패 시 mint fallback. */
    fun parse(hex: String?): Color {
        val safe = hex?.takeIf { it.isNotBlank() } ?: return DefaultMint
        return try {
            Color(android.graphics.Color.parseColor(safe))
        } catch (e: IllegalArgumentException) {
            DefaultMint
        }
    }

    private val DefaultMint = Color(0xFF3CC8A1)
}
