package com.nearlink.features.auth.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nearlink.features.auth.data.model.AuthResult
import com.nearlink.features.auth.domain.usecase.ForgotPasswordUseCase
import com.nearlink.features.auth.domain.usecase.GetCurrentUserUseCase
import com.nearlink.features.auth.domain.usecase.GoogleSignInUseCase
import com.nearlink.features.auth.domain.usecase.LoginUseCase
import com.nearlink.features.auth.domain.usecase.LogoutUseCase
import com.nearlink.features.auth.domain.usecase.ObserveAuthStateUseCase
import com.nearlink.features.auth.domain.usecase.ReloadUserUseCase
import com.nearlink.features.auth.domain.usecase.SendEmailVerificationUseCase
import com.nearlink.features.auth.domain.usecase.SignupUseCase
import com.nearlink.core.domain.validator.ValidateEmail
import com.nearlink.core.domain.validator.ValidateFullName
import com.nearlink.core.domain.validator.ValidatePassword
import com.nearlink.core.domain.validator.ValidationResult
import com.nearlink.core.domain.validator.evaluatePasswordStrength
import com.nearlink.features.auth.presentation.state.EmailVerificationUiEvent
import com.nearlink.features.auth.presentation.state.EmailVerificationUiState
import com.nearlink.features.auth.presentation.state.ForgotPasswordUiEvent
import com.nearlink.features.auth.presentation.state.ForgotPasswordUiState
import com.nearlink.features.auth.presentation.state.LoginUiEvent
import com.nearlink.features.auth.presentation.state.LoginUiState
import com.nearlink.features.auth.presentation.state.SignupUiEvent
import com.nearlink.features.auth.presentation.state.SignupUiState
import com.nearlink.features.auth.presentation.state.SplashDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase,
    private val signupUseCase: SignupUseCase,
    private val googleSignInUseCase: GoogleSignInUseCase,
    private val forgotPasswordUseCase: ForgotPasswordUseCase,
    private val logoutUseCase: LogoutUseCase,
    private val sendEmailVerificationUseCase: SendEmailVerificationUseCase,
    private val reloadUserUseCase: ReloadUserUseCase,
    private val observeAuthStateUseCase: ObserveAuthStateUseCase,
    private val getCurrentUserUseCase: GetCurrentUserUseCase,
    private val getProfileUseCase: com.nearlink.features.profile.domain.usecase.GetProfileUseCase,
    private val validateEmail: ValidateEmail,
    private val validatePassword: ValidatePassword,
    private val validateFullName: ValidateFullName,
    private val securityUtils: com.nearlink.core.utils.SecurityUtils
) : ViewModel() {

    // ─── Splash ───────────────────────────────────────────────────────────────

    private val _splashDestination = MutableStateFlow<SplashDestination>(SplashDestination.NotDetermined)
    val splashDestination: StateFlow<SplashDestination> = _splashDestination.asStateFlow()

    // ─── Login ────────────────────────────────────────────────────────────────

    private val _loginState = MutableStateFlow(LoginUiState())
    val loginState: StateFlow<LoginUiState> = _loginState.asStateFlow()

    // ─── Signup ───────────────────────────────────────────────────────────────

    private val _signupState = MutableStateFlow(SignupUiState())
    val signupState: StateFlow<SignupUiState> = _signupState.asStateFlow()

    // ─── Forgot Password ──────────────────────────────────────────────────────

    private val _forgotPasswordState = MutableStateFlow(ForgotPasswordUiState())
    val forgotPasswordState: StateFlow<ForgotPasswordUiState> = _forgotPasswordState.asStateFlow()

    // ─── Email Verification ───────────────────────────────────────────────────

    private val _emailVerificationState = MutableStateFlow(EmailVerificationUiState())
    val emailVerificationState: StateFlow<EmailVerificationUiState> = _emailVerificationState.asStateFlow()

    private var resendCooldownJob: Job? = null

    init {
        determineSplashDestination()
    }

    // ─── Splash Logic ─────────────────────────────────────────────────────────

    private fun determineSplashDestination() {
        viewModelScope.launch {
            delay(2000L) // Splash animation duration
            val user = getCurrentUserUseCase()
            _splashDestination.value = when {
                user == null -> SplashDestination.Welcome
                !user.isEmailVerified -> SplashDestination.EmailVerification
                else -> {
                    val profileResult = getProfileUseCase(user.uid)
                    if (profileResult.isSuccess) {
                        SplashDestination.Home
                    } else {
                        SplashDestination.ProfileSetup
                    }
                }
            }
        }
    }

    // ─── Login Events ─────────────────────────────────────────────────────────

    fun onLoginEvent(event: LoginUiEvent) {
        when (event) {
            is LoginUiEvent.EmailChanged -> {
                _loginState.update { it.copy(email = event.email, emailError = null) }
            }
            is LoginUiEvent.PasswordChanged -> {
                _loginState.update { it.copy(password = event.password, passwordError = null) }
            }
            is LoginUiEvent.TogglePasswordVisibility -> {
                _loginState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
            }
            is LoginUiEvent.Login -> performLogin()
            is LoginUiEvent.GoogleSignIn -> performGoogleSignIn(event.idToken, isLogin = true)
            is LoginUiEvent.ClearError -> _loginState.update { it.copy(errorMessage = null) }
        }
    }

    private fun performLogin() {
        val state = _loginState.value
        val email = securityUtils.sanitizeInput(state.email)
        val emailResult = validateEmail(email)
        val passwordResult = if (state.password.isBlank())
            ValidationResult.Invalid("Password cannot be empty")
        else ValidationResult.Valid

        if (emailResult is ValidationResult.Invalid || passwordResult is ValidationResult.Invalid) {
            _loginState.update {
                it.copy(
                    emailError = (emailResult as? ValidationResult.Invalid)?.message,
                    passwordError = (passwordResult as? ValidationResult.Invalid)?.message
                )
            }
            return
        }

        viewModelScope.launch {
            _loginState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = loginUseCase(email, state.password)) {
                is AuthResult.Success -> {
                    _loginState.update { it.copy(isLoading = false, isSuccess = true) }
                }
                is AuthResult.Error -> {
                    _loginState.update {
                        it.copy(isLoading = false, errorMessage = result.exception.message)
                    }
                }
                is AuthResult.Loading -> Unit
            }
        }
    }

    // ─── Signup Events ────────────────────────────────────────────────────────

    fun onSignupEvent(event: SignupUiEvent) {
        when (event) {
            is SignupUiEvent.FullNameChanged -> {
                _signupState.update { it.copy(fullName = event.name, fullNameError = null) }
            }
            is SignupUiEvent.EmailChanged -> {
                _signupState.update { it.copy(email = event.email, emailError = null) }
            }
            is SignupUiEvent.PasswordChanged -> {
                val strength = evaluatePasswordStrength(event.password)
                _signupState.update {
                    it.copy(
                        password = event.password,
                        passwordError = null,
                        passwordStrengthScore = (strength.score * 100).toInt(),
                        passwordStrengthLabel = strength.label,
                        passwordStrengthColor = strength.color
                    )
                }
            }
            is SignupUiEvent.TogglePasswordVisibility -> {
                _signupState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
            }
            is SignupUiEvent.Signup -> performSignup()
            is SignupUiEvent.GoogleSignIn -> performGoogleSignIn(event.idToken, isLogin = false)
            is SignupUiEvent.ClearError -> _signupState.update { it.copy(errorMessage = null) }
        }
    }

    private fun performSignup() {
        val state = _signupState.value
        val fullName = securityUtils.sanitizeInput(state.fullName)
        val email = securityUtils.sanitizeInput(state.email)
        val nameResult = validateFullName(fullName)
        val emailResult = validateEmail(email)
        val passwordResult = validatePassword(state.password)

        if (nameResult is ValidationResult.Invalid ||
            emailResult is ValidationResult.Invalid ||
            passwordResult is ValidationResult.Invalid
        ) {
            _signupState.update {
                it.copy(
                    fullNameError = (nameResult as? ValidationResult.Invalid)?.message,
                    emailError = (emailResult as? ValidationResult.Invalid)?.message,
                    passwordError = (passwordResult as? ValidationResult.Invalid)?.message
                )
            }
            return
        }

        viewModelScope.launch {
            _signupState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = signupUseCase(fullName, email, state.password)) {
                is AuthResult.Success -> {
                    _emailVerificationState.update {
                        it.copy(userEmail = email)
                    }
                    _signupState.update { it.copy(isLoading = false, isSuccess = true) }
                }
                is AuthResult.Error -> {
                    _signupState.update {
                        it.copy(isLoading = false, errorMessage = result.exception.message)
                    }
                }
                is AuthResult.Loading -> Unit
            }
        }
    }

    // ─── Google Sign-In ───────────────────────────────────────────────────────

    private fun performGoogleSignIn(idToken: String, isLogin: Boolean) {
        viewModelScope.launch {
            if (isLogin) _loginState.update { it.copy(isLoading = true, errorMessage = null) }
            else _signupState.update { it.copy(isLoading = true, errorMessage = null) }

            when (val result = googleSignInUseCase(idToken)) {
                is AuthResult.Success -> {
                    if (isLogin) _loginState.update { it.copy(isLoading = false, isSuccess = true) }
                    else {
                        _signupState.update { it.copy(isLoading = false, isSuccess = true) }
                    }
                }
                is AuthResult.Error -> {
                    val message = result.exception.message
                    if (isLogin) _loginState.update { it.copy(isLoading = false, errorMessage = message) }
                    else _signupState.update { it.copy(isLoading = false, errorMessage = message) }
                }
                is AuthResult.Loading -> Unit
            }
        }
    }

    // ─── Forgot Password Events ───────────────────────────────────────────────

    fun onForgotPasswordEvent(event: ForgotPasswordUiEvent) {
        when (event) {
            is ForgotPasswordUiEvent.EmailChanged -> {
                _forgotPasswordState.update { it.copy(email = event.email, emailError = null) }
            }
            is ForgotPasswordUiEvent.SendResetEmail -> performSendResetEmail()
            is ForgotPasswordUiEvent.ClearError -> {
                _forgotPasswordState.update { it.copy(errorMessage = null) }
            }
        }
    }

    private fun performSendResetEmail() {
        val state = _forgotPasswordState.value
        val emailResult = validateEmail(state.email)
        if (emailResult is ValidationResult.Invalid) {
            _forgotPasswordState.update { it.copy(emailError = emailResult.message) }
            return
        }
        viewModelScope.launch {
            _forgotPasswordState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = forgotPasswordUseCase(state.email)) {
                is AuthResult.Success -> {
                    _forgotPasswordState.update { it.copy(isLoading = false, isEmailSent = true) }
                }
                is AuthResult.Error -> {
                    _forgotPasswordState.update {
                        it.copy(isLoading = false, errorMessage = result.exception.message)
                    }
                }
                is AuthResult.Loading -> Unit
            }
        }
    }

    // ─── Email Verification Events ────────────────────────────────────────────

    fun onEmailVerificationEvent(event: EmailVerificationUiEvent) {
        when (event) {
            is EmailVerificationUiEvent.CheckVerification -> checkEmailVerification()
            is EmailVerificationUiEvent.ResendVerification -> resendVerificationEmail()
            is EmailVerificationUiEvent.Logout -> performLogout()
            is EmailVerificationUiEvent.ClearError -> {
                _emailVerificationState.update { it.copy(errorMessage = null) }
            }
        }
    }

    private fun checkEmailVerification() {
        viewModelScope.launch {
            _emailVerificationState.update { it.copy(isCheckingVerification = true) }
            when (val result = reloadUserUseCase()) {
                is AuthResult.Success -> {
                    _emailVerificationState.update {
                        it.copy(
                            isCheckingVerification = false,
                            isEmailVerified = result.data.isEmailVerified
                        )
                    }
                }
                is AuthResult.Error -> {
                    _emailVerificationState.update {
                        it.copy(
                            isCheckingVerification = false,
                            errorMessage = result.exception.message
                        )
                    }
                }
                is AuthResult.Loading -> Unit
            }
        }
    }

    private fun resendVerificationEmail() {
        if (_emailVerificationState.value.resendCooldownSeconds > 0) return
        viewModelScope.launch {
            _emailVerificationState.update { it.copy(isResendLoading = true) }
            when (val result = sendEmailVerificationUseCase()) {
                is AuthResult.Success -> {
                    _emailVerificationState.update { it.copy(isResendLoading = false) }
                    startResendCooldown()
                }
                is AuthResult.Error -> {
                    _emailVerificationState.update {
                        it.copy(isResendLoading = false, errorMessage = result.exception.message)
                    }
                }
                is AuthResult.Loading -> Unit
            }
        }
    }

    private fun startResendCooldown() {
        resendCooldownJob?.cancel()
        resendCooldownJob = viewModelScope.launch {
            for (i in 60 downTo 1) {
                _emailVerificationState.update { it.copy(resendCooldownSeconds = i) }
                delay(1000L)
            }
            _emailVerificationState.update { it.copy(resendCooldownSeconds = 0) }
        }
    }

    private fun performLogout() {
        logoutUseCase()
        _loginState.value = LoginUiState()
        _signupState.value = SignupUiState()
        _forgotPasswordState.value = ForgotPasswordUiState()
        _emailVerificationState.value = EmailVerificationUiState()
    }

    fun resetLoginSuccess() = _loginState.update { it.copy(isSuccess = false) }
    fun resetSignupSuccess() = _signupState.update { it.copy(isSuccess = false) }

    override fun onCleared() {
        super.onCleared()
        resendCooldownJob?.cancel()
    }
}
