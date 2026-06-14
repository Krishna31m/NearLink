package com.nearlink.features.videocall.presentation.screens

import android.view.SurfaceView
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import com.nearlink.features.videocall.domain.model.*
import com.nearlink.features.videocall.presentation.components.*
import com.nearlink.features.videocall.presentation.viewmodel.VideoCallViewModel

// ─────────────────────────────────────────────────────────────────────────────
// ActiveVideoCallScreen
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun ActiveVideoCallScreen(
    state: CallState.Active,
    viewModel: VideoCallViewModel,
    showControls: Boolean,
    showBeautyPanel: Boolean,
    showStatsPanel: Boolean,
    networkQuality: NetworkQuality,
    rtcStats: RtcStats,
    remoteVideoEnabled: Boolean,
    onEndCall: () -> Unit,
    onTap: () -> Unit,
) {
    val call = state.call

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures { onTap() }
            }
    ) {
        // ── REMOTE VIDEO ─────────────────────────────────────────────────────
        if (remoteVideoEnabled) {
            SurfaceVideoView(
                onSurfaceCreated = { surface ->
                    viewModel.setupRemoteVideo(surface, viewModel.getRemoteUid())
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            UserAvatarOverlay(
                name = if (call.callerId == call.calleeId) call.callerName else call.calleeName,
                avatarUrl = call.calleeAvatar,
                modifier = Modifier.fillMaxSize()
            )
        }

        // ── TOP BAR ──────────────────────────────────────────────────────────
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn() + slideInVertically(initialOffsetY = { -it }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { -it }),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(0.7f), Color.Transparent)
                        )
                    )
                    .padding(top = 52.dp, start = 20.dp, end = 20.dp, bottom = 28.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.align(Alignment.Center)) {
                    Text(
                        text = call.calleeName,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    CallDurationBadge(state.duration)
                }

                Row(
                    modifier = Modifier.align(Alignment.TopEnd),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.isRecording) RecordingIndicator()
                    NetworkQualityBadge(networkQuality)
                }

                GlassButton(
                    onClick = { viewModel.toggleStatsPanel() },
                    icon = Icons.Rounded.BarChart,
                    contentDescription = "Stats",
                    size = 36.dp, iconSize = 16.dp,
                    modifier = Modifier.align(Alignment.TopStart)
                )
            }
        }

        // ── FLOATING LOCAL PREVIEW ───────────────────────────────────────────
        if (!state.isPiP) {
            FloatingLocalPreview(
                onSurfaceCreated = { surface -> viewModel.setupLocalPreview(surface) },
                isVideoEnabled = state.localState.isVideoEnabled,
                isFrontCamera = state.localState.isFrontCamera,
                onTap = onTap,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 110.dp, end = 16.dp)
            )
        }

        // ── BOTTOM CONTROL BAR ───────────────────────────────────────────────
        AnimatedVisibility(
            visible = showControls && !showBeautyPanel,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            ControlBar(
                state = state,
                onToggleAudio       = { viewModel.toggleAudio() },
                onToggleVideo       = { viewModel.toggleVideo() },
                onSwitchCamera      = { viewModel.switchCamera() },
                onToggleBeauty      = { viewModel.toggleBeautyPanel() },
                onToggleBlur        = { viewModel.toggleBackgroundBlur() },
                onToggleRecording   = { viewModel.toggleRecording() },
                onToggleFullscreen  = { viewModel.toggleFullscreen() },
                onEndCall           = onEndCall,
            )
        }

        // ── BEAUTY PANEL ─────────────────────────────────────────────────────
        AnimatedVisibility(
            visible = showBeautyPanel,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            BeautyControlPanel(
                state = state,
                beautyOptions = BeautyOptions(),
                onClose = { viewModel.toggleBeautyPanel() },
                onToggleBeauty = { viewModel.toggleBeauty() },
                onToggleBlur = { viewModel.toggleBackgroundBlur() },
                onFilterSelected = { filter, strength ->
                    viewModel.applyBeautyFilter(filter, strength)
                },
                onSmoothChanged = { v ->
                    viewModel.updateBeautyOptions(BeautyOptions(smoothnessLevel = v))
                },
                onBrightnessChanged = { v ->
                    viewModel.updateBeautyOptions(BeautyOptions(brightnessLevel = v))
                },
            )
        }

        // ── STATS OVERLAY ────────────────────────────────────────────────────
        AnimatedVisibility(
            visible = showStatsPanel,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopStart).padding(top = 100.dp, start = 16.dp)
        ) {
            StatsOverlay(stats = rtcStats)
        }
    }
}

