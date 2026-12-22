package com.kteee.triply.feature.trip.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.kteee.triply.feature.trip.domain.TripRepository
import com.kteee.triply.feature.trip.domain.model.MemberProfile
import com.kteee.triply.feature.trip.domain.model.Trip
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID
import javax.inject.Inject

class TripRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val storage: FirebaseStorage,
    @ApplicationContext private val context: Context,
) : TripRepository {

    override suspend fun createTrip(
        name: String,
        destination: String,
        startDate: String,
        endDate: String,
        coverImageUri: Uri?,
        description: String?,
    ): Result<String> {
        return try {
            val userId = auth.currentUser?.uid ?: return Result.failure(Exception("로그인 필요"))

            val coverImageUrl = coverImageUri?.let { uri ->
                val compressed = compressImage(uri)
                val ref = storage.reference.child("trips/$userId/${UUID.randomUUID()}.jpg")
                ref.putBytes(compressed).await()
                ref.downloadUrl.await().toString()
            }

            val trip = hashMapOf(
                "name" to name,
                "destination" to destination,
                "startDate" to startDate,
                "endDate" to endDate,
                "members" to listOf(userId),
                "createdBy" to userId,
                "createdAt" to System.currentTimeMillis(),
                "coverImageUrl" to (coverImageUrl ?: ""),
                "description" to (description ?: ""),
            )
            val doc = firestore.collection("trips").add(trip).await()
            Result.success(doc.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun compressImage(
        uri: Uri,
        maxDimension: Int = 1080,
        quality: Int = 80,
    ): ByteArray = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver

        // 0단계: EXIF orientation 읽기 (카메라 사진의 회전 정보)
        val orientation = resolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        } ?: ExifInterface.ORIENTATION_NORMAL

        // 1단계: 메타데이터만 읽어서 원본 사이즈 확인 (메모리 절약)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val (origW, origH) = bounds.outWidth to bounds.outHeight

        // 2단계: inSampleSize 계산 (2의 거듭제곱 단위로 다운샘플링)
        var sample = 1
        while (origW / sample > maxDimension * 2 || origH / sample > maxDimension * 2) {
            sample *= 2
        }

        // 3단계: 다운샘플링하면서 디코드
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        } ?: throw IllegalStateException("이미지를 불러올 수 없어요")

        // 3.5단계: EXIF orientation 적용
        val rotated = applyExifOrientation(bitmap, orientation)

        // 4단계: 정확히 maxDimension에 맞춰 스케일
        val scaled = if (rotated.width > maxDimension || rotated.height > maxDimension) {
            val ratio = maxDimension.toFloat() / maxOf(rotated.width, rotated.height)
            val newW = (rotated.width * ratio).toInt()
            val newH = (rotated.height * ratio).toInt()
            Bitmap.createScaledBitmap(rotated, newW, newH, true).also {
                if (it != rotated) rotated.recycle()
            }
        } else rotated

        // 5단계: JPEG 압축
        ByteArrayOutputStream().use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            scaled.recycle()
            out.toByteArray()
        }
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f); matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f); matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true).also {
            if (it != bitmap) bitmap.recycle()
        }
    }

    override suspend fun getTripById(id: String): Result<Trip> {
        return try {
            val doc = firestore.collection("trips").document(id).get().await()
            val data = doc.data ?: return Result.failure(Exception("여행을 찾을 수 없어요"))
            Result.success(
                Trip(
                    id = doc.id,
                    name = data["name"] as? String ?: "",
                    destination = data["destination"] as? String ?: "",
                    startDate = data["startDate"] as? String ?: "",
                    endDate = data["endDate"] as? String ?: "",
                    members = (data["members"] as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
                    createdBy = data["createdBy"] as? String ?: "",
                    coverImageUrl = (data["coverImageUrl"] as? String)?.takeIf { it.isNotBlank() },
                    description = (data["description"] as? String)?.takeIf { it.isNotBlank() },
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateTrip(
        id: String,
        name: String,
        destination: String,
        startDate: String,
        endDate: String,
        newCoverImageUri: Uri?,
        removeCover: Boolean,
        description: String?,
    ): Result<Unit> {
        return try {
            val userId = auth.currentUser?.uid ?: return Result.failure(Exception("로그인 필요"))

            val updates = mutableMapOf<String, Any>(
                "name" to name,
                "destination" to destination,
                "startDate" to startDate,
                "endDate" to endDate,
                "description" to (description ?: ""),
            )

            when {
                newCoverImageUri != null -> {
                    val compressed = compressImage(newCoverImageUri)
                    val ref = storage.reference.child("trips/$userId/${UUID.randomUUID()}.jpg")
                    ref.putBytes(compressed).await()
                    updates["coverImageUrl"] = ref.downloadUrl.await().toString()
                }
                removeCover -> {
                    updates["coverImageUrl"] = ""
                }
                // else: 커버 변경 없음 — coverImageUrl 필드는 그대로 유지
            }

            firestore.collection("trips").document(id).update(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteTrip(id: String): Result<Unit> {
        return try {
            firestore.collection("trips").document(id).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getMemberProfiles(uids: List<String>): List<MemberProfile> {
        if (uids.isEmpty()) return emptyList()
        val currentUser = auth.currentUser
        return uids.map { uid ->
            try {
                val doc = firestore.collection("users").document(uid).get().await()
                val data = doc.data
                // Firestore에 displayName이 없는 기존 계정 대비:
                // 현재 로그인 유저는 Firebase Auth에서 직접 이름 읽어옴
                val name: String = ((data?.get("displayName") as? String)?.takeIf { it.isNotBlank() }
                    ?: if (uid == currentUser?.uid) {
                        currentUser.displayName?.takeIf { it.isNotBlank() }
                            ?: currentUser.email?.substringBefore("@")
                    } else null)
                    ?: uid.take(6)
                MemberProfile(
                    uid = uid,
                    name = name,
                    avatarColor = data?.get("avatarColor") as? String,
                    photoUrl = (data?.get("photoUrl") as? String)?.takeIf { it.isNotBlank() },
                )
            } catch (e: Exception) {
                val fallbackName = if (uid == currentUser?.uid)
                    currentUser?.displayName?.takeIf { it.isNotBlank() } ?: uid.take(6)
                else uid.take(6)
                MemberProfile(uid = uid, name = fallbackName, avatarColor = null, photoUrl = null)
            }
        }
    }

    override suspend fun removeMember(tripId: String, memberId: String): Result<Unit> {
        return try {
            firestore.collection("trips").document(tripId)
                .update("members", FieldValue.arrayRemove(memberId))
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getTrips(): Result<List<Trip>> {
        return try {
            val userId = auth.currentUser?.uid ?: return Result.failure(Exception("로그인 필요"))
            val snapshot = firestore.collection("trips")
                .whereArrayContains("members", userId)
                .get()
                .await()
            val trips = snapshot.documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                Trip(
                    id = doc.id,
                    name = data["name"] as? String ?: "",
                    destination = data["destination"] as? String ?: "",
                    startDate = data["startDate"] as? String ?: "",
                    endDate = data["endDate"] as? String ?: "",
                    members = (data["members"] as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
                    createdBy = data["createdBy"] as? String ?: "",
                    coverImageUrl = (data["coverImageUrl"] as? String)?.takeIf { it.isNotBlank() },
                    description = (data["description"] as? String)?.takeIf { it.isNotBlank() },
                )
            }
            Result.success(trips)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
