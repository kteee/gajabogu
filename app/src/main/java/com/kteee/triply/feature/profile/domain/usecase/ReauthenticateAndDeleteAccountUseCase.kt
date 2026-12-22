package com.kteee.triply.feature.profile.domain.usecase

import com.kteee.triply.feature.profile.domain.ProfileRepository
import javax.inject.Inject

class ReauthenticateAndDeleteAccountUseCase @Inject constructor(
    private val repository: ProfileRepository,
) {
    suspend operator fun invoke(googleIdToken: String): Result<Unit> =
        repository.reauthenticateAndDeleteAccount(googleIdToken)
}
