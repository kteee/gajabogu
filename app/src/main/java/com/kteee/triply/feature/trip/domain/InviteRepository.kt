package com.kteee.triply.feature.trip.domain

interface InviteRepository {
    /** 새 초대 토큰 생성 + Firestore 저장 → 토큰 반환 */
    suspend fun createInvite(tripId: String): Result<String>

    /** 토큰으로 trip 조회 + 현재 유저를 members에 추가 → tripId 반환 */
    suspend fun acceptInvite(token: String): Result<String>
}
