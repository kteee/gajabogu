package com.kteee.triply.feature.trip.domain.usecase

import com.kteee.triply.feature.trip.domain.ScheduleRepository
import com.kteee.triply.feature.trip.domain.model.ScheduleItem
import javax.inject.Inject

class UpdateScheduleItemUseCase @Inject constructor(private val repository: ScheduleRepository) {
    suspend operator fun invoke(item: ScheduleItem): Result<Unit> =
        repository.updateScheduleItem(item)
}
