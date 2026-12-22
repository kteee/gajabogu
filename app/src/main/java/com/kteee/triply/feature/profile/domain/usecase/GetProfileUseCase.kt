package com.kteee.triply.feature.profile.domain.usecase

import com.kteee.triply.feature.profile.domain.ProfileRepository
import com.kteee.triply.feature.profile.domain.model.UserProfile
import javax.inject.Inject

class GetProfileUseCase @Inject constructor(
    private val repository: ProfileRepository,
) {
    operator fun invoke(): UserProfile? = repository.getCurrentProfile()
}
