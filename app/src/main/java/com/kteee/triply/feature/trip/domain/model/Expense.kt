package com.kteee.triply.feature.trip.domain.model

data class Expense(
    val id: String = "",
    val tripId: String = "",
    val title: String = "",
    val amount: Long = 0,
    val category: String = "기타",
    val paidBy: String = "",
    val paidByName: String = "",
    val date: String = "",
    val memo: String? = null,
)
