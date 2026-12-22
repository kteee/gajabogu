package com.kteee.triply.feature.trip.domain.usecase

import com.kteee.triply.feature.trip.domain.PackingRepository
import com.kteee.triply.feature.trip.domain.model.PackingItem
import javax.inject.Inject

class AddPackingItemUseCase @Inject constructor(private val repo: PackingRepository) {
    suspend operator fun invoke(item: PackingItem): Result<String> = repo.addPackingItem(item)
}
