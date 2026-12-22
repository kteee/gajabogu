package com.kteee.triply.feature.trip.domain

import com.kteee.triply.feature.trip.domain.model.Expense
import com.kteee.triply.feature.trip.domain.model.SettlementTransfer

interface ExpenseRepository {
    suspend fun getExpenses(tripId: String): Result<List<Expense>>
    suspend fun addExpense(expense: Expense): Result<String>
    suspend fun updateExpense(expense: Expense): Result<Unit>
    suspend fun deleteExpense(tripId: String, expenseId: String): Result<Unit>
    suspend fun saveSettlement(
        tripId: String,
        transfers: List<SettlementTransfer>,
        totalAmount: Long,
        memberCount: Int,
    ): Result<Unit>
}
