package com.kteee.triply.feature.trip.domain

import com.google.android.gms.maps.model.LatLng
import com.kteee.triply.feature.trip.domain.model.RouteSegment

interface RouteRepository {
    suspend fun getRouteSegment(from: LatLng, to: LatLng, mode: String): RouteSegment
}
