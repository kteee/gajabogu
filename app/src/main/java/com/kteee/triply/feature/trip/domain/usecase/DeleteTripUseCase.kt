package com.kteee.triply.feature.trip.domain.usecase

import com.kteee.triply.feature.trip.domain.TripRepository
import javax.inject.Inject

class DeleteTripUseCase @Inject constructor(
    private val repository: TripRepository,
) {
    suspend operator fun invoke(id: String): Result<Unit> = repository.deleteTrip(id)
}
