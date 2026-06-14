package com.nearlink.features.auth.data.datasource

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.nearlink.features.auth.data.model.AuthException
import com.nearlink.features.auth.data.model.AuthResult
import com.nearlink.features.auth.data.model.AuthResultDto
import com.nearlink.features.auth.data.model.UserDto
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseAuthDataSource @Inject constructor(
    private val firebaseAuth: FirebaseAuth
) {

    val currentUser: FirebaseUser?
        get() = firebaseAuth.currentUser

    fun observeAuthState(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            trySend(auth.currentUser)
        }
        firebaseAuth.addAuthStateListener(listener)
        awaitClose { firebaseAuth.removeAuthStateListener(listener) }
    }

    suspend fun loginWithEmailPassword(email: String, password: String): AuthResult<AuthResultDto> {
        return try {
            val result = firebaseAuth.signInWithEmailAndPassword(email, password).await()
            val user = result.user ?: return AuthResult.Error(
                AuthException.UnknownException("Authentication failed")
            )
            if (!user.isEmailVerified) {
                return AuthResult.Error(AuthException.EmailNotVerifiedException())
            }
            AuthResult.Success(
                AuthResultDto(
                    user = user.toUserDto(),
                    isNewUser = result.additionalUserInfo?.isNewUser ?: false
                )
            )
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            AuthResult.Error(AuthException.InvalidCredentialsException())
        } catch (e: FirebaseAuthInvalidUserException) {
            AuthResult.Error(AuthException.UserNotFoundException())
        } catch (e: FirebaseAuthException) {
            when (e.errorCode) {
                "ERROR_TOO_MANY_REQUESTS" -> AuthResult.Error(AuthException.TooManyRequestsException())
                "ERROR_USER_DISABLED" -> AuthResult.Error(AuthException.UnknownException("This account has been disabled"))
                else -> AuthResult.Error(AuthException.UnknownException(e.message ?: "Authentication failed"))
            }
        } catch (e: FirebaseNetworkException) {
            AuthResult.Error(AuthException.NetworkException())
        } catch (e: Exception) {
            AuthResult.Error(AuthException.UnknownException(e.message ?: "Authentication failed", e))
        }
    }

    suspend fun signupWithEmailPassword(
        fullName: String,
        email: String,
        password: String
    ): AuthResult<AuthResultDto> {
        return try {
            val result = firebaseAuth.createUserWithEmailAndPassword(email, password).await()
            val user = result.user ?: return AuthResult.Error(
                AuthException.UnknownException("Account creation failed")
            )
            val profileUpdates = UserProfileChangeRequest.Builder()
                .setDisplayName(fullName)
                .build()
            user.updateProfile(profileUpdates).await()
            user.sendEmailVerification().await()
            AuthResult.Success(
                AuthResultDto(
                    user = user.reload().let { user.toUserDto().copy(displayName = fullName) },
                    isNewUser = true
                )
            )
        } catch (e: FirebaseAuthUserCollisionException) {
            AuthResult.Error(AuthException.EmailAlreadyInUseException())
        } catch (e: FirebaseAuthWeakPasswordException) {
            AuthResult.Error(AuthException.WeakPasswordException())
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            AuthResult.Error(AuthException.UnknownException("Invalid email format"))
        } catch (e: FirebaseNetworkException) {
            AuthResult.Error(AuthException.NetworkException())
        } catch (e: Exception) {
            AuthResult.Error(AuthException.UnknownException(e.message ?: "Account creation failed", e))
        }
    }

    suspend fun signInWithGoogle(idToken: String): AuthResult<AuthResultDto> {
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val result = firebaseAuth.signInWithCredential(credential).await()
            val user = result.user ?: return AuthResult.Error(
                AuthException.GoogleSignInFailedException()
            )
            AuthResult.Success(
                AuthResultDto(
                    user = user.toUserDto(),
                    isNewUser = result.additionalUserInfo?.isNewUser ?: false
                )
            )
        } catch (e: FirebaseAuthUserCollisionException) {
            AuthResult.Error(AuthException.EmailAlreadyInUseException("An account already exists with this email. Please sign in with email/password."))
        } catch (e: FirebaseNetworkException) {
            AuthResult.Error(AuthException.NetworkException())
        } catch (e: Exception) {
            AuthResult.Error(AuthException.GoogleSignInFailedException())
        }
    }

    suspend fun sendPasswordResetEmail(email: String): AuthResult<Unit> {
        return try {
            firebaseAuth.sendPasswordResetEmail(email).await()
            AuthResult.Success(Unit)
        } catch (e: FirebaseAuthInvalidUserException) {
            AuthResult.Error(AuthException.UserNotFoundException())
        } catch (e: FirebaseNetworkException) {
            AuthResult.Error(AuthException.NetworkException())
        } catch (e: FirebaseAuthException) {
            when (e.errorCode) {
                "ERROR_TOO_MANY_REQUESTS" -> AuthResult.Error(AuthException.TooManyRequestsException())
                else -> AuthResult.Error(AuthException.UnknownException(e.message ?: "Failed to send reset email"))
            }
        } catch (e: Exception) {
            AuthResult.Error(AuthException.UnknownException(e.message ?: "Failed to send reset email", e))
        }
    }

    suspend fun sendEmailVerification(): AuthResult<Unit> {
        return try {
            val user = firebaseAuth.currentUser
                ?: return AuthResult.Error(AuthException.UnknownException("No user signed in"))
            user.sendEmailVerification().await()
            AuthResult.Success(Unit)
        } catch (e: FirebaseNetworkException) {
            AuthResult.Error(AuthException.NetworkException())
        } catch (e: Exception) {
            AuthResult.Error(AuthException.UnknownException(e.message ?: "Failed to send verification email", e))
        }
    }

    suspend fun reloadUser(): AuthResult<UserDto> {
        return try {
            val user = firebaseAuth.currentUser
                ?: return AuthResult.Error(AuthException.UnknownException("No user signed in"))
            user.reload().await()
            AuthResult.Success(user.toUserDto())
        } catch (e: FirebaseNetworkException) {
            AuthResult.Error(AuthException.NetworkException())
        } catch (e: Exception) {
            AuthResult.Error(AuthException.UnknownException(e.message ?: "Failed to reload user", e))
        }
    }

    fun signOut() {
        firebaseAuth.signOut()
    }

    private fun FirebaseUser.toUserDto(): UserDto = UserDto(
        uid = uid,
        email = email,
        displayName = displayName,
        photoUrl = photoUrl?.toString(),
        isEmailVerified = isEmailVerified,
        createdAt = metadata?.creationTimestamp ?: System.currentTimeMillis()
    )
}
