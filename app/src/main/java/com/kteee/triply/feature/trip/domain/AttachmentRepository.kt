package com.kteee.triply.feature.trip.domain

import android.net.Uri
import com.kteee.triply.feature.trip.domain.model.Attachment

interface AttachmentRepository {
    suspend fun getAttachments(tripId: String): Result<List<Attachment>>
    suspend fun uploadAttachment(
        tripId: String,
        uri: Uri,
        name: String,
        size: Long,
        mimeType: String,
        category: String,
    ): Result<Attachment>
    suspend fun deleteAttachment(attachment: Attachment): Result<Unit>
    suspend fun reorderAttachments(tripId: String, items: List<Attachment>): Result<Unit>
}
