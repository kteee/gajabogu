package com.kteee.triply.feature.trip.domain.usecase

import com.kteee.triply.feature.trip.domain.ScheduleRepository
import com.kteee.triply.feature.trip.domain.model.PlaceDetail
import javax.inject.Inject

class FetchPlaceDetailUseCase @Inject constructor(private val repository: ScheduleRepository) {
    suspend operator fun invoke(placeId: String): PlaceDetail? =
        repository.fetchPlaceDetail(placeId)
}
