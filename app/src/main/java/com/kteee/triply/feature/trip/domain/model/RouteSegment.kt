package com.kteee.triply.feature.trip.domain.model

import com.google.android.gms.maps.model.LatLng

data class RouteSegment(
    val points: List<LatLng>,
    val durationSeconds: Int? = null,
    val fetchedMode: String = "driving",
)
