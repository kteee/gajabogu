package com.kteee.triply.feature.trip.domain.usecase

import com.kteee.triply.feature.trip.domain.ExpenseRepository
import javax.inject.Inject

class DeleteExpenseUseCase @Inject constructor(private val repo: ExpenseRepository) {
    suspend operator fun invoke(tripId: String, expenseId: String): Result<Unit> =
        repo.deleteExpense(tripId, expenseId)
}
