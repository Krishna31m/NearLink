package com.nearlink.features.auth.data.repository

import com.google.firebase.auth.FirebaseUser
import com.nearlink.features.auth.data.datasource.FirebaseAuthDataSource
import com.nearlink.features.auth.data.model.AuthResult
import com.nearlink.features.auth.data.model.AuthResultDto
import com.nearlink.features.auth.data.model.UserDto
import com.nearlink.features.auth.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseAuthRepositoryImpl @Inject constructor(
    private val dataSource: FirebaseAuthDataSource
) : AuthRepository {

    override val currentUser: FirebaseUser?
        get() = dataSource.currentUser

    override fun observeAuthState(): Flow<FirebaseUser?> =
        dataSource.observeAuthState()

    override suspend fun loginWithEmailPassword(
        email: String,
        password: String
    ): AuthResult<AuthResultDto> =
        dataSource.loginWithEmailPassword(email, password)

    override suspend fun signupWithEmailPassword(
        fullName: String,
        email: String,
        password: String
    ): AuthResult<AuthResultDto> =
        dataSource.signupWithEmailPassword(fullName, email, password)

    override suspend fun signInWithGoogle(idToken: String): AuthResult<AuthResultDto> =
        dataSource.signInWithGoogle(idToken)

    override suspend fun sendPasswordResetEmail(email: String): AuthResult<Unit> =
        dataSource.sendPasswordResetEmail(email)

    override suspend fun sendEmailVerification(): AuthResult<Unit> =
        dataSource.sendEmailVerification()

    override suspend fun reloadUser(): AuthResult<UserDto> =
        dataSource.reloadUser()

    override fun signOut() =
        dataSource.signOut()
}
