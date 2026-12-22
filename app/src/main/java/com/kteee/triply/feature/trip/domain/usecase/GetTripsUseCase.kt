package com.kteee.triply.feature.trip.domain.usecase

import com.kteee.triply.feature.trip.domain.TripRepository
import com.kteee.triply.feature.trip.domain.model.Trip
import javax.inject.Inject

class GetTripsUseCase @Inject constructor(
    private val repository: TripRepository,
) {
    suspend operator fun invoke(): Result<List<Trip>> = repository.getTrips()
}
