package com.nearlink.features.videocall.presentation.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.WindowManager
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.accompanist.permissions.*
import com.google.accompanist.systemuicontroller.rememberSystemUiController
import com.nearlink.features.videocall.domain.model.*
import com.nearlink.features.videocall.presentation.components.*
import com.nearlink.features.videocall.presentation.viewmodel.VideoCallViewModel

// ─────────────────────────────────────────────────────────────────────────────
// VideoCallScreen — root orchestrator
// ─────────────────────────────────────────────────────────────────────────────
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun VideoCallScreen(
    targetUserId: String    = "",
    targetUserName: String  = "",
    targetUserAvatar: String = "",
    callType: CallType      = CallType.VIDEO,
    incomingCall: VideoCall? = null,
    onNavigateBack: () -> Unit = {},
    viewModel: VideoCallViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val activity = context as? Activity

    val callState        by viewModel.callState.collectAsStateWithLifecycle()
    val showControls     by viewModel.showControls.collectAsStateWithLifecycle()
    val showBeautyPanel  by viewModel.showBeautyPanel.collectAsStateWithLifecycle()
    val showStatsPanel   by viewModel.showStatsPanel.collectAsStateWithLifecycle()
    val networkQuality   by viewModel.networkQuality.collectAsStateWithLifecycle()
    val rtcStats         by viewModel.rtcStats.collectAsStateWithLifecycle()
    val remoteVideoEnabled by viewModel.remoteVideoEnabled.collectAsStateWithLifecycle()

    // ── Permissions ──────────────────────────────────────────────────────────
    val permissions = rememberMultiplePermissionsState(
        listOf(
            android.Manifest.permission.CAMERA,
            android.Manifest.permission.RECORD_AUDIO,
            android.Manifest.permission.BLUETOOTH_CONNECT,
        )
    )

    // ── Keep screen on during calls ──────────────────────────────────────────
    DisposableEffect(callState) {
        if (callState is CallState.Active || callState is CallState.Connecting) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // ── Screen rotation for fullscreen ───────────────────────────────────────
    val isFullscreen = (callState as? CallState.Active)?.isFullscreen ?: false
    DisposableEffect(isFullscreen) {
        activity?.requestedOrientation = if (isFullscreen)
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        else
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    // ── System UI ────────────────────────────────────────────────────────────
    val systemUiController = rememberSystemUiController()
    DisposableEffect(callState) {
        val isActive = callState is CallState.Active
        systemUiController.isStatusBarVisible = !isActive
        systemUiController.isNavigationBarVisible = !isActive
        onDispose {
            systemUiController.isStatusBarVisible = true
            systemUiController.isNavigationBarVisible = true
        }
    }

    // ── Start outgoing call ──────────────────────────────────────────────────
    LaunchedEffect(Unit) {
        when {
            incomingCall != null -> viewModel.presentIncomingCall(incomingCall)
            targetUserId.isNotEmpty() -> {
                if (!permissions.allPermissionsGranted) {
                    permissions.launchMultiplePermissionRequest()
                } else {
                    viewModel.startCall(
                        currentUserId    = "CURRENT_USER_ID",
                        currentUserName  = "Me",
                        currentUserAvatar = "",
                        targetUserId     = targetUserId,
                        targetUserName   = targetUserName,
                        targetUserAvatar = targetUserAvatar,
                        callType         = callType,
                    )
                }
            }
        }
    }

    // ── Permission denial screen ─────────────────────────────────────────────
    if (!permissions.allPermissionsGranted && targetUserId.isNotEmpty()) {
        PermissionDeniedScreen(
            onRequestPermissions = { permissions.launchMultiplePermissionRequest() },
            onBack = onNavigateBack
        )
        return
    }

    // ── Route to correct sub-screen ──────────────────────────────────────────
    AnimatedContent(
        targetState = callState,
        transitionSpec = {
            fadeIn(tween(300)) togetherWith fadeOut(tween(300))
        },
        label = "call_state_transition"
    ) { state ->
        when (state) {
            is CallState.Idle -> {
                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(500)
                    onNavigateBack()
                }
                Box(Modifier.fillMaxSize().background(Color.Black))
            }

            is CallState.Outgoing -> OutgoingCallScreen(
                call = state.call,
                onCancel = { viewModel.endCall(EndReason.CALLER_CANCELLED) }
            )

            is CallState.Incoming -> IncomingCallScreen(
                call = state.call,
                onAccept = { viewModel.acceptIncomingCall(state.call) },
                onDecline = { viewModel.rejectIncomingCall(state.call) }
            )

            is CallState.Connecting -> ConnectingScreen(state.call)

            is CallState.Active -> {
                Box(Modifier.fillMaxSize()) {
                    ActiveVideoCallScreen(
                        state              = state,
                        viewModel          = viewModel,
                        showControls       = showControls,
                        showBeautyPanel    = showBeautyPanel,
                        showStatsPanel     = showStatsPanel,
                        networkQuality     = networkQuality,
                        rtcStats           = rtcStats,
                        remoteVideoEnabled = remoteVideoEnabled,
                        onEndCall          = { viewModel.endCall() },
                        onTap              = { viewModel.showControlsTemporarily() },
                    )
                }
            }

            is CallState.Reconnecting -> {
                val active = CallState.Active(state.call)
                Box(Modifier.fillMaxSize()) {
                    ActiveVideoCallScreen(
                        state              = active,
                        viewModel          = viewModel,
                        showControls       = false,
                        showBeautyPanel    = false,
                        showStatsPanel     = false,
                        networkQuality     = networkQuality,
                        rtcStats           = rtcStats,
                        remoteVideoEnabled = remoteVideoEnabled,
                        onEndCall          = { viewModel.endCall(EndReason.NETWORK_ERROR) },
                        onTap              = {},
                    )
                    ReconnectingOverlay(state.attempt)
                }
            }

            is CallState.Ended -> CallEndedScreen(
                call     = state.call,
                reason   = state.reason,
                duration = state.call.duration,
                onDismiss = onNavigateBack
            )

            is CallState.Error -> ErrorCallScreen(
                message = state.message,
                onDismiss = onNavigateBack
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// ErrorCallScreen
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun ErrorCallScreen(message: String, onDismiss: () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Color(0xFF0A0010)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            Icon(Icons.Rounded.ErrorOutline, null,
                tint = CallColors.CoralRed, modifier = Modifier.size(56.dp))
            Spacer(Modifier.height(16.dp))
            Text("Call Error", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(message, color = CallColors.TextSecondary, fontSize = 13.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Spacer(Modifier.height(32.dp))
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CallColors.CoralRed)
            ) { Text("Dismiss") }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// PermissionDeniedScreen
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun PermissionDeniedScreen(
    onRequestPermissions: () -> Unit,
    onBack: () -> Unit,
) {
    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A0A14), Color(0xFF060610)))),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Icon(Icons.Rounded.NoPhotography, null,
                tint = CallColors.Amber, modifier = Modifier.size(56.dp))
            Spacer(Modifier.height(16.dp))
            Text("Permissions Required", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(
                "Camera and microphone access are required for video calls.",
                color = CallColors.TextSecondary, fontSize = 13.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(Modifier.height(32.dp))
            Button(onClick = onRequestPermissions,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CallColors.ElectricBlue)) {
                Text("Grant Permissions")
            }
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onBack) {
                Text("Go Back", color = CallColors.TextSecondary)
            }
        }
    }
}

@Composable
fun ConnectingScreen(call: VideoCall) {
    Box(Modifier.fillMaxSize().background(CallColors.DeepBlack), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
             CircularProgressIndicator(color = CallColors.ElectricBlue)
             Spacer(Modifier.height(24.dp))
             Text("Connecting to ${call.calleeName}…", color = Color.White)
        }
    }
}

@Composable
fun CallEndedScreen(call: VideoCall, reason: EndReason, duration: Long, onDismiss: () -> Unit) {
    Box(Modifier.fillMaxSize().background(CallColors.DeepBlack), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
             Icon(Icons.Rounded.CallEnd, null, tint = CallColors.CoralRed, modifier = Modifier.size(64.dp))
             Spacer(Modifier.height(24.dp))
             Text("Call Ended", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
             Text(reason.name, color = CallColors.TextSecondary)
             Spacer(Modifier.height(48.dp))
             Button(onClick = onDismiss) { Text("Back") }
        }
    }
}
