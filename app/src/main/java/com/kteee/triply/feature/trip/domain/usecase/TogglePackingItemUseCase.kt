package com.kteee.triply.feature.trip.domain.usecase

import com.kteee.triply.feature.trip.domain.PackingRepository
import javax.inject.Inject

class TogglePackingItemUseCase @Inject constructor(private val repo: PackingRepository) {
    suspend operator fun invoke(tripId: String, itemId: String, isChecked: Boolean): Result<Unit> =
        repo.togglePackingItem(tripId, itemId, isChecked)
}
