package com.kteee.triply.feature.trip.domain.usecase

import com.kteee.triply.feature.trip.domain.ExpenseRepository
import com.kteee.triply.feature.trip.domain.model.SettlementTransfer
import javax.inject.Inject

class SaveSettlementUseCase @Inject constructor(private val repo: ExpenseRepository) {
    suspend operator fun invoke(
        tripId: String,
        transfers: List<SettlementTransfer>,
        totalAmount: Long,
        memberCount: Int,
    ): Result<Unit> = repo.saveSettlement(tripId, transfers, totalAmount, memberCount)
}
