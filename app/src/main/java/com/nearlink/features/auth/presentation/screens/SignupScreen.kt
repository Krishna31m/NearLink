package com.nearlink.features.auth.presentation.screens

import com.nearlink.R

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.nearlink.features.auth.presentation.components.AuthBackground
import com.nearlink.features.auth.presentation.components.AuthErrorSnackbarHost
import com.nearlink.features.auth.presentation.components.AuthTextField
import com.nearlink.features.auth.presentation.components.DividerWithText
import com.nearlink.features.auth.presentation.components.GlassCard
import com.nearlink.features.auth.presentation.components.GradientButton
import com.nearlink.features.auth.presentation.components.GoogleSignInButton
import com.nearlink.features.auth.presentation.components.PasswordStrengthBar
import com.nearlink.features.auth.presentation.state.SignupUiEvent
import com.nearlink.features.auth.presentation.viewmodel.AuthViewModel
import kotlinx.coroutines.launch

@Composable
fun SignupScreen(
    onNavigateBack: () -> Unit,
    onNavigateToLogin: () -> Unit,
    onNavigateToEmailVerification: () -> Unit,
    onNavigateToHome: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.signupState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val cardAlpha = remember { Animatable(0f) }

    val emailFocusRequester = remember { FocusRequester() }
    val passwordFocusRequester = remember { FocusRequester() }

    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            account?.idToken?.let { token ->
                viewModel.onSignupEvent(SignupUiEvent.GoogleSignIn(token))
            }
        } catch (e: ApiException) {
            viewModel.onSignupEvent(SignupUiEvent.GoogleSignIn(""))
        }
    }

    LaunchedEffect(Unit) {
        launch { cardAlpha.animateTo(1f, tween(500, easing = EaseInOutCubic)) }
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.onSignupEvent(SignupUiEvent.ClearError)
        }
    }

    LaunchedEffect(state.isSuccess) {
        if (state.isSuccess) {
            viewModel.resetSignupSuccess()
            onNavigateToEmailVerification()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AuthBackground(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    text = "Create account",
                    color = Color.White,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    modifier = Modifier.alpha(cardAlpha.value)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Join NearLink and start connecting",
                    color = Color(0xFF9CA3AF),
                    fontSize = 15.sp,
                    modifier = Modifier.alpha(cardAlpha.value)
                )

                Spacer(Modifier.height(36.dp))

                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(cardAlpha.value)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Full Name
                        AuthTextField(
                            value = state.fullName,
                            onValueChange = { viewModel.onSignupEvent(SignupUiEvent.FullNameChanged(it)) },
                            label = "Full name",
                            error = state.fullNameError,
                            leadingIcon = Icons.Default.Person,
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next,
                            keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                                onNext = { emailFocusRequester.requestFocus() }
                            ),
                            enabled = !state.isLoading
                        )

                        // Email
                        AuthTextField(
                            value = state.email,
                            onValueChange = { viewModel.onSignupEvent(SignupUiEvent.EmailChanged(it)) },
                            label = "Email address",
                            error = state.emailError,
                            leadingIcon = Icons.Default.Email,
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next,
                            keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                                onNext = { passwordFocusRequester.requestFocus() }
                            ),
                            enabled = !state.isLoading,
                            modifier = Modifier.focusRequester(emailFocusRequester)
                        )

                        // Password + strength
                        Column {
                            AuthTextField(
                                value = state.password,
                                onValueChange = { viewModel.onSignupEvent(SignupUiEvent.PasswordChanged(it)) },
                                label = "Password",
                                error = state.passwordError,
                                leadingIcon = Icons.Default.Lock,
                                isPassword = true,
                                isPasswordVisible = state.isPasswordVisible,
                                onTogglePasswordVisibility = {
                                    viewModel.onSignupEvent(SignupUiEvent.TogglePasswordVisibility)
                                },
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done,
                                keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                                    onDone = { viewModel.onSignupEvent(SignupUiEvent.Signup) }
                                ),
                                enabled = !state.isLoading,
                                modifier = Modifier.focusRequester(passwordFocusRequester)
                            )

                            PasswordStrengthBar(
                                score = state.passwordStrengthScore,
                                label = state.passwordStrengthLabel,
                                color = state.passwordStrengthColor
                            )
                        }

                        // Password requirements hint
                        if (state.password.isNotEmpty() && state.passwordStrengthScore < 4) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Password must contain:",
                                    color = Color(0xFF6B7280),
                                    fontSize = 12.sp
                                )
                                listOf(
                                    "At least 8 characters" to (state.password.length >= 8),
                                    "Uppercase letter" to state.password.any { it.isUpperCase() },
                                    "Lowercase letter" to state.password.any { it.isLowerCase() },
                                    "Number" to state.password.any { it.isDigit() },
                                    "Special character" to state.password.any { !it.isLetterOrDigit() }
                                ).forEach { (req, met) ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = if (met) "✓" else "·",
                                            color = if (met) Color(0xFF22C55E) else Color(0xFF6B7280),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = req,
                                            color = if (met) Color(0xFF22C55E) else Color(0xFF6B7280),
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }

                        GradientButton(
                            text = "Create Account",
                            onClick = { viewModel.onSignupEvent(SignupUiEvent.Signup) },
                            isLoading = state.isLoading,
                            modifier = Modifier.fillMaxWidth()
                        )

                        DividerWithText(text = "or sign up with")

                        GoogleSignInButton(
                            text = "Sign up with Google",
                            isLoading = false,
                            onClick = {
                                val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                                    .requestIdToken(context.getString(R.string.default_web_client_id))
                                    .requestEmail()
                                    .build()
                                val googleSignInClient = GoogleSignIn.getClient(context, gso)
                                googleSignInClient.signOut().addOnCompleteListener {
                                    googleSignInLauncher.launch(googleSignInClient.signInIntent)
                                }
                            }
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(cardAlpha.value),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Already have an account?",
                        color = Color(0xFF9CA3AF),
                        fontSize = 14.sp
                    )
                    TextButton(onClick = onNavigateToLogin) {
                        Text(
                            text = "Sign in",
                            color = Color(0xFF667EEA),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }

        AuthErrorSnackbarHost(
            snackbarHostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        )
    }
}
