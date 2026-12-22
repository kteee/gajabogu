package com.kteee.triply.feature.trip.data

import com.google.firebase.firestore.FirebaseFirestore
import com.kteee.triply.feature.trip.domain.ExpenseRepository
import com.kteee.triply.feature.trip.domain.model.Expense
import com.kteee.triply.feature.trip.domain.model.SettlementTransfer
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class ExpenseRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
) : ExpenseRepository {

    private fun expenses(tripId: String) =
        firestore.collection("trips").document(tripId).collection("expenses")

    override suspend fun getExpenses(tripId: String): Result<List<Expense>> = runCatching {
        expenses(tripId).get().await().documents.mapNotNull { doc ->
            Expense(
                id = doc.id,
                tripId = tripId,
                title = doc.getString("title") ?: return@mapNotNull null,
                amount = doc.getLong("amount") ?: 0L,
                category = doc.getString("category") ?: "기타",
                paidBy = doc.getString("paidBy") ?: "",
                paidByName = doc.getString("paidByName") ?: "",
                date = doc.getString("date") ?: "",
                memo = doc.getString("memo"),
            )
        }.sortedByDescending { it.date }
    }

    override suspend fun addExpense(expense: Expense): Result<String> = runCatching {
        val data = mapOf(
            "title" to expense.title,
            "amount" to expense.amount,
            "category" to expense.category,
            "paidBy" to expense.paidBy,
            "paidByName" to expense.paidByName,
            "date" to expense.date,
            "memo" to expense.memo,
            "createdAt" to com.google.firebase.Timestamp.now(),
        )
        expenses(expense.tripId).add(data).await().id
    }

    override suspend fun updateExpense(expense: Expense): Result<Unit> = runCatching {
        val data = mapOf(
            "title" to expense.title,
            "amount" to expense.amount,
            "category" to expense.category,
            "paidBy" to expense.paidBy,
            "paidByName" to expense.paidByName,
            "date" to expense.date,
            "memo" to expense.memo,
        )
        expenses(expense.tripId).document(expense.id).update(data).await()
    }

    override suspend fun deleteExpense(tripId: String, expenseId: String): Result<Unit> = runCatching {
        expenses(tripId).document(expenseId).delete().await()
    }

    override suspend fun saveSettlement(
        tripId: String,
        transfers: List<SettlementTransfer>,
        totalAmount: Long,
        memberCount: Int,
    ): Result<Unit> = runCatching {
        val data = mapOf(
            "totalAmount" to totalAmount,
            "memberCount" to memberCount,
            "savedAt" to com.google.firebase.Timestamp.now(),
            "transfers" to transfers.map {
                mapOf("fromName" to it.fromName, "toName" to it.toName, "amount" to it.amount)
            },
        )
        firestore.collection("trips").document(tripId)
            .collection("settlement").document("latest")
            .set(data)
            .await()
    }
}
