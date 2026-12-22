package com.kteee.triply.feature.trip.domain.model

data class Attachment(
    val id: String = "",
    val tripId: String = "",
    val category: String = "기타",
    val name: String = "",
    val url: String = "",
    val storagePath: String = "",
    val mimeType: String = "",
    val size: Long = 0L,
    val uploadedAt: Long = 0L,
    val order: Int = 0,
)
