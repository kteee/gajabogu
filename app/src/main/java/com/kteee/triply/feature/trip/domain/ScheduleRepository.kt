package com.kteee.triply.feature.trip.domain

import com.kteee.triply.feature.trip.domain.model.PlaceDetail
import com.kteee.triply.feature.trip.domain.model.PlacePrediction
import com.kteee.triply.feature.trip.domain.model.ScheduleItem

interface ScheduleRepository {
    suspend fun getScheduleItems(tripId: String, dayIndex: Int): Result<List<ScheduleItem>>
    suspend fun addScheduleItem(item: ScheduleItem): Result<String>
    suspend fun updateScheduleItem(item: ScheduleItem): Result<Unit>
    suspend fun deleteScheduleItem(tripId: String, itemId: String): Result<Unit>
    suspend fun reorderScheduleItems(tripId: String, items: List<ScheduleItem>): Result<Unit>
    suspend fun searchPlaces(query: String): List<PlacePrediction>
    suspend fun fetchPlaceDetail(placeId: String): PlaceDetail?
}
