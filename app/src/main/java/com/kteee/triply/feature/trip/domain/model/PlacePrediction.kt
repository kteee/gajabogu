package com.kteee.triply.feature.trip.domain.model

data class PlacePrediction(
    val placeId: String,
    val primaryText: String,
    val secondaryText: String,
)

data class PlaceDetail(
    val placeId: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
)
