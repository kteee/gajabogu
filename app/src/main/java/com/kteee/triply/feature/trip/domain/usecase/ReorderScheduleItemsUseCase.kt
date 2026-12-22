package com.kteee.triply.feature.trip.domain.usecase

import com.kteee.triply.feature.trip.domain.ScheduleRepository
import com.kteee.triply.feature.trip.domain.model.ScheduleItem
import javax.inject.Inject

class ReorderScheduleItemsUseCase @Inject constructor(private val repository: ScheduleRepository) {
    suspend operator fun invoke(tripId: String, items: List<ScheduleItem>): Result<Unit> =
        repository.reorderScheduleItems(tripId, items)
}
