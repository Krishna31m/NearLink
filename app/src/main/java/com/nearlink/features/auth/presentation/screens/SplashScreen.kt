package com.nearlink.features.auth.presentation.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nearlink.features.auth.presentation.components.AuthBackground
import com.nearlink.features.auth.presentation.components.NearLinkLogo
import com.nearlink.features.auth.presentation.state.SplashDestination
import com.nearlink.features.auth.presentation.viewmodel.AuthViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    onNavigateToWelcome: () -> Unit,
    onNavigateToEmailVerification: () -> Unit,
    onNavigateToProfileSetup: () -> Unit,
    onNavigateToHome: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val splashDestination by viewModel.splashDestination.collectAsState()

    val logoScale = remember { Animatable(0.3f) }
    val logoAlpha = remember { Animatable(0f) }
    val taglineAlpha = remember { Animatable(0f) }
    val taglineTranslation = remember { Animatable(30f) }

    LaunchedEffect(Unit) {
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = tween(700, easing = EaseOutBack)
            )
        }
        launch {
            logoAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(500, easing = EaseInOutCubic)
            )
        }
        delay(400)
        launch {
            taglineAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(600, easing = EaseInOutCubic)
            )
        }
        launch {
            taglineTranslation.animateTo(
                targetValue = 0f,
                animationSpec = tween(600, easing = EaseInOutCubic)
            )
        }
    }

    LaunchedEffect(splashDestination) {
        when (splashDestination) {
            is SplashDestination.Welcome -> onNavigateToWelcome()
            is SplashDestination.EmailVerification -> onNavigateToEmailVerification()
            is SplashDestination.ProfileSetup -> onNavigateToProfileSetup()
            is SplashDestination.Home -> onNavigateToHome()
            is SplashDestination.NotDetermined -> Unit
        }
    }

    AuthBackground(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                NearLinkLogo(
                    modifier = Modifier
                        .scale(logoScale.value)
                        .alpha(logoAlpha.value),
                    size = 88
                )
                Spacer(Modifier.height(24.dp))
                Text(
                    text = "NearLink",
                    color = Color.White,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp,
                    modifier = Modifier
                        .alpha(taglineAlpha.value)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Connect with people nearby",
                    color = Color(0xFF9CA3AF),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .alpha(taglineAlpha.value)
                        .padding(horizontal = 32.dp)
                )
            }
        }
    }
}
