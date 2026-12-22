package com.kteee.triply.feature.trip.domain.usecase

import com.kteee.triply.feature.trip.domain.TripRepository
import com.kteee.triply.feature.trip.domain.model.Trip
import javax.inject.Inject

class GetTripByIdUseCase @Inject constructor(
    private val repository: TripRepository,
) {
    suspend operator fun invoke(id: String): Result<Trip> = repository.getTripById(id)
}
