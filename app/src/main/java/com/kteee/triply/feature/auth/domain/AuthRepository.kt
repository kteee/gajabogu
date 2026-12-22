package com.kteee.triply.feature.auth.domain

import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val isLoggedIn: Boolean
    val currentUserName: String?
    val authStateFlow: Flow<Boolean>
    suspend fun signInWithGoogle(idToken: String): Result<Unit>
    fun signOut()
}
