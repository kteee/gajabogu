package com.kteee.triply.feature.trip.domain.usecase

import com.kteee.triply.feature.trip.domain.AttachmentRepository
import com.kteee.triply.feature.trip.domain.model.Attachment
import javax.inject.Inject

class ReorderAttachmentsUseCase @Inject constructor(private val repo: AttachmentRepository) {
    suspend operator fun invoke(tripId: String, items: List<Attachment>): Result<Unit> =
        repo.reorderAttachments(tripId, items)
}
