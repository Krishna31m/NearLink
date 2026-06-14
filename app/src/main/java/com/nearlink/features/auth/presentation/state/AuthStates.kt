package com.nearlink.features.auth.presentation.state

// ─── Splash ───────────────────────────────────────────────────────────────────

sealed class SplashDestination {
    object NotDetermined : SplashDestination()
    object Welcome : SplashDestination()
    object EmailVerification : SplashDestination()
    object ProfileSetup : SplashDestination()
    object Home : SplashDestination()
}

// ─── Login ────────────────────────────────────────────────────────────────────

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val isLoading: Boolean = false,
    val isPasswordVisible: Boolean = false,
    val errorMessage: String? = null,
    val isSuccess: Boolean = false
)

sealed class LoginUiEvent {
    data class EmailChanged(val email: String) : LoginUiEvent()
    data class PasswordChanged(val password: String) : LoginUiEvent()
    object TogglePasswordVisibility : LoginUiEvent()
    object Login : LoginUiEvent()
    data class GoogleSignIn(val idToken: String) : LoginUiEvent()
    object ClearError : LoginUiEvent()
}

// ─── Signup ───────────────────────────────────────────────────────────────────

data class SignupUiState(
    val fullName: String = "",
    val email: String = "",
    val password: String = "",
    val fullNameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val isLoading: Boolean = false,
    val isPasswordVisible: Boolean = false,
    val errorMessage: String? = null,
    val isSuccess: Boolean = false,
    val passwordStrengthScore: Int = 0,
    val passwordStrengthLabel: String = "",
    val passwordStrengthColor: Long = 0xFF6B7280
)

sealed class SignupUiEvent {
    data class FullNameChanged(val name: String) : SignupUiEvent()
    data class EmailChanged(val email: String) : SignupUiEvent()
    data class PasswordChanged(val password: String) : SignupUiEvent()
    object TogglePasswordVisibility : SignupUiEvent()
    object Signup : SignupUiEvent()
    data class GoogleSignIn(val idToken: String) : SignupUiEvent()
    object ClearError : SignupUiEvent()
}

// ─── Forgot Password ──────────────────────────────────────────────────────────

data class ForgotPasswordUiState(
    val email: String = "",
    val emailError: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isEmailSent: Boolean = false
)

sealed class ForgotPasswordUiEvent {
    data class EmailChanged(val email: String) : ForgotPasswordUiEvent()
    object SendResetEmail : ForgotPasswordUiEvent()
    object ClearError : ForgotPasswordUiEvent()
}

// ─── Email Verification ───────────────────────────────────────────────────────

data class EmailVerificationUiState(
    val isLoading: Boolean = false,
    val isCheckingVerification: Boolean = false,
    val isEmailVerified: Boolean = false,
    val isResendLoading: Boolean = false,
    val resendCooldownSeconds: Int = 0,
    val errorMessage: String? = null,
    val userEmail: String = ""
)

sealed class EmailVerificationUiEvent {
    object CheckVerification : EmailVerificationUiEvent()
    object ResendVerification : EmailVerificationUiEvent()
    object Logout : EmailVerificationUiEvent()
    object ClearError : EmailVerificationUiEvent()
}
