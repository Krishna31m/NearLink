package com.nearlink.features.auth.presentation.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nearlink.features.auth.presentation.components.AuthBackground
import com.nearlink.features.auth.presentation.components.GlassCard
import com.nearlink.features.auth.presentation.components.GradientButton
import com.nearlink.features.auth.presentation.components.NearLinkLogo
import com.nearlink.features.auth.presentation.components.OutlinedGradientButton
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun WelcomeScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToSignup: () -> Unit
) {
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.6f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleOffset = remember { Animatable(40f) }
    val subtitleAlpha = remember { Animatable(0f) }
    val cardAlpha = remember { Animatable(0f) }
    val cardOffset = remember { Animatable(60f) }

    LaunchedEffect(Unit) {
        launch {
            logoAlpha.animateTo(1f, tween(600, easing = EaseInOutCubic))
        }
        launch {
            logoScale.animateTo(1f, tween(700, easing = EaseOutBack))
        }
        delay(200)
        launch {
            titleAlpha.animateTo(1f, tween(500, easing = EaseInOutCubic))
            titleOffset.animateTo(0f, tween(500, easing = EaseInOutCubic))
        }
        delay(350)
        launch {
            subtitleAlpha.animateTo(1f, tween(500, easing = EaseInOutCubic))
        }
        delay(500)
        launch {
            cardAlpha.animateTo(1f, tween(500, easing = EaseInOutCubic))
            cardOffset.animateTo(0f, tween(500, easing = EaseInOutCubic))
        }
    }

    AuthBackground(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(1f))

            // Logo & Branding
            NearLinkLogo(
                modifier = Modifier
                    .alpha(logoAlpha.value)
                    .then(
                        Modifier // scale applied via graphicsLayer alternative
                    ),
                size = 80
            )

            Spacer(Modifier.height(32.dp))

            Text(
                text = buildAnnotatedString {
                    append("Connect with\n")
                    withStyle(
                        SpanStyle(
                            color = Color(0xFF667EEA),
                            fontWeight = FontWeight.ExtraBold
                        )
                    ) {
                        append("people nearby")
                    }
                },
                fontSize = 38.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
                lineHeight = 46.sp,
                letterSpacing = (-0.5).sp,
                modifier = Modifier.alpha(titleAlpha.value)
            )

            Spacer(Modifier.height(16.dp))

            Text(
                text = "Discover, chat, and build meaningful\nconnections with people around you.",
                color = Color(0xFF9CA3AF),
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp,
                modifier = Modifier.alpha(subtitleAlpha.value)
            )

            Spacer(Modifier.weight(1f))

            // Feature Pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .alpha(subtitleAlpha.value)
                    .padding(bottom = 40.dp)
            ) {
                listOf("🌍 Nearby", "💬 Real-time", "🔒 Secure").forEach { label ->
                    GlassCard {
                        Text(
                            text = label,
                            color = Color(0xFFD1D5DB),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Action Buttons Card
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(cardAlpha.value)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GradientButton(
                        text = "Get Started",
                        onClick = onNavigateToSignup,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedGradientButton(
                        text = "I already have an account",
                        onClick = onNavigateToLogin,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Text(
                text = "By continuing, you agree to our Terms of Service\nand Privacy Policy",
                color = Color(0xFF6B7280),
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                lineHeight = 16.sp,
                modifier = Modifier
                    .alpha(cardAlpha.value)
                    .padding(bottom = 8.dp)
            )
        }
    }
}
