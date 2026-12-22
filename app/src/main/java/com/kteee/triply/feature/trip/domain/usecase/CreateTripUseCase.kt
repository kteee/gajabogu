package com.kteee.triply.feature.trip.domain.usecase

import android.net.Uri
import com.kteee.triply.feature.trip.domain.TripRepository
import javax.inject.Inject

class CreateTripUseCase @Inject constructor(
    private val repository: TripRepository,
) {
    suspend operator fun invoke(
        name: String,
        destination: String,
        startDate: String,
        endDate: String,
        coverImageUri: Uri?,
        description: String? = null,
    ): Result<String> = repository.createTrip(name, destination, startDate, endDate, coverImageUri, description)
}
