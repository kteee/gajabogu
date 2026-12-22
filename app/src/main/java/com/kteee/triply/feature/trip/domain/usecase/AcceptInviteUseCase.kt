package com.kteee.triply.feature.trip.domain.usecase

import com.kteee.triply.feature.trip.domain.InviteRepository
import javax.inject.Inject

class AcceptInviteUseCase @Inject constructor(
    private val repository: InviteRepository,
) {
    suspend operator fun invoke(token: String): Result<String> = repository.acceptInvite(token)
}
