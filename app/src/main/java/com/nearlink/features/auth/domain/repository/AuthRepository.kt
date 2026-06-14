package com.nearlink.features.auth.domain.repository

import com.google.firebase.auth.FirebaseUser
import com.nearlink.features.auth.data.model.AuthResult
import com.nearlink.features.auth.data.model.AuthResultDto
import com.nearlink.features.auth.data.model.UserDto
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val currentUser: FirebaseUser?
    fun observeAuthState(): Flow<FirebaseUser?>
    suspend fun loginWithEmailPassword(email: String, password: String): AuthResult<AuthResultDto>
    suspend fun signupWithEmailPassword(fullName: String, email: String, password: String): AuthResult<AuthResultDto>
    suspend fun signInWithGoogle(idToken: String): AuthResult<AuthResultDto>
    suspend fun sendPasswordResetEmail(email: String): AuthResult<Unit>
    suspend fun sendEmailVerification(): AuthResult<Unit>
    suspend fun reloadUser(): AuthResult<UserDto>
    fun signOut()
}