@Composable
private fun ControlBar(
    state: CallState.Active,
    onToggleAudio: () -> Unit,
    onToggleVideo: () -> Unit,
    onSwitchCamera: () -> Unit,
    onToggleBeauty: () -> Unit,
    onToggleBlur: () -> Unit,
    onToggleRecording: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onEndCall: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, Color.Black.copy(0.75f), Color.Black.copy(0.9f))
                )
            )
            .padding(start = 20.dp, end = 20.dp, top = 40.dp, bottom = 44.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassButton(
                    onClick = onToggleBlur,
                    icon = Icons.Rounded.BlurOn,
                    contentDescription = "Blur Background",
                    isActive = state.isBackgroundBlur,
                    size = 46.dp
                )
                GlassButton(
                    onClick = onToggleBeauty,
                    icon = Icons.Rounded.AutoAwesome,
                    contentDescription = "Beauty",
                    isActive = state.isBeautyEnabled,
                    size = 46.dp
                )
                GlassButton(
                    onClick = onToggleRecording,
                    icon = if (state.isRecording) Icons.Rounded.StopCircle else Icons.Rounded.FiberManualRecord,
                    contentDescription = "Record",
                    isActive = state.isRecording,
                    size = 46.dp
                )
                GlassButton(
                    onClick = onToggleFullscreen,
                    icon = if (state.isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                    contentDescription = "Fullscreen",
                    size = 46.dp
                )
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassButton(
                    onClick = onToggleAudio,
                    icon = if (state.localState.isAudioEnabled) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                    contentDescription = "Mute",
                    isActive = !state.localState.isAudioEnabled,
                    size = 56.dp
                )

                GlassButton(
                    onClick = onToggleVideo,
                    icon = if (state.localState.isVideoEnabled) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                    contentDescription = "Video",
                    isActive = !state.localState.isVideoEnabled,
                    size = 56.dp
                )

                EndCallButton(onClick = onEndCall)

                GlassButton(
                    onClick = onSwitchCamera,
                    icon = Icons.Rounded.Cameraswitch,
                    contentDescription = "Switch Camera",
                    size = 56.dp
                )

                GlassButton(
                    onClick = {  },
                    icon = Icons.Rounded.VolumeUp,
                    contentDescription = "Speaker",
                    size = 56.dp
                )
            }
        }
    }
}

@Composable
private fun BeautyControlPanel(
    state: CallState.Active,
    beautyOptions: BeautyOptions,
    onClose: () -> Unit,
    onToggleBeauty: () -> Unit,
    onToggleBlur: () -> Unit,
    onFilterSelected: (BeautyFilter, Float) -> Unit,
    onSmoothChanged: (Float) -> Unit,
    onBrightnessChanged: (Float) -> Unit,
) {
    var smoothness by remember { mutableStateOf(beautyOptions.smoothnessLevel) }
    var brightness by remember { mutableStateOf(beautyOptions.brightnessLevel) }
    var filterStrength by remember { mutableStateOf(0.5f) }
    var selectedFilter by remember { mutableStateOf(state.localState.currentFilter) }

    GlassPanel(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Beauty & Effects", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, null, tint = CallColors.TextSecondary)
            }
        }

        Spacer(Modifier.height(4.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            EffectChip(
                label = "Beauty",
                icon = Icons.Rounded.AutoAwesome,
                isActive = state.isBeautyEnabled,
                onClick = onToggleBeauty,
                modifier = Modifier.weight(1f)
            )
            EffectChip(
                label = "Blur BG",
                icon = Icons.Rounded.BlurOn,
                isActive = state.isBackgroundBlur,
                onClick = onToggleBlur,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(12.dp))

        AnimatedVisibility(state.isBeautyEnabled) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                BeautySliderRow("Smooth Skin", smoothness, {
                    smoothness = it; onSmoothChanged(it)
                })
                BeautySliderRow("Brightness", brightness, {
                    brightness = it; onBrightnessChanged(it)
                })
            }
        }

        Spacer(Modifier.height(8.dp))

        Text("Filters", color = CallColors.TextSecondary, fontSize = 12.sp,
            fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(BeautyFilter.values()) { filter ->
                FilterChip(
                    label = filter.displayName,
                    isSelected = selectedFilter == filter,
                    onClick = {
                        selectedFilter = filter
                        onFilterSelected(filter, filterStrength)
                    }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        AnimatedVisibility(selectedFilter != BeautyFilter.NONE) {
            BeautySliderRow("Filter Strength", filterStrength, {
                filterStrength = it
                onFilterSelected(selectedFilter, it)
            })
        }
    }
}

@Composable
private fun EffectChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isActive) CallColors.ElectricBlue.copy(0.3f) else CallColors.Glass10)
            .border(
                1.dp,
                if (isActive) CallColors.ElectricBlue.copy(0.6f) else CallColors.Glass20,
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, null,
            tint = if (isActive) CallColors.ElectricBlue else CallColors.TextSecondary,
            modifier = Modifier.size(16.dp))
        Text(label,
            color = if (isActive) CallColors.ElectricBlue else CallColors.TextSecondary,
            fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun FilterChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (isSelected)
                    Brush.linearGradient(listOf(CallColors.NeonPurple, CallColors.ElectricBlue))
                else Brush.horizontalGradient(listOf(CallColors.Glass10, CallColors.Glass10))
            )
            .border(
                1.dp,
                if (isSelected) Color.Transparent else CallColors.Glass20,
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            label,
            color = if (isSelected) Color.White else CallColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}
