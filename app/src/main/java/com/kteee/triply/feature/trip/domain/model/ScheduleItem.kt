package com.kteee.triply.feature.trip.domain.model

data class ScheduleItem(
    val id: String = "",
    val tripId: String = "",
    val dayIndex: Int = 0,
    val order: Int = 0,
    val title: String = "",
    val placeName: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val content: String? = null,
    val photoUrl: String? = null,
    val moveMode: String? = null,   // 이전 일정 → 이 일정: TAXI|WALK|SUBWAY|BUS|TRAIN|FLIGHT
    val moveMin: Int? = null,        // 이동 소요 분
    val moveNote: String? = null,    // 이동 메모 (예: "RER B 이용")
)
