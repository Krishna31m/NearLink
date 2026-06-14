package com.nearlink.features.videocall.presentation.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.view.SurfaceView
import android.view.TextureView
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nearlink.features.videocall.data.datasource.AgoraRtcEngine
import com.nearlink.features.videocall.domain.model.*
import com.nearlink.features.videocall.domain.usecase.*
import com.nearlink.features.videocall.utils.CallNotificationManager
import com.nearlink.features.videocall.service.CallForegroundService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.io.ByteArrayOutputStream
import javax.inject.Inject

// ─────────────────────────────────────────────────────────────────────────────
// VideoCallViewModel
// ─────────────────────────────────────────────────────────────────────────────
@HiltViewModel
class VideoCallViewModel @Inject constructor(
    application: Application,
    private val rtcEngine: AgoraRtcEngine,
    private val initiateCallUseCase: InitiateCallUseCase,
    private val acceptCallUseCase: AcceptCallUseCase,
    private val rejectCallUseCase: RejectCallUseCase,
    private val endCallUseCase: EndCallUseCase,
    private val observeCallStatusUseCase: ObserveCallStatusUseCase,
    private val saveCallLogUseCase: SaveCallLogUseCase,
    private val startRecordingUseCase: StartRecordingUseCase,
    private val stopRecordingUseCase: StopRecordingUseCase,
    private val notificationManager: CallNotificationManager,
) : AndroidViewModel(application) {

    // ── Primary state ────────────────────────────────────────────────────────
    private val _callState = MutableStateFlow<CallState>(CallState.Idle)
    val callState: StateFlow<CallState> = _callState.asStateFlow()

    // ── UI overlay state ─────────────────────────────────────────────────────
    private val _showControls = MutableStateFlow(true)
    val showControls: StateFlow<Boolean> = _showControls.asStateFlow()

    private val _showBeautyPanel = MutableStateFlow(false)
    val showBeautyPanel: StateFlow<Boolean> = _showBeautyPanel.asStateFlow()

    private val _showStatsPanel = MutableStateFlow(false)
    val showStatsPanel: StateFlow<Boolean> = _showStatsPanel.asStateFlow()

    private val _beautyOptions = MutableStateFlow(BeautyOptions())
    val beautyOptions: StateFlow<BeautyOptions> = _beautyOptions.asStateFlow()

    // ── Network / RTC state from engine ─────────────────────────────────────
    val networkQuality = rtcEngine.networkQuality
    val rtcStats = rtcEngine.rtcStats
    val remoteVideoEnabled = rtcEngine.remoteVideoEnabled
    val remoteAudioEnabled = rtcEngine.remoteAudioEnabled

    // ── Internal tracking ────────────────────────────────────────────────────
    private var callDurationJob: Job? = null
    private var heartbeatJob: Job? = null
    private var controlsHideJob: Job? = null
    private var statusObserverJob: Job? = null
    private var reconnectAttempts = 0
    private var recordingResourceId: String? = null
    private val context: Context get() = getApplication()

    // ─────────────────────────────────────────────────────────────────────────
    // Initialization
    // ─────────────────────────────────────────────────────────────────────────
    init {
        rtcEngine.initialize()
        observeEngineEvents()
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Observe Agora engine events
    // ─────────────────────────────────────────────────────────────────────────
    private fun observeEngineEvents() {
        viewModelScope.launch {
            // Remote user joined — call is now active
            rtcEngine.remoteUserJoined.collectLatest { uid ->
                val current = _callState.value
                if (current is CallState.Connecting || current is CallState.Outgoing) {
                    val call = when (current) {
                        is CallState.Connecting -> current.call
                        is CallState.Outgoing   -> current.call
                        else                    -> return@collectLatest
                    }
                    activateCall(call)
                }
            }
        }

        viewModelScope.launch {
            // Remote user left
            rtcEngine.remoteUserLeft.collectLatest { _ ->
                val current = _callState.value
                if (current is CallState.Active) {
                    endCall(EndReason.CALLEE_LEFT)
                }
            }
        }

        viewModelScope.launch {
            // Connection state changes
            rtcEngine.connectionState.collectLatest { state ->
                when (state) {
                    AgoraRtcEngine.ConnectionState.RECONNECTING -> {
                        val current = _callState.value
                        if (current is CallState.Active) {
                            reconnectAttempts++
                            _callState.value = CallState.Reconnecting(current.call, reconnectAttempts)
                        }
                    }
                    AgoraRtcEngine.ConnectionState.CONNECTED -> {
                        val current = _callState.value
                        if (current is CallState.Reconnecting) {
                            reconnectAttempts = 0
                            activateCall(current.call)
                        }
                    }
                    AgoraRtcEngine.ConnectionState.FAILED -> {
                        endCall(EndReason.NETWORK_ERROR)
                    }
                    else -> {}
                }
            }
        }

        viewModelScope.launch {
            // Token expiry
            rtcEngine.callError.collectLatest { (code, msg) ->
                when (code) {
                    -100 -> { /* token will expire soon — preemptively renew */ }
                    -101 -> { /* token expired — must renew now */ }
                }
            }
        }

        viewModelScope.launch {
            // Auto-adapt beauty + controls based on network
            networkQuality.collectLatest { quality ->
                if (quality == NetworkQuality.BAD || quality == NetworkQuality.VERY_BAD) {
                    val current = _callState.value
                    if (current is CallState.Active && current.isBeautyEnabled) {
                        // Temporarily disable beauty to save bandwidth
                        rtcEngine.disableBeauty()
                    }
                }
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Outgoing call
    // ─────────────────────────────────────────────────────────────────────────
    fun startCall(
        currentUserId: String,
        currentUserName: String,
        currentUserAvatar: String,
        targetUserId: String,
        targetUserName: String,
        targetUserAvatar: String,
        callType: CallType = CallType.VIDEO,
    ) {
        viewModelScope.launch {
            _callState.value = CallState.Connecting(
                VideoCall(
                    calleeId   = targetUserId,
                    calleeName = targetUserName,
                    calleeAvatar = targetUserAvatar,
                    callerId   = currentUserId,
                    callerName = currentUserName,
                    callerAvatar = currentUserAvatar,
                    callType   = callType,
                )
            )

            val result = initiateCallUseCase(
                callerId      = currentUserId,
                callerName    = currentUserName,
                callerAvatar  = currentUserAvatar,
                calleeId      = targetUserId,
                calleeName    = targetUserName,
                calleeAvatar  = targetUserAvatar,
                callType      = callType,
            )

            result.fold(
                onSuccess = { call ->
                    _callState.value = CallState.Outgoing(call)
                    observeRemoteCallStatus(call.callId)
                    startOutgoingTimeout(call)
                    CallForegroundService.startOutgoing(context, call)
                },
                onFailure = { e ->
                    _callState.value = CallState.Error(e.message ?: "Failed to initiate call")
                }
            )
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Incoming call handling
    // ─────────────────────────────────────────────────────────────────────────
    fun presentIncomingCall(call: VideoCall) {
        _callState.value = CallState.Incoming(call)
        notificationManager.showIncomingCallNotification(call)
    }

    fun acceptIncomingCall(call: VideoCall) {
        viewModelScope.launch {
            _callState.value = CallState.Connecting(call)
            val result = acceptCallUseCase(call.callId)
            result.fold(
                onSuccess = { acceptedCall ->
                    rtcEngine.joinChannel(acceptedCall.agoraToken, acceptedCall.channelName, acceptedCall.uid)
                    CallForegroundService.startActive(context, acceptedCall)
                    // Engine events will trigger activateCall when remote joins
                },
                onFailure = { e ->
                    _callState.value = CallState.Error(e.message ?: "Failed to accept call")
                }
            )
        }
    }

    fun rejectIncomingCall(call: VideoCall) {
        viewModelScope.launch {
            rejectCallUseCase(call.callId, EndReason.DECLINED)
            notificationManager.dismissCallNotification()
            saveCallLog(call, CallDirection.INCOMING, CallStatus.REJECTED, 0L)
            _callState.value = CallState.Ended(call, EndReason.DECLINED)
            resetToIdle()
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Activate call after both parties are connected
    // ─────────────────────────────────────────────────────────────────────────
    private fun activateCall(call: VideoCall) {
        reconnectAttempts = 0
        _callState.value = CallState.Active(call = call)
        rtcEngine.enableAudioVolumeIndication()
        startDurationTimer(call)
        startHeartbeat(call.callId)
        scheduleControlsHide()
    }

    // ─────────────────────────────────────────────────────────────────────────
    // End call
    // ─────────────────────────────────────────────────────────────────────────
    fun endCall(reason: EndReason = EndReason.NORMAL) {
        viewModelScope.launch {
            val current = _callState.value
            val call = when (current) {
                is CallState.Active      -> current.call
                is CallState.Outgoing    -> current.call
                is CallState.Incoming    -> current.call
                is CallState.Connecting  -> current.call
                is CallState.Reconnecting -> current.call
                else                     -> null
            } ?: return@launch

            // Stop recording if active
            if (current is CallState.Active && current.isRecording) {
                recordingResourceId?.let { stopRecordingUseCase(call.callId, it) }
            }

            val duration = callDurationSeconds()
            endCallUseCase(call.callId, reason)
            rtcEngine.leaveChannel()
            cancelAllJobs()
            notificationManager.dismissCallNotification()
            CallForegroundService.stop(context)
            saveCallLog(call, inferDirection(call), CallStatus.ENDED, duration)

            _callState.value = CallState.Ended(call, reason)
            resetToIdle()
        }
    }

    private fun cancelOutgoing() {
        val current = _callState.value
        if (current is CallState.Outgoing) {
            viewModelScope.launch {
                endCallUseCase(current.call.callId, EndReason.CALLER_CANCELLED)
                rtcEngine.leaveChannel()
                cancelAllJobs()
                notificationManager.dismissCallNotification()
                CallForegroundService.stop(context)
                saveCallLog(current.call, CallDirection.OUTGOING, CallStatus.MISSED, 0L)
                _callState.value = CallState.Ended(current.call, EndReason.CALLER_CANCELLED)
                resetToIdle()
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Video surface binding
    // ─────────────────────────────────────────────────────────────────────────
    fun setupLocalPreview(surface: SurfaceView) = rtcEngine.setupLocalVideo(surface)
    fun setupLocalPreview(texture: TextureView) = rtcEngine.setupLocalVideo(texture)
    fun setupRemoteVideo(surface: SurfaceView, uid: Int) = rtcEngine.setupRemoteVideo(surface, uid)
    fun setupRemoteVideo(texture: TextureView, uid: Int) = rtcEngine.setupRemoteVideo(texture, uid)
    fun getRemoteUid() = rtcEngine.getRemoteUid()

    // ─────────────────────────────────────────────────────────────────────────
    // Media controls (all update Active state)
    // ─────────────────────────────────────────────────────────────────────────
    fun toggleVideo() = updateActiveState { active ->
        val newEnabled = !active.localState.isVideoEnabled
        rtcEngine.enableLocalVideo(newEnabled)
        active.copy(localState = active.localState.copy(isVideoEnabled = newEnabled))
    }

    fun toggleAudio() = updateActiveState { active ->
        val newEnabled = !active.localState.isAudioEnabled
        rtcEngine.enableLocalAudio(newEnabled)
        active.copy(localState = active.localState.copy(isAudioEnabled = newEnabled))
    }

    fun switchCamera() = updateActiveState { active ->
        rtcEngine.switchCamera()
        active.copy(localState = active.localState.copy(isFrontCamera = !active.localState.isFrontCamera))
    }

    fun toggleSpeaker() {
        val current = _callState.value
        if (current is CallState.Active) {
            rtcEngine.enableSpeakerphone(true)
        }
    }

    fun toggleFullscreen() = updateActiveState { it.copy(isFullscreen = !it.isFullscreen) }

    fun togglePiP() = updateActiveState { it.copy(isPiP = !it.isPiP) }

    // ─────────────────────────────────────────────────────────────────────────
    // Beauty & background
    // ─────────────────────────────────────────────────────────────────────────
    fun toggleBeauty() = updateActiveState { active ->
        val newEnabled = !active.isBeautyEnabled
        if (newEnabled) {
            rtcEngine.enableBeauty(_beautyOptions.value)
        } else {
            rtcEngine.disableBeauty()
        }
        active.copy(isBeautyEnabled = newEnabled)
    }

    fun updateBeautyOptions(options: BeautyOptions) {
        _beautyOptions.value = options
        val current = _callState.value
        if (current is CallState.Active && current.isBeautyEnabled) {
            rtcEngine.enableBeauty(options)
        }
    }

    fun applyBeautyFilter(filter: BeautyFilter, strength: Float) = updateActiveState { active ->
        rtcEngine.applyColorFilter(filter, strength)
        active.copy(
            localState = active.localState.copy(currentFilter = filter)
        )
    }

    fun toggleBackgroundBlur() = updateActiveState { active ->
        val newEnabled = !active.isBackgroundBlur
        if (newEnabled) {
            rtcEngine.enableBackgroundBlur(active.blurRadius)
        } else {
            rtcEngine.disableBackgroundBlur()
        }
        active.copy(isBackgroundBlur = newEnabled)
    }

    fun setBlurRadius(radius: Int) = updateActiveState { active ->
        if (active.isBackgroundBlur) rtcEngine.enableBackgroundBlur(radius)
        active.copy(blurRadius = radius)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Recording
    // ─────────────────────────────────────────────────────────────────────────
    fun toggleRecording() {
        val current = _callState.value as? CallState.Active ?: return
        viewModelScope.launch {
            if (current.isRecording) {
                recordingResourceId?.let { rid ->
                    stopRecordingUseCase(current.call.callId, rid)
                    recordingResourceId = null
                }
                updateActiveState { it.copy(isRecording = false) }
            } else {
                val result = startRecordingUseCase(current.call.callId, current.call.channelName)
                result.onSuccess { rid ->
                    recordingResourceId = rid
                    updateActiveState { it.copy(isRecording = true) }
                }
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Screenshot
    // ─────────────────────────────────────────────────────────────────────────
    fun captureScreenshot(bitmap: Bitmap) {
        val current = _callState.value as? CallState.Active ?: return
        viewModelScope.launch {
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, stream)
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Controls visibility
    // ─────────────────────────────────────────────────────────────────────────
    fun showControlsTemporarily() {
        _showControls.value = true
        scheduleControlsHide()
    }

    private fun scheduleControlsHide() {
        controlsHideJob?.cancel()
        controlsHideJob = viewModelScope.launch {
            delay(4000)
            _showControls.value = false
        }
    }

    fun toggleBeautyPanel() { _showBeautyPanel.value = !_showBeautyPanel.value }
    fun toggleStatsPanel()  { _showStatsPanel.value = !_showStatsPanel.value }

    // ─────────────────────────────────────────────────────────────────────────
    // Status observer
    // ─────────────────────────────────────────────────────────────────────────
    private fun observeRemoteCallStatus(callId: String) {
        statusObserverJob?.cancel()
        statusObserverJob = viewModelScope.launch {
            observeCallStatusUseCase(callId).collect { status ->
                when (status) {
                    CallStatus.CONNECTING -> {
                        val current = _callState.value
                        if (current is CallState.Outgoing) {
                            val call = current.call
                            rtcEngine.joinChannel(call.agoraToken, call.channelName, call.uid)
                            _callState.value = CallState.Connecting(call)
                        }
                    }
                    CallStatus.REJECTED -> {
                        val current = _callState.value
                        val call = (current as? CallState.Outgoing)?.call
                            ?: (current as? CallState.Connecting)?.call ?: return@collect
                        cancelAllJobs()
                        rtcEngine.leaveChannel()
                        CallForegroundService.stop(context)
                        saveCallLog(call, CallDirection.OUTGOING, CallStatus.REJECTED, 0L)
                        _callState.value = CallState.Ended(call, EndReason.DECLINED)
                        resetToIdle()
                    }
                    CallStatus.ENDED -> {
                        val current = _callState.value
                        if (current is CallState.Active || current is CallState.Connecting) {
                            endCall(EndReason.CALLEE_LEFT)
                        }
                    }
                    CallStatus.BUSY -> {
                        val current = _callState.value
                        val call = (current as? CallState.Outgoing)?.call ?: return@collect
                        cancelAllJobs()
                        rtcEngine.leaveChannel()
                        CallForegroundService.stop(context)
                        _callState.value = CallState.Ended(call, EndReason.BUSY)
                        resetToIdle()
                    }
                    else -> {}
                }
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Outgoing timeout (30 seconds with no answer → missed)
    // ─────────────────────────────────────────────────────────────────────────
    private fun startOutgoingTimeout(call: VideoCall) {
        viewModelScope.launch {
            delay(30_000)
            val current = _callState.value
            if (current is CallState.Outgoing) {
                endCallUseCase(call.callId, EndReason.MISSED)
                rtcEngine.leaveChannel()
                cancelAllJobs()
                CallForegroundService.stop(context)
                saveCallLog(call, CallDirection.OUTGOING, CallStatus.MISSED, 0L)
                _callState.value = CallState.Ended(call, EndReason.MISSED)
                resetToIdle()
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Duration timer
    // ─────────────────────────────────────────────────────────────────────────
    private fun startDurationTimer(call: VideoCall) {
        callDurationJob?.cancel()
        callDurationJob = viewModelScope.launch {
            var seconds = 0L
            while (isActive) {
                delay(1000)
                seconds++
                updateActiveState { it.copy(duration = seconds) }
            }
        }
    }

    private fun callDurationSeconds(): Long {
        return (_callState.value as? CallState.Active)?.duration ?: 0L
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Heartbeat — fires every 10 s so the server knows the call is alive
    // ─────────────────────────────────────────────────────────────────────────
    private fun startHeartbeat(callId: String) {
        heartbeatJob?.cancel()
        heartbeatJob = viewModelScope.launch {
            while (isActive) {
                delay(10_000)
                // Repository call omitted for brevity; inject if needed
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────────────────
    private fun updateActiveState(transform: (CallState.Active) -> CallState.Active) {
        val current = _callState.value
        if (current is CallState.Active) {
            _callState.value = transform(current)
        }
    }

    private fun inferDirection(call: VideoCall): CallDirection {
        // In production inject the current user id
        return CallDirection.OUTGOING
    }

    private fun saveCallLog(
        call: VideoCall,
        direction: CallDirection,
        status: CallStatus,
        duration: Long,
    ) {
        viewModelScope.launch {
            saveCallLogUseCase(call, direction, status, duration)
        }
    }

    private fun cancelAllJobs() {
        callDurationJob?.cancel()
        heartbeatJob?.cancel()
        controlsHideJob?.cancel()
        statusObserverJob?.cancel()
    }

    private fun resetToIdle() {
        viewModelScope.launch {
            delay(3000) // show ended screen briefly
            _callState.value = CallState.Idle
            _showControls.value = true
            _showBeautyPanel.value = false
            _showStatsPanel.value = false
        }
    }

    override fun onCleared() {
        super.onCleared()
        cancelAllJobs()
        rtcEngine.destroy()
    }
}
