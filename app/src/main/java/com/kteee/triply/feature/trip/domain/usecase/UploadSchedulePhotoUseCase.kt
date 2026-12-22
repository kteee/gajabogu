package com.kteee.triply.feature.trip.domain.usecase

import android.net.Uri
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import java.util.UUID
import javax.inject.Inject

class UploadSchedulePhotoUseCase @Inject constructor(private val storage: FirebaseStorage) {
    suspend operator fun invoke(tripId: String, uri: Uri): Result<String> = runCatching {
        val path = "trips/$tripId/schedule_photos/${UUID.randomUUID()}"
        val ref = storage.reference.child(path)
        ref.putFile(uri).await()
        ref.downloadUrl.await().toString()
    }
}
