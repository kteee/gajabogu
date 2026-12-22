package com.kteee.triply.feature.trip.domain.usecase

import com.kteee.triply.feature.trip.domain.InviteRepository
import javax.inject.Inject

class CreateInviteUseCase @Inject constructor(
    private val repository: InviteRepository,
) {
    suspend operator fun invoke(tripId: String): Result<String> = repository.createInvite(tripId)
}
