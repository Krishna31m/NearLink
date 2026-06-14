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
import com.nearlink.features.auth.presentation.state.LoginUiEvent
import com.nearlink.features.auth.presentation.viewmodel.AuthViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    onNavigateBack: () -> Unit,
    onNavigateToSignup: () -> Unit,
    onNavigateToForgotPassword: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToEmailVerification: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.loginState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val cardAlpha = remember { Animatable(0f) }
    val cardOffset = remember { Animatable(50f) }

    val passwordFocusRequester = remember { FocusRequester() }

    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            account?.idToken?.let { token ->
                viewModel.onLoginEvent(LoginUiEvent.GoogleSignIn(token))
            }
        } catch (e: ApiException) {
            viewModel.onLoginEvent(LoginUiEvent.GoogleSignIn(""))
        }
    }

    LaunchedEffect(Unit) {
        launch {
            cardAlpha.animateTo(1f, tween(500, easing = EaseInOutCubic))
            cardOffset.animateTo(0f, tween(500, easing = EaseInOutCubic))
        }
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.onLoginEvent(LoginUiEvent.ClearError)
        }
    }

    LaunchedEffect(state.isSuccess) {
        if (state.isSuccess) {
            viewModel.resetLoginSuccess()
            onNavigateToHome()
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
                // Back button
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

                // Header
                Text(
                    text = "Welcome back",
                    color = Color.White,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    modifier = Modifier.alpha(cardAlpha.value)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Sign in to continue to NearLink",
                    color = Color(0xFF9CA3AF),
                    fontSize = 15.sp,
                    modifier = Modifier.alpha(cardAlpha.value)
                )

                Spacer(Modifier.height(36.dp))

                // Form Card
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
                            onValueChange = { viewModel.onLoginEvent(LoginUiEvent.EmailChanged(it)) },
                            label = "Email address",
                            error = state.emailError,
                            leadingIcon = Icons.Default.Email,
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next,
                            keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                                onNext = { passwordFocusRequester.requestFocus() }
                            ),
                            enabled = !state.isLoading
                        )

                        AuthTextField(
                            value = state.password,
                            onValueChange = { viewModel.onLoginEvent(LoginUiEvent.PasswordChanged(it)) },
                            label = "Password",
                            error = state.passwordError,
                            leadingIcon = Icons.Default.Lock,
                            isPassword = true,
                            isPasswordVisible = state.isPasswordVisible,
                            onTogglePasswordVisibility = {
                                viewModel.onLoginEvent(LoginUiEvent.TogglePasswordVisibility)
                            },
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                            keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                                onDone = { viewModel.onLoginEvent(LoginUiEvent.Login) }
                            ),
                            enabled = !state.isLoading,
                            modifier = Modifier.focusRequester(passwordFocusRequester)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = onNavigateToForgotPassword) {
                                Text(
                                    text = "Forgot password?",
                                    color = Color(0xFF667EEA),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        GradientButton(
                            text = "Sign In",
                            onClick = { viewModel.onLoginEvent(LoginUiEvent.Login) },
                            isLoading = state.isLoading,
                            modifier = Modifier.fillMaxWidth()
                        )

                        DividerWithText(text = "or continue with")

                        GoogleSignInButton(
                            text = "Sign in with Google",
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
                        text = "Don't have an account?",
                        color = Color(0xFF9CA3AF),
                        fontSize = 14.sp
                    )
                    TextButton(onClick = onNavigateToSignup) {
                        Text(
                            text = "Sign up",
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
