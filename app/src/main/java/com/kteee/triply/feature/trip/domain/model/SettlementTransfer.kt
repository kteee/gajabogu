package com.kteee.triply.feature.trip.domain.model

data class SettlementTransfer(
    val fromName: String = "",
    val toName: String = "",
    val amount: Long = 0,
)
