package com.kteee.triply.feature.profile.domain.usecase

import com.kteee.triply.feature.profile.domain.ProfileRepository
import javax.inject.Inject

class GetCachedAvatarColorUseCase @Inject constructor(
    private val repository: ProfileRepository,
) {
    operator fun invoke(): String? = repository.getCachedAvatarColor()
}
