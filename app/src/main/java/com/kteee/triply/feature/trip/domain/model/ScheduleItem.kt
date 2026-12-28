package com.kteee.triply.feature.trip.domain.model

data class ScheduleItem(
    val id: String = "",
    val tripId: String = "",
    val dayIndex: Int = 0,
    val order: Int = 0,
    val title: String = "",
    val placeName: String? = null,
    val placeId: String? = null,        // 장소 검색으로 고른 경우의 Google 장소 ID (지도에서 직접 고르면 null)
    val placeSyncedAt: Long? = null,    // 장소 ID로 좌표를 받아 온 시각 (30일마다 다시 받음)
    val latitude: Double? = null,
    val longitude: Double? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val content: String? = null,
    val photoUrl: String? = null,
    val moveMode: String? = null,   // 이전 일정 → 이 일정: TAXI|WALK|SUBWAY|BUS|TRAIN|FLIGHT
    val moveNote: String? = null,    // 이동 메모 (예: "RER B 이용")
)
