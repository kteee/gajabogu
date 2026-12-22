package com.kteee.triply.feature.trip.domain.usecase

import com.kteee.triply.feature.trip.domain.ExpenseRepository
import com.kteee.triply.feature.trip.domain.model.Expense
import javax.inject.Inject

class GetExpensesUseCase @Inject constructor(private val repo: ExpenseRepository) {
    suspend operator fun invoke(tripId: String): Result<List<Expense>> = repo.getExpenses(tripId)
}
