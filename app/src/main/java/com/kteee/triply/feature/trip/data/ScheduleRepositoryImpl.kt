package com.kteee.triply.feature.trip.data

import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.net.FetchPlaceRequest
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest
import com.google.android.libraries.places.api.net.PlacesClient
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.kteee.triply.feature.trip.domain.ScheduleRepository
import com.kteee.triply.feature.trip.domain.model.PlaceDetail
import com.kteee.triply.feature.trip.domain.model.PlacePrediction
import com.kteee.triply.feature.trip.domain.model.ScheduleItem
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class ScheduleRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val placesClient: PlacesClient,
) : ScheduleRepository {

    private fun schedules(tripId: String) =
        firestore.collection("trips").document(tripId).collection("schedules")

    override suspend fun getScheduleItems(tripId: String, dayIndex: Int): Result<List<ScheduleItem>> {
        return try {
            val snapshot = schedules(tripId)
                .whereEqualTo("dayIndex", dayIndex)
                .get()
                .await()
            val items = snapshot.documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                // 예전 버전이 저장해 둔 경로 소요 시간은 보관할 수 없는 값이라 지운다.
                if (data.containsKey("moveMin")) doc.reference.update("moveMin", FieldValue.delete())
                ScheduleItem(
                    id = doc.id,
                    tripId = tripId,
                    dayIndex = dayIndex,
                    order = (data["order"] as? Long)?.toInt() ?: 0,
                    title = data["title"] as? String ?: "",
                    placeName = data["placeName"] as? String,
                    placeId = data["placeId"] as? String,
                    placeSyncedAt = data["placeSyncedAt"] as? Long,
                    latitude = data["latitude"] as? Double,
                    longitude = data["longitude"] as? Double,
                    startTime = data["startTime"] as? String,
                    endTime = data["endTime"] as? String,
                    content = data["content"] as? String,
                    photoUrl = data["photoUrl"] as? String,
                    moveMode = data["moveMode"] as? String,
                    moveNote = data["moveNote"] as? String,
                )
            }.sortedBy { it.order }
            Result.success(items)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun addScheduleItem(item: ScheduleItem): Result<String> {
        return try {
            val data = hashMapOf<String, Any?>(
                "dayIndex" to item.dayIndex,
                "order" to item.order,
                "title" to item.title,
                "placeName" to item.placeName,
                "placeId" to item.placeId,
                "placeSyncedAt" to item.placeSyncedAt,
                "latitude" to item.latitude,
                "longitude" to item.longitude,
                "startTime" to item.startTime,
                "endTime" to item.endTime,
                "content" to item.content,
                "photoUrl" to item.photoUrl,
                "moveMode" to item.moveMode,
                "moveNote" to item.moveNote,
                "createdAt" to System.currentTimeMillis(),
            )
            val doc = schedules(item.tripId).add(data).await()
            Result.success(doc.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateScheduleItem(item: ScheduleItem): Result<Unit> {
        return try {
            val updates = mapOf<String, Any?>(
                "title" to item.title,
                "placeName" to item.placeName,
                "placeId" to item.placeId,
                "placeSyncedAt" to item.placeSyncedAt,
                "latitude" to item.latitude,
                "longitude" to item.longitude,
                "startTime" to item.startTime,
                "endTime" to item.endTime,
                "content" to item.content,
                "photoUrl" to item.photoUrl,
                "moveMode" to item.moveMode,
                "moveNote" to item.moveNote,
            )
            schedules(item.tripId).document(item.id).update(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteScheduleItem(tripId: String, itemId: String): Result<Unit> {
        return try {
            schedules(tripId).document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun reorderScheduleItems(tripId: String, items: List<ScheduleItem>): Result<Unit> {
        return try {
            val batch = firestore.batch()
            items.forEachIndexed { index, item ->
                batch.update(schedules(tripId).document(item.id), "order", index)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun searchPlaces(query: String): List<PlacePrediction> {
        if (query.isBlank()) return emptyList()
        return try {
            val request = FindAutocompletePredictionsRequest.builder()
                .setQuery(query)
                .build()
            val response = placesClient.findAutocompletePredictions(request).await()
            response.autocompletePredictions.map { prediction ->
                PlacePrediction(
                    placeId = prediction.placeId,
                    primaryText = prediction.getPrimaryText(null).toString(),
                    secondaryText = prediction.getSecondaryText(null).toString(),
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    override suspend fun fetchPlaceDetail(placeId: String): PlaceDetail? {
        return try {
            val fields = listOf<Place.Field>(Place.Field.NAME, Place.Field.LAT_LNG)
            val request = FetchPlaceRequest.newInstance(placeId, fields)
            val response = placesClient.fetchPlace(request).await()
            val place = response.place
            val loc = place.latLng ?: return null
            PlaceDetail(
                placeId = placeId,
                name = place.name ?: "",
                latitude = loc.latitude,
                longitude = loc.longitude,
            )
        } catch (_: Exception) {
            null
        }
    }
}
