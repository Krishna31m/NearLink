package com.nearlink.features.auth.data.model

data class UserDto(
    val uid: String,
    val email: String?,
    val displayName: String?,
    val photoUrl: String?,
    val isEmailVerified: Boolean,
    val createdAt: Long
)

data class AuthResultDto(
    val user: UserDto,
    val isNewUser: Boolean = false
)

sealed class AuthException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class InvalidCredentialsException(message: String = "Invalid email or password") :
        AuthException(message)

    class UserNotFoundException(message: String = "No account found with this email") :
        AuthException(message)

    class EmailAlreadyInUseException(message: String = "An account with this email already exists") :
        AuthException(message)

    class WeakPasswordException(message: String = "Password does not meet requirements") :
        AuthException(message)

    class NetworkException(message: String = "Network error. Please check your connection") :
        AuthException(message)

    class TooManyRequestsException(message: String = "Too many attempts. Please try again later") :
        AuthException(message)

    class EmailNotVerifiedException(message: String = "Please verify your email before logging in") :
        AuthException(message)

    class GoogleSignInCancelledException(message: String = "Google sign-in was cancelled") :
        AuthException(message)

    class GoogleSignInFailedException(message: String = "Google sign-in failed. Please try again") :
        AuthException(message)

    class UnknownException(message: String = "An unexpected error occurred", cause: Throwable? = null) :
        AuthException(message, cause)
}

sealed class AuthResult<out T> {
    data class Success<T>(val data: T) : AuthResult<T>()
    data class Error(val exception: AuthException) : AuthResult<Nothing>()
    object Loading : AuthResult<Nothing>()
}
