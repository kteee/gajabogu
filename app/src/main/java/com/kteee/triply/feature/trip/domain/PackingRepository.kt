package com.kteee.triply.feature.trip.domain

import com.kteee.triply.feature.trip.domain.model.PackingItem

interface PackingRepository {
    suspend fun getPackingItems(tripId: String): Result<List<PackingItem>>
    suspend fun addPackingItem(item: PackingItem): Result<String>
    suspend fun togglePackingItem(tripId: String, itemId: String, isChecked: Boolean): Result<Unit>
    suspend fun deletePackingItem(tripId: String, itemId: String): Result<Unit>
    suspend fun reorderPackingItems(tripId: String, items: List<PackingItem>): Result<Unit>
}
