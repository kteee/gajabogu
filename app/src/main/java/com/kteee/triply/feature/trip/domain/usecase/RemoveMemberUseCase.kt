package com.kteee.triply.feature.trip.domain.usecase

import com.kteee.triply.feature.trip.domain.TripRepository
import javax.inject.Inject

class RemoveMemberUseCase @Inject constructor(
    private val repository: TripRepository,
) {
    suspend operator fun invoke(tripId: String, memberId: String): Result<Unit> =
        repository.removeMember(tripId, memberId)
}
