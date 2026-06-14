package com.nearlink.features.auth.domain.usecase

import com.google.firebase.auth.FirebaseUser
import com.nearlink.features.auth.data.model.AuthResult
import com.nearlink.features.auth.data.model.AuthResultDto
import com.nearlink.features.auth.data.model.UserDto
import com.nearlink.features.auth.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class LoginUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(email: String, password: String): AuthResult<AuthResultDto> =
        repository.loginWithEmailPassword(email.trim(), password)
}

class SignupUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(
        fullName: String,
        email: String,
        password: String
    ): AuthResult<AuthResultDto> =
        repository.signupWithEmailPassword(fullName.trim(), email.trim(), password)
}

class GoogleSignInUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(idToken: String): AuthResult<AuthResultDto> =
        repository.signInWithGoogle(idToken)
}

class ForgotPasswordUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(email: String): AuthResult<Unit> =
        repository.sendPasswordResetEmail(email.trim())
}

class LogoutUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    operator fun invoke() = repository.signOut()
}

class SendEmailVerificationUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(): AuthResult<Unit> =
        repository.sendEmailVerification()
}

class ReloadUserUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(): AuthResult<UserDto> =
        repository.reloadUser()
}

class ObserveAuthStateUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    operator fun invoke(): Flow<FirebaseUser?> =
        repository.observeAuthState()
}

class GetCurrentUserUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    operator fun invoke(): FirebaseUser? = repository.currentUser
}
