package com.kteee.triply.feature.trip.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.kteee.triply.feature.trip.domain.InviteRepository
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class InviteRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth,
) : InviteRepository {

    override suspend fun createInvite(tripId: String): Result<String> {
        return try {
            val uid = auth.currentUser?.uid ?: return Result.failure(Exception("로그인 필요"))
            val token = randomToken()
            val data = hashMapOf(
                "tripId" to tripId,
                "createdBy" to uid,
                "createdAt" to System.currentTimeMillis(),
            )
            firestore.collection("invites").document(token).set(data).await()
            Result.success(token)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun acceptInvite(token: String): Result<String> {
        return try {
            val uid = auth.currentUser?.uid ?: return Result.failure(Exception("로그인 필요"))
            val snapshot = firestore.collection("invites").document(token).get().await()
            if (!snapshot.exists()) return Result.failure(Exception("초대를 찾을 수 없어요"))
            val tripId = snapshot.getString("tripId")
                ?: return Result.failure(Exception("잘못된 초대 정보예요"))

            // arrayUnion으로 본인 uid만 atomic 추가 — read 권한 없이도 동작
            // (비-멤버가 첫 join할 때 trips read 권한이 없는 보안 규칙과 호환)
            firestore.collection("trips").document(tripId)
                .update("members", FieldValue.arrayUnion(uid))
                .await()

            Result.success(tripId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun randomToken(length: Int = 10): String {
        val chars = ('A'..'Z') + ('a'..'z') + ('0'..'9')
        return (1..length).map { chars.random() }.joinToString("")
    }
}
