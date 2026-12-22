package com.kteee.triply.feature.trip.data

import android.net.Uri
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.kteee.triply.feature.trip.domain.AttachmentRepository
import com.kteee.triply.feature.trip.domain.model.Attachment
import kotlinx.coroutines.tasks.await
import java.util.UUID
import javax.inject.Inject

class AttachmentRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage,
) : AttachmentRepository {

    private fun attachments(tripId: String) =
        firestore.collection("trips").document(tripId).collection("attachments")

    override suspend fun getAttachments(tripId: String): Result<List<Attachment>> = runCatching {
        attachments(tripId).get().await().documents.mapNotNull { doc ->
            Attachment(
                id = doc.id,
                tripId = tripId,
                category = doc.getString("category") ?: "기타",
                name = doc.getString("name") ?: return@mapNotNull null,
                url = doc.getString("url") ?: return@mapNotNull null,
                storagePath = doc.getString("storagePath") ?: "",
                mimeType = doc.getString("mimeType") ?: "",
                size = doc.getLong("size") ?: 0L,
                uploadedAt = doc.getLong("uploadedAt") ?: 0L,
                order = (doc.getLong("order") ?: Long.MAX_VALUE).toInt(),
            )
        }.sortedWith(compareBy({ it.order }, { -it.uploadedAt }))
    }

    override suspend fun uploadAttachment(
        tripId: String,
        uri: Uri,
        name: String,
        size: Long,
        mimeType: String,
        category: String,
    ): Result<Attachment> = runCatching {
        val storagePath = "trips/$tripId/${UUID.randomUUID()}-$name"
        val ref = storage.reference.child(storagePath)
        ref.putFile(uri).await()
        val url = ref.downloadUrl.await().toString()
        val uploadedAt = System.currentTimeMillis()
        val data = mapOf(
            "category" to category,
            "name" to name,
            "url" to url,
            "storagePath" to storagePath,
            "mimeType" to mimeType,
            "size" to size,
            "uploadedAt" to uploadedAt,
        )
        val docRef = attachments(tripId).add(data).await()
        Attachment(
            id = docRef.id,
            tripId = tripId,
            category = category,
            name = name,
            url = url,
            storagePath = storagePath,
            mimeType = mimeType,
            size = size,
            uploadedAt = uploadedAt,
        )
    }

    override suspend fun reorderAttachments(tripId: String, items: List<Attachment>): Result<Unit> = runCatching {
        val batch = firestore.batch()
        items.forEachIndexed { index, item ->
            batch.update(attachments(tripId).document(item.id), "order", index)
        }
        batch.commit().await()
    }

    override suspend fun deleteAttachment(attachment: Attachment): Result<Unit> = runCatching {
        if (attachment.storagePath.isNotBlank()) {
            try {
                storage.reference.child(attachment.storagePath).delete().await()
            } catch (_: Exception) {}
        }
        attachments(attachment.tripId).document(attachment.id).delete().await()
    }
}
