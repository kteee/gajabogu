package com.kteee.triply.feature.trip.data

import com.google.firebase.firestore.FirebaseFirestore
import com.kteee.triply.feature.trip.domain.PackingRepository
import com.kteee.triply.feature.trip.domain.model.PackingItem
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class PackingRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
) : PackingRepository {

    private fun packingItems(tripId: String) =
        firestore.collection("trips").document(tripId).collection("packingItems")

    override suspend fun getPackingItems(tripId: String): Result<List<PackingItem>> = runCatching {
        packingItems(tripId).get().await().documents.mapNotNull { doc ->
            PackingItem(
                id = doc.id,
                tripId = tripId,
                category = doc.getString("category") ?: "공통",
                name = doc.getString("name") ?: return@mapNotNull null,
                isChecked = doc.getBoolean("isChecked") ?: false,
                order = (doc.getLong("order") ?: 0L).toInt(),
            )
        }.sortedWith(compareBy({ it.category }, { it.order }))
    }

    override suspend fun addPackingItem(item: PackingItem): Result<String> = runCatching {
        val data = mapOf(
            "category" to item.category,
            "name" to item.name,
            "isChecked" to item.isChecked,
            "order" to item.order,
        )
        packingItems(item.tripId).add(data).await().id
    }

    override suspend fun togglePackingItem(
        tripId: String,
        itemId: String,
        isChecked: Boolean,
    ): Result<Unit> = runCatching {
        packingItems(tripId).document(itemId).update("isChecked", isChecked).await()
    }

    override suspend fun deletePackingItem(tripId: String, itemId: String): Result<Unit> = runCatching {
        packingItems(tripId).document(itemId).delete().await()
    }

    override suspend fun reorderPackingItems(tripId: String, items: List<PackingItem>): Result<Unit> = runCatching {
        val batch = firestore.batch()
        items.forEachIndexed { index, item ->
            batch.update(packingItems(tripId).document(item.id), "order", index)
        }
        batch.commit().await()
    }
}
