package com.nearlink.features.videocall.presentation.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage
import com.nearlink.features.videocall.domain.model.*
import com.nearlink.features.videocall.presentation.components.*

// ─────────────────────────────────────────────────────────────────────────────
// IncomingCallScreen
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun IncomingCallScreen(
    call: VideoCall,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "ripple")

    val ripple1 by infiniteTransition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(2000, easing = EaseOut)), label = "r1"
    )
    val ripple2 by infiniteTransition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(2000, 700, easing = EaseOut)), label = "r2"
    )
    val ripple3 by infiniteTransition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(2000, 1400, easing = EaseOut)), label = "r3"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF0D0D1A),
                        Color(0xFF12082A),
                        Color(0xFF0A0A0F),
                    )
                )
            )
    ) {
        Box(
            modifier = Modifier.fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            CallColors.NeonPurple.copy(alpha = 0.15f),
                            Color.Transparent
                        ),
                        radius = 800f,
                        center = androidx.compose.ui.geometry.Offset(200f, 300f)
                    )
                )
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2
            val cy = size.height * 0.38f
            listOf(ripple1, ripple2, ripple3).forEach { r ->
                drawCircle(
                    color = Color(0xFFBB86FC).copy(alpha = (1f - r) * 0.25f),
                    radius = 80.dp.toPx() + r * 160.dp.toPx(),
                    center = androidx.compose.ui.geometry.Offset(cx, cy),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(80.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(CallColors.Glass10)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(
                    if (call.callType == CallType.VIDEO) Icons.Rounded.Videocam else Icons.Rounded.Call,
                    contentDescription = null,
                    tint = CallColors.NeonPurple,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Incoming ${if (call.callType == CallType.VIDEO) "Video" else "Audio"} Call",
                    color = CallColors.TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.5.sp
                )
            }

            Spacer(Modifier.height(48.dp))

            Box(contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(144.dp).clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(CallColors.NeonPurple.copy(0.4f), Color.Transparent)
                            )
                        )
                        .blur(24.dp)
                )
                if (call.callerAvatar.isNotEmpty()) {
                    AsyncImage(
                        model = call.callerAvatar,
                        contentDescription = call.callerName,
                        modifier = Modifier.size(120.dp).clip(CircleShape)
                            .border(3.dp,
                                Brush.linearGradient(listOf(CallColors.NeonPurple, CallColors.ElectricBlue)),
                                CircleShape
                            )
                    )
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(120.dp).clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(CallColors.NeonPurple, CallColors.ElectricBlue)
                                )
                            )
                            .border(3.dp, CallColors.Glass30, CircleShape)
                    ) {
                        Text(
                            call.callerName.take(2).uppercase(),
                            color = Color.White,
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            Text(
                call.callerName,
                color = CallColors.TextPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "NearLink",
                color = CallColors.TextTertiary,
                fontSize = 14.sp
            )

            Spacer(Modifier.weight(1f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 64.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(CallColors.CoralRed)
                            .clickable(onClick = onDecline)
                    ) {
                        Icon(Icons.Rounded.CallEnd, "Decline",
                            tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Decline", color = CallColors.TextSecondary, fontSize = 13.sp)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val acceptPulse by infiniteTransition.animateFloat(
                        1f, 1.12f,
                        infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "ap"
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(72.dp)
                            .scale(acceptPulse)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(CallColors.Teal, CallColors.GreenActive)
                                )
                            )
                            .clickable(onClick = onAccept)
                    ) {
                        Icon(
                            if (call.callType == CallType.VIDEO) Icons.Rounded.Videocam else Icons.Rounded.Call,
                            "Accept",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Accept", color = CallColors.TextSecondary, fontSize = 13.sp)
                }
            }
        }
    }
}
