package com.kteee.triply.feature.trip.domain.usecase

import com.kteee.triply.feature.trip.domain.ScheduleRepository
import com.kteee.triply.feature.trip.domain.model.PlacePrediction
import javax.inject.Inject

class SearchPlacesUseCase @Inject constructor(private val repository: ScheduleRepository) {
    suspend operator fun invoke(query: String): List<PlacePrediction> =
        repository.searchPlaces(query)
}
