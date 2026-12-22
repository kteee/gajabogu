package com.kteee.triply.feature.trip.domain.model

data class PackingItem(
    val id: String = "",
    val tripId: String = "",
    val category: String = "공통",
    val name: String = "",
    val isChecked: Boolean = false,
    val order: Int = 0,
)
