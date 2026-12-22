package com.kteee.triply.feature.trip.domain.usecase

import com.kteee.triply.feature.trip.domain.PackingRepository
import com.kteee.triply.feature.trip.domain.model.PackingItem
import javax.inject.Inject

class GetPackingItemsUseCase @Inject constructor(private val repo: PackingRepository) {
    suspend operator fun invoke(tripId: String): Result<List<PackingItem>> = repo.getPackingItems(tripId)
}
