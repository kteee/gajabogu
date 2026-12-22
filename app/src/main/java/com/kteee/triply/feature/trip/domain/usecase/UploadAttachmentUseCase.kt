package com.kteee.triply.feature.trip.domain.usecase

import android.net.Uri
import com.kteee.triply.feature.trip.domain.AttachmentRepository
import com.kteee.triply.feature.trip.domain.model.Attachment
import javax.inject.Inject

class UploadAttachmentUseCase @Inject constructor(private val repo: AttachmentRepository) {
    suspend operator fun invoke(
        tripId: String,
        uri: Uri,
        name: String,
        size: Long,
        mimeType: String,
        category: String,
    ): Result<Attachment> = repo.uploadAttachment(tripId, uri, name, size, mimeType, category)
}
