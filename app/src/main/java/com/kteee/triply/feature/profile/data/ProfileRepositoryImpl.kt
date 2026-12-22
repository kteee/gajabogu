package com.kteee.triply.feature.profile.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.kteee.triply.core.util.AvatarColors
import com.kteee.triply.feature.profile.domain.ProfileRepository
import com.kteee.triply.feature.profile.domain.ReauthRequiredException
import com.kteee.triply.feature.profile.domain.model.UserProfile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID
import javax.inject.Inject

class ProfileRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage,
    @ApplicationContext private val context: Context,
) : ProfileRepository {

    private val prefs by lazy {
        context.getSharedPreferences("triply_profile", Context.MODE_PRIVATE)
    }

    private fun avatarColorKey(): String? =
        auth.currentUser?.uid?.let { "avatar_color_$it" }

    override fun getCurrentProfile(): UserProfile? {
        val user = auth.currentUser ?: return null
        return UserProfile(
            uid = user.uid,
            displayName = user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")
                ?: "",
            email = user.email,
            photoUrl = user.photoUrl?.toString()?.takeIf { it.isNotBlank() },
        )
    }

    override suspend fun updateProfile(
        displayName: String,
        photoUri: Uri?,
        removePhoto: Boolean,
    ): Result<Unit> {
        return try {
            val user = auth.currentUser ?: return Result.failure(Exception("로그인 필요"))

            val newPhotoUrl = photoUri?.let { uri ->
                val compressed = compressImage(uri)
                val ref = storage.reference.child("profiles/${user.uid}/${UUID.randomUUID()}.jpg")
                ref.putBytes(compressed).await()
                ref.downloadUrl.await().toString()
            }

            val request = UserProfileChangeRequest.Builder().apply {
                setDisplayName(displayName)
                when {
                    newPhotoUrl != null -> setPhotoUri(Uri.parse(newPhotoUrl))
                    removePhoto -> setPhotoUri(null) // Firebase Android SDK에서 "제거" 신호
                    // else: photoUrl 변경 안 함
                }
            }.build()

            user.updateProfile(request).await()
            user.reload().await()

            // Firestore users/{uid} 에도 동기화 (다른 멤버가 이름/사진을 볼 수 있도록)
            val firestoreUpdates = mutableMapOf<String, Any>("displayName" to displayName)
            if (newPhotoUrl != null) firestoreUpdates["photoUrl"] = newPhotoUrl
            else if (removePhoto) firestoreUpdates["photoUrl"] = ""
            try {
                firestore.collection("users").document(user.uid).update(firestoreUpdates).await()
            } catch (_: Exception) { /* non-critical */ }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteAccount(): Result<Unit> {
        return try {
            val user = auth.currentUser ?: return Result.failure(Exception("로그인 필요"))
            val uid = user.uid
            user.delete().await()
            // Auth 삭제 직후 토큰이 잠시 유효한 동안 Firestore 정리 (best-effort)
            cleanupUserData(uid)
            prefs.edit().remove("avatar_color_$uid").apply()
            auth.signOut()
            Result.success(Unit)
        } catch (e: FirebaseAuthRecentLoginRequiredException) {
            Result.failure(ReauthRequiredException())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun ensureUser(): Result<Unit> {
        return try {
            val user = auth.currentUser ?: return Result.failure(Exception("로그인 필요"))
            val ref = firestore.collection("users").document(user.uid)
            val snapshot = ref.get().await()
            if (!snapshot.exists()) {
                val color = AvatarColors.random()
                val data = hashMapOf(
                    "avatarColor" to color,
                    "createdAt" to System.currentTimeMillis(),
                    "displayName" to (user.displayName ?: ""),
                )
                ref.set(data).await()
                prefs.edit().putString("avatar_color_${user.uid}", color).apply()
            } else if (snapshot.getString("displayName") == null) {
                ref.update("displayName", user.displayName ?: "").await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getAvatarColor(): String? {
        val user = auth.currentUser ?: return null
        val key = "avatar_color_${user.uid}"
        return try {
            val snapshot = firestore.collection("users").document(user.uid).get().await()
            val color = snapshot.getString("avatarColor")
            if (color != null) {
                prefs.edit().putString(key, color).apply()
            }
            color
        } catch (e: Exception) {
            // 네트워크 실패 시 캐시 fallback
            prefs.getString(key, null)
        }
    }

    override fun getCachedAvatarColor(): String? {
        val key = avatarColorKey() ?: return null
        return prefs.getString(key, null)
    }

    override suspend fun reauthenticateAndDeleteAccount(googleIdToken: String): Result<Unit> {
        return try {
            val user = auth.currentUser ?: return Result.failure(Exception("로그인 필요"))
            val uid = user.uid
            val credential = GoogleAuthProvider.getCredential(googleIdToken, null)
            user.reauthenticate(credential).await()
            // 재인증으로 토큰이 신선한 동안 Firestore 정리 후 Auth 삭제
            cleanupUserData(uid)
            prefs.edit().remove("avatar_color_$uid").apply()
            user.delete().await()
            auth.signOut()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun cleanupUserData(uid: String) {
        // 참여 중인 모든 여행에서 멤버 제거
        try {
            val trips = firestore.collection("trips")
                .whereArrayContains("members", uid)
                .get()
                .await()
            trips.documents.forEach { doc ->
                doc.reference.update("members", FieldValue.arrayRemove(uid)).await()
            }
        } catch (_: Exception) {}
        // users/{uid} 문서 삭제
        try {
            firestore.collection("users").document(uid).delete().await()
        } catch (_: Exception) {}
    }

    private suspend fun compressImage(
        uri: Uri,
        maxDimension: Int = 240,
        quality: Int = 75,
    ): ByteArray = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver

        // EXIF orientation 읽기 (카메라 사진의 회전 정보)
        val orientation = resolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        } ?: ExifInterface.ORIENTATION_NORMAL

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val (origW, origH) = bounds.outWidth to bounds.outHeight

        var sample = 1
        while (origW / sample > maxDimension * 2 || origH / sample > maxDimension * 2) {
            sample *= 2
        }

        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        } ?: throw IllegalStateException("이미지를 불러올 수 없어요")

        // EXIF orientation 적용 — 카메라 사진은 raw bitmap이 회전돼 있음
        val rotated = applyExifOrientation(bitmap, orientation)

        val scaled = if (rotated.width > maxDimension || rotated.height > maxDimension) {
            val ratio = maxDimension.toFloat() / maxOf(rotated.width, rotated.height)
            val newW = (rotated.width * ratio).toInt()
            val newH = (rotated.height * ratio).toInt()
            Bitmap.createScaledBitmap(rotated, newW, newH, true).also {
                if (it != rotated) rotated.recycle()
            }
        } else rotated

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
}
