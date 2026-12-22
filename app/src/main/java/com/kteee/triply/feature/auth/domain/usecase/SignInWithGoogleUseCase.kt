package com.kteee.triply.feature.auth.domain.usecase

import com.kteee.triply.feature.auth.domain.AuthRepository
import com.kteee.triply.feature.profile.domain.usecase.EnsureUserUseCase
import javax.inject.Inject

class SignInWithGoogleUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val ensureUserUseCase: EnsureUserUseCase,
) {
    suspend operator fun invoke(idToken: String): Result<Unit> {
        val signInResult = authRepository.signInWithGoogle(idToken)
        // 첫 로그인(가입)이면 users/{uid} 문서 생성. 기존 사용자면 no-op.
        // ensureUser 실패해도 로그인 자체는 성공이므로 결과에 반영하지 않음.
        if (signInResult.isSuccess) ensureUserUseCase()
        return signInResult
    }
}
