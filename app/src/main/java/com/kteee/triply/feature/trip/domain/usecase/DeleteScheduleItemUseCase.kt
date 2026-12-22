package com.kteee.triply.feature.trip.domain.usecase

import com.kteee.triply.feature.trip.domain.ScheduleRepository
import javax.inject.Inject

class DeleteScheduleItemUseCase @Inject constructor(private val repository: ScheduleRepository) {
    suspend operator fun invoke(tripId: String, itemId: String): Result<Unit> =
        repository.deleteScheduleItem(tripId, itemId)
}
