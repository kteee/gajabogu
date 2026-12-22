package com.kteee.triply.feature.profile.domain.usecase

import com.kteee.triply.feature.profile.domain.ProfileRepository
import javax.inject.Inject

class DeleteAccountUseCase @Inject constructor(
    private val repository: ProfileRepository,
) {
    suspend operator fun invoke(): Result<Unit> = repository.deleteAccount()
}
