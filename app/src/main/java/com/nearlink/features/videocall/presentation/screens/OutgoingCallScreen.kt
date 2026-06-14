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
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage
import com.nearlink.features.videocall.domain.model.*
import com.nearlink.features.videocall.presentation.components.*

@Composable
fun OutgoingCallScreen(
    call: VideoCall,
    onCancel: () -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "outgoing")

    val dot1 by infiniteTransition.animateFloat(0f, 1f,
        infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "d1")
    val dot2 by infiniteTransition.animateFloat(0f, 1f,
        infiniteRepeatable(tween(600, 200, EaseInOut), RepeatMode.Reverse), label = "d2")
    val dot3 by infiniteTransition.animateFloat(0f, 1f,
        infiniteRepeatable(tween(600, 400, EaseInOut), RepeatMode.Reverse), label = "d3")

    val wave1 by infiniteTransition.animateFloat(0f, 1f,
        infiniteRepeatable(tween(2400, easing = EaseOut)), label = "w1")
    val wave2 by infiniteTransition.animateFloat(0f, 1f,
        infiniteRepeatable(tween(2400, 800, easing = EaseOut)), label = "w2")
    val wave3 by infiniteTransition.animateFloat(0f, 1f,
        infiniteRepeatable(tween(2400, 1600, easing = EaseOut)), label = "w3")

    Box(
        Modifier.fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF080820), Color(0xFF0F0F2A), Color(0xFF050510))
                )
            )
    ) {
        Box(
            Modifier.fillMaxSize()
                .background(
                    Brush.radialGradient(
                        listOf(CallColors.ElectricBlue.copy(0.12f), Color.Transparent),
                        radius = 600f,
                        center = androidx.compose.ui.geometry.Offset(500f, 400f)
                    )
                )
        )

        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2
            val cy = size.height * 0.36f
            listOf(wave1, wave2, wave3).forEach { w ->
                drawCircle(
                    color = Color(0xFF4FC3F7).copy(alpha = (1f - w) * 0.2f),
                    radius = 70.dp.toPx() + w * 200.dp.toPx(),
                    center = androidx.compose.ui.geometry.Offset(cx, cy),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx())
                )
            }
        }

        Column(
            Modifier.fillMaxSize().padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(72.dp))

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
                    null, tint = CallColors.ElectricBlue, modifier = Modifier.size(14.dp)
                )
                Text(
                    "Video Call",
                    color = CallColors.TextSecondary,
                    fontSize = 13.sp,
                    letterSpacing = 0.3.sp
                )
            }

            Spacer(Modifier.height(48.dp))

            Box(contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(148.dp).clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(CallColors.ElectricBlue.copy(0.35f), Color.Transparent)
                            )
                        ).blur(28.dp)
                )
                if (call.calleeAvatar.isNotEmpty()) {
                    AsyncImage(
                        model = call.calleeAvatar,
                        contentDescription = call.calleeName,
                        modifier = Modifier.size(120.dp).clip(CircleShape)
                            .border(3.dp,
                                Brush.linearGradient(listOf(CallColors.ElectricBlue, CallColors.Teal)),
                                CircleShape)
                    )
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(120.dp).clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(CallColors.ElectricBlue, CallColors.Teal))
                            )
                    ) {
                        Text(
                            call.calleeName.take(2).uppercase(),
                            color = Color.White,
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            Text(call.calleeName,
                color = CallColors.TextPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text("Calling", color = CallColors.TextSecondary, fontSize = 15.sp)
                listOf(dot1, dot2, dot3).forEach { alpha ->
                    Box(
                        Modifier.size(5.dp).clip(CircleShape)
                            .background(CallColors.ElectricBlue.copy(alpha = alpha))
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 64.dp)
            ) {
                EndCallButton(onClick = onCancel)
                Spacer(Modifier.height(12.dp))
                Text("Cancel", color = CallColors.TextSecondary, fontSize = 13.sp)
            }
        }
    }
}
