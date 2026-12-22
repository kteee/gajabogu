package com.kteee.triply.feature.trip.domain.usecase

import com.kteee.triply.feature.trip.domain.ExpenseRepository
import com.kteee.triply.feature.trip.domain.model.Expense
import javax.inject.Inject

class UpdateExpenseUseCase @Inject constructor(private val repo: ExpenseRepository) {
    suspend operator fun invoke(expense: Expense): Result<Unit> = repo.updateExpense(expense)
}
