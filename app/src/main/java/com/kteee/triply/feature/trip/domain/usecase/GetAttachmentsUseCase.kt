package com.kteee.triply.feature.trip.domain.usecase

import com.kteee.triply.feature.trip.domain.AttachmentRepository
import com.kteee.triply.feature.trip.domain.model.Attachment
import javax.inject.Inject

class GetAttachmentsUseCase @Inject constructor(private val repo: AttachmentRepository) {
    suspend operator fun invoke(tripId: String): Result<List<Attachment>> = repo.getAttachments(tripId)
}
