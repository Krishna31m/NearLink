package com.nearlink.features.videocall.domain.usecase

import com.nearlink.features.videocall.domain.model.*
import com.nearlink.features.videocall.domain.repository.VideoCallRepository
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject

// ─────────────────────────────────────────────────────────────────────────────
// InitiateCallUseCase
// ─────────────────────────────────────────────────────────────────────────────
class InitiateCallUseCase @Inject constructor(
    private val repository: VideoCallRepository
) {
    suspend operator fun invoke(
        callerId: String,
        callerName: String,
        callerAvatar: String,
        calleeId: String,
        calleeName: String,
        calleeAvatar: String,
        callType: CallType = CallType.VIDEO,
    ): Result<VideoCall> {
        val callId = UUID.randomUUID().toString()
        val channelName = "nearlink_${callId.take(16)}"
        val uid = (100000..999999).random()

        val tokenResult = repository.fetchAgoraToken(channelName, uid)
        if (tokenResult.isFailure) return Result.failure(
            tokenResult.exceptionOrNull() ?: Exception("Token fetch failed")
        )

        val call = VideoCall(
            callId = callId,
            channelName = channelName,
            callerId = callerId,
            callerName = callerName,
            callerAvatar = callerAvatar,
            calleeId = calleeId,
            calleeName = calleeName,
            calleeAvatar = calleeAvatar,
            callType = callType,
            status = CallStatus.RINGING,
            startTime = System.currentTimeMillis(),
            agoraToken = tokenResult.getOrThrow(),
            uid = uid,
        )
        return repository.initiateCall(call)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// AcceptCallUseCase
// ─────────────────────────────────────────────────────────────────────────────
class AcceptCallUseCase @Inject constructor(
    private val repository: VideoCallRepository
) {
    suspend operator fun invoke(callId: String): Result<VideoCall> =
        repository.acceptCall(callId)
}

// ─────────────────────────────────────────────────────────────────────────────
// RejectCallUseCase
// ─────────────────────────────────────────────────────────────────────────────
class RejectCallUseCase @Inject constructor(
    private val repository: VideoCallRepository
) {
    suspend operator fun invoke(callId: String, reason: EndReason = EndReason.DECLINED): Result<Unit> =
        repository.rejectCall(callId, reason)
}

// ─────────────────────────────────────────────────────────────────────────────
// EndCallUseCase
// ─────────────────────────────────────────────────────────────────────────────
class EndCallUseCase @Inject constructor(
    private val repository: VideoCallRepository
) {
    suspend operator fun invoke(callId: String, reason: EndReason = EndReason.NORMAL): Result<Unit> =
        repository.endCall(callId, reason)
}

// ─────────────────────────────────────────────────────────────────────────────
// ObserveIncomingCallsUseCase
// ─────────────────────────────────────────────────────────────────────────────
class ObserveIncomingCallsUseCase @Inject constructor(
    private val repository: VideoCallRepository
) {
    operator fun invoke(userId: String): Flow<VideoCall?> =
        repository.observeIncomingCalls(userId)
}

// ─────────────────────────────────────────────────────────────────────────────
// ObserveCallStatusUseCase
// ─────────────────────────────────────────────────────────────────────────────
class ObserveCallStatusUseCase @Inject constructor(
    private val repository: VideoCallRepository
) {
    operator fun invoke(callId: String): Flow<CallStatus> =
        repository.observeCallStatus(callId)
}

// ─────────────────────────────────────────────────────────────────────────────
// SaveCallLogUseCase
// ─────────────────────────────────────────────────────────────────────────────
class SaveCallLogUseCase @Inject constructor(
    private val repository: VideoCallRepository
) {
    suspend operator fun invoke(
        call: VideoCall,
        direction: CallDirection,
        status: CallStatus,
        duration: Long,
    ): Result<Unit> {
        val log = CallLog(
            logId = UUID.randomUUID().toString(),
            callId = call.callId,
            peerId = if (direction == CallDirection.OUTGOING) call.calleeId else call.callerId,
            peerName = if (direction == CallDirection.OUTGOING) call.calleeName else call.callerName,
            peerAvatar = if (direction == CallDirection.OUTGOING) call.calleeAvatar else call.callerAvatar,
            callType = call.callType,
            direction = direction,
            status = status,
            startTime = call.startTime,
            duration = duration,
        )
        return repository.saveCallLog(log)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// ObserveCallLogsUseCase
// ─────────────────────────────────────────────────────────────────────────────
class ObserveCallLogsUseCase @Inject constructor(
    private val repository: VideoCallRepository
) {
    operator fun invoke(userId: String): Flow<List<CallLog>> =
        repository.observeCallLogs(userId)
}

// ─────────────────────────────────────────────────────────────────────────────
// StartRecordingUseCase
// ─────────────────────────────────────────────────────────────────────────────
class StartRecordingUseCase @Inject constructor(
    private val repository: VideoCallRepository
) {
    suspend operator fun invoke(callId: String, channelName: String): Result<String> =
        repository.startCloudRecording(callId, channelName)
}

// ─────────────────────────────────────────────────────────────────────────────
// StopRecordingUseCase
// ─────────────────────────────────────────────────────────────────────────────
class StopRecordingUseCase @Inject constructor(
    private val repository: VideoCallRepository
) {
    suspend operator fun invoke(callId: String, resourceId: String): Result<String> =
        repository.stopCloudRecording(callId, resourceId)
}
