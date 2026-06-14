package com.nearlink.features.videocall.domain.model

import kotlinx.serialization.Serializable

// ─────────────────────────────────────────────────────────────────────────────
// CallState — exhaustive sealed class for every possible call lifecycle state
// ─────────────────────────────────────────────────────────────────────────────
sealed class CallState {
    object Idle : CallState()
    data class Outgoing(val call: VideoCall) : CallState()
    data class Incoming(val call: VideoCall) : CallState()
    data class Connecting(val call: VideoCall) : CallState()
    data class Active(
        val call: VideoCall,
        val duration: Long = 0L,
        val localState: LocalMediaState = LocalMediaState(),
        val remoteState: RemoteMediaState = RemoteMediaState(),
        val networkQuality: NetworkQuality = NetworkQuality.UNKNOWN,
        val isFullscreen: Boolean = false,
        val isPiP: Boolean = false,
        val isRecording: Boolean = false,
        val isBeautyEnabled: Boolean = false,
        val isBackgroundBlur: Boolean = false,
        val beautyIntensity: Float = 0.5f,
        val blurRadius: Int = 10,
    ) : CallState()
    data class Reconnecting(val call: VideoCall, val attempt: Int) : CallState()
    data class Ended(val call: VideoCall, val reason: EndReason) : CallState()
    data class Error(val message: String, val code: Int = -1) : CallState()
}

// ─────────────────────────────────────────────────────────────────────────────
// VideoCall — core call entity
// ─────────────────────────────────────────────────────────────────────────────
@Serializable
data class VideoCall(
    val callId: String = "",
    val channelName: String = "",
    val callerId: String = "",
    val callerName: String = "",
    val callerAvatar: String = "",
    val calleeId: String = "",
    val calleeName: String = "",
    val calleeAvatar: String = "",
    val callType: CallType = CallType.VIDEO,
    val status: CallStatus = CallStatus.RINGING,
    val startTime: Long = 0L,
    val endTime: Long = 0L,
    val duration: Long = 0L,
    val agoraToken: String = "",
    val uid: Int = 0,
    val recordingUrl: String = "",
    val thumbnailUrl: String = "",
    val endReason: String = EndReason.NORMAL.name,
)

@Serializable
enum class CallType { VIDEO, AUDIO }

@Serializable
enum class CallStatus {
    RINGING, CONNECTING, ACTIVE, ENDED, MISSED, REJECTED, BUSY, NO_ANSWER
}

enum class EndReason {
    NORMAL, DECLINED, MISSED, BUSY, TIMEOUT, NETWORK_ERROR,
    CALLER_CANCELLED, CALLEE_LEFT, RECORDING_ERROR
}

// ─────────────────────────────────────────────────────────────────────────────
// Media state models
// ─────────────────────────────────────────────────────────────────────────────
data class LocalMediaState(
    val isVideoEnabled: Boolean = true,
    val isAudioEnabled: Boolean = true,
    val isFrontCamera: Boolean = true,
    val isScreenSharing: Boolean = false,
    val isTorchOn: Boolean = false,
    val currentFilter: BeautyFilter = BeautyFilter.NONE,
    val zoomLevel: Float = 1.0f,
)

data class RemoteMediaState(
    val isVideoEnabled: Boolean = true,
    val isAudioEnabled: Boolean = true,
    val isConnected: Boolean = false,
    val uid: Int = 0,
)

// ─────────────────────────────────────────────────────────────────────────────
// Network quality
// ─────────────────────────────────────────────────────────────────────────────
enum class NetworkQuality(val label: String, val color: Long) {
    UNKNOWN("Unknown", 0xFF9E9E9E),
    EXCELLENT("Excellent", 0xFF4CAF50),
    GOOD("Good", 0xFF8BC34A),
    POOR("Poor", 0xFFFF9800),
    BAD("Bad", 0xFFF44336),
    VERY_BAD("Very Bad", 0xFF9C27B0),
    DOWN("No Network", 0xFF212121),
}

// ─────────────────────────────────────────────────────────────────────────────
// Beauty / Filter models
// ─────────────────────────────────────────────────────────────────────────────
enum class BeautyFilter(val displayName: String) {
    NONE("None"),
    SMOOTH("Smooth Skin"),
    BRIGHTENING("Brightening"),
    ROSY("Rosy"),
    NATURAL("Natural"),
    VIVID("Vivid"),
    COOL("Cool Tone"),
    WARM("Warm Tone"),
}

data class BeautyOptions(
    val smoothnessLevel: Float = 0.5f,
    val brightnessLevel: Float = 0.5f,
    val rednessLevel: Float = 0.5f,
    val sharpnessLevel: Float = 0.3f,
    val filter: BeautyFilter = BeautyFilter.NONE,
    val filterStrength: Float = 0.5f,
)

// ─────────────────────────────────────────────────────────────────────────────
// Call log entry for history
// ─────────────────────────────────────────────────────────────────────────────
@Serializable
data class CallLog(
    val logId: String = "",
    val callId: String = "",
    val peerId: String = "",
    val peerName: String = "",
    val peerAvatar: String = "",
    val callType: CallType = CallType.VIDEO,
    val direction: CallDirection = CallDirection.OUTGOING,
    val status: CallStatus = CallStatus.ENDED,
    val startTime: Long = 0L,
    val duration: Long = 0L,
    val thumbnailUrl: String = "",
)

enum class CallDirection { OUTGOING, INCOMING }

// ─────────────────────────────────────────────────────────────────────────────
// RTC stats snapshot
// ─────────────────────────────────────────────────────────────────────────────
data class RtcStats(
    val txBitrate: Int = 0,          // kbps
    val rxBitrate: Int = 0,
    val txPacketLossRate: Float = 0f, // 0–100 %
    val rxPacketLossRate: Float = 0f,
    val rtt: Int = 0,                 // ms
    val txResolutionWidth: Int = 0,
    val txResolutionHeight: Int = 0,
    val rxResolutionWidth: Int = 0,
    val rxResolutionHeight: Int = 0,
    val txFrameRate: Int = 0,
    val rxFrameRate: Int = 0,
    val cpuAppUsage: Double = 0.0,
    val cpuTotalUsage: Double = 0.0,
    val memoryAppUsage: Double = 0.0,
)

// ─────────────────────────────────────────────────────────────────────────────
// Signaling event — what gets written to Firestore
// ─────────────────────────────────────────────────────────────────────────────
@Serializable
data class SignalingEvent(
    val eventId: String = "",
    val callId: String = "",
    val type: SignalingType = SignalingType.CALL_INITIATED,
    val senderId: String = "",
    val receiverId: String = "",
    val payload: String = "", // JSON payload
    val timestamp: Long = 0L,
)

enum class SignalingType {
    CALL_INITIATED,
    CALL_ACCEPTED,
    CALL_REJECTED,
    CALL_ENDED,
    CALL_BUSY,
    ICE_CANDIDATE,
    HEARTBEAT,
}
