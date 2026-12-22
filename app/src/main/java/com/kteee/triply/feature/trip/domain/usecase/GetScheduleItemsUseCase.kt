package com.kteee.triply.feature.trip.domain.usecase

import com.kteee.triply.feature.trip.domain.ScheduleRepository
import com.kteee.triply.feature.trip.domain.model.ScheduleItem
import javax.inject.Inject

class GetScheduleItemsUseCase @Inject constructor(private val repository: ScheduleRepository) {
    suspend operator fun invoke(tripId: String, dayIndex: Int): Result<List<ScheduleItem>> =
        repository.getScheduleItems(tripId, dayIndex)
}
