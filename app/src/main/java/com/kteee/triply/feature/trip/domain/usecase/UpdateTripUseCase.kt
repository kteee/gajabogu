package com.kteee.triply.feature.trip.domain.usecase

import android.net.Uri
import com.kteee.triply.feature.trip.domain.TripRepository
import javax.inject.Inject

class UpdateTripUseCase @Inject constructor(
    private val repository: TripRepository,
) {
    suspend operator fun invoke(
        id: String,
        name: String,
        destination: String,
        startDate: String,
        endDate: String,
        newCoverImageUri: Uri?,
        removeCover: Boolean,
        description: String? = null,
    ): Result<Unit> = repository.updateTrip(
        id = id,
        name = name,
        destination = destination,
        startDate = startDate,
        endDate = endDate,
        newCoverImageUri = newCoverImageUri,
        removeCover = removeCover,
        description = description,
    )
}
