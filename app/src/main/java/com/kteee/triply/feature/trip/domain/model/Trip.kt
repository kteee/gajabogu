package com.kteee.triply.feature.trip.domain.model

data class Trip(
    val id: String,
    val name: String,
    val destination: String,
    val startDate: String,
    val endDate: String,
    val members: List<String>,
    val createdBy: String,
    val coverImageUrl: String? = null,
    val description: String? = null,
)
