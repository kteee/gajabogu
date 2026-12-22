package com.kteee.triply.feature.profile.domain.usecase

import android.net.Uri
import com.kteee.triply.feature.profile.domain.ProfileRepository
import javax.inject.Inject

class UpdateProfileUseCase @Inject constructor(
    private val repository: ProfileRepository,
) {
    suspend operator fun invoke(
        displayName: String,
        photoUri: Uri?,
        removePhoto: Boolean = false,
    ): Result<Unit> = repository.updateProfile(displayName, photoUri, removePhoto)
}
