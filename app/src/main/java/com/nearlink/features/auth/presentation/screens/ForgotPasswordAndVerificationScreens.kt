package com.nearlink.features.auth.presentation.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.MarkEmailRead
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nearlink.features.auth.presentation.components.AuthBackground
import com.nearlink.features.auth.presentation.components.AuthErrorSnackbarHost
import com.nearlink.features.auth.presentation.components.AuthTextField
import com.nearlink.features.auth.presentation.components.GlassCard
import com.nearlink.features.auth.presentation.components.GradientButton
import com.nearlink.features.auth.presentation.components.OutlinedGradientButton
import com.nearlink.features.auth.presentation.state.EmailVerificationUiEvent
import com.nearlink.features.auth.presentation.state.ForgotPasswordUiEvent
import com.nearlink.features.auth.presentation.viewmodel.AuthViewModel
import kotlinx.coroutines.launch

// ─── Forgot Password Screen ───────────────────────────────────────────────────

@Composable
fun ForgotPasswordScreen(
    onNavigateBack: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.forgotPasswordState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val cardAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch { cardAlpha.animateTo(1f, tween(500, easing = EaseInOutCubic)) }
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.onForgotPasswordEvent(ForgotPasswordUiEvent.ClearError)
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

                Spacer(Modifier.height(24.dp))

                AnimatedVisibility(
                    visible = !state.isEmailSent,
                    enter = fadeIn(tween(300)),
                    exit = fadeOut(tween(300))
                ) {
                    Column {
                        Text(
                            text = "Forgot password?",
                            color = Color.White,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp,
                            modifier = Modifier.alpha(cardAlpha.value)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Enter your email and we'll send you a reset link",
                            color = Color(0xFF9CA3AF),
                            fontSize = 15.sp,
                            modifier = Modifier.alpha(cardAlpha.value)
                        )

                        Spacer(Modifier.height(40.dp))

                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(cardAlpha.value)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                AuthTextField(
                                    value = state.email,
                                    onValueChange = {
                                        viewModel.onForgotPasswordEvent(ForgotPasswordUiEvent.EmailChanged(it))
                                    },
                                    label = "Email address",
                                    error = state.emailError,
                                    leadingIcon = Icons.Default.Email,
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Done,
                                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                                        onDone = {
                                            viewModel.onForgotPasswordEvent(ForgotPasswordUiEvent.SendResetEmail)
                                        }
                                    ),
                                    enabled = !state.isLoading
                                )

                                GradientButton(
                                    text = "Send Reset Link",
                                    onClick = {
                                        viewModel.onForgotPasswordEvent(ForgotPasswordUiEvent.SendResetEmail)
                                    },
                                    isLoading = state.isLoading,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                // Success State
                AnimatedVisibility(
                    visible = state.isEmailSent,
                    enter = fadeIn(tween(400)) + scaleIn(tween(400, easing = EaseOutBack)),
                    exit = fadeOut(tween(300)) + scaleOut(tween(300))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Spacer(Modifier.height(40.dp))

                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .clip(CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            GlassCard(modifier = Modifier.size(96.dp)) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MarkEmailRead,
                                        contentDescription = null,
                                        tint = Color(0xFF667EEA),
                                        modifier = Modifier.size(48.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(24.dp))

                        Text(
                            text = "We sent a password reset link to\n${state.email}",
                            color = Color(0xFF9CA3AF),
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 22.sp
                        )

                        Spacer(Modifier.height(40.dp))

                        OutlinedGradientButton(
                            text = "Back to Sign In",
                            onClick = onNavigateBack,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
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

// ─── Email Verification Screen ────────────────────────────────────────────────

@Composable
fun EmailVerificationScreen(
    onNavigateToHome: () -> Unit,
    onNavigateToWelcome: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.emailVerificationState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val contentAlpha = remember { Animatable(0f) }
    val iconScale = remember { Animatable(0.5f) }

    LaunchedEffect(Unit) {
        launch { contentAlpha.animateTo(1f, tween(500, easing = EaseInOutCubic)) }
        launch { iconScale.animateTo(1f, tween(600, easing = EaseOutBack)) }
    }

    LaunchedEffect(state.isEmailVerified) {
        if (state.isEmailVerified) {
            onNavigateToHome()
        }
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.onEmailVerificationEvent(EmailVerificationUiEvent.ClearError)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AuthBackground(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Animated email icon
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .alpha(contentAlpha.value),
                    contentAlignment = Alignment.Center
                ) {
                    GlassCard(modifier = Modifier.size(120.dp)) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Email,
                                contentDescription = null,
                                tint = Color(0xFF667EEA),
                                modifier = Modifier.size(60.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(32.dp))

                Text(
                    text = "Verify your email",
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.alpha(contentAlpha.value)
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    text = if (state.userEmail.isNotEmpty())
                        "We sent a verification link to\n${state.userEmail}"
                    else
                        "Check your email and click the verification link to continue",
                    color = Color(0xFF9CA3AF),
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp,
                    modifier = Modifier
                        .alpha(contentAlpha.value)
                        .padding(horizontal = 8.dp)
                )

                Spacer(Modifier.height(48.dp))

                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(contentAlpha.value)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GradientButton(
                            text = if (state.isCheckingVerification) "Checking..." else "I've verified my email",
                            onClick = {
                                viewModel.onEmailVerificationEvent(EmailVerificationUiEvent.CheckVerification)
                            },
                            isLoading = state.isCheckingVerification,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedGradientButton(
                            text = if (state.resendCooldownSeconds > 0)
                                "Resend in ${state.resendCooldownSeconds}s"
                            else "Resend verification email",
                            onClick = {
                                viewModel.onEmailVerificationEvent(EmailVerificationUiEvent.ResendVerification)
                            },
                            isLoading = state.isResendLoading,
                            enabled = state.resendCooldownSeconds == 0 && !state.isResendLoading,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))

                TextButton(
                    onClick = {
                        viewModel.onEmailVerificationEvent(EmailVerificationUiEvent.Logout)
                        onNavigateToWelcome()
                    },
                    modifier = Modifier.alpha(contentAlpha.value)
                ) {
                    Text(
                        text = "Use a different account",
                        color = Color(0xFF6B7280),
                        fontSize = 14.sp
                    )
                }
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
