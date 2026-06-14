package com.nearlink.features.videocall.domain.repository

import com.nearlink.features.videocall.domain.model.*
import kotlinx.coroutines.flow.Flow

// ─────────────────────────────────────────────────────────────────────────────
// VideoCallRepository — pure domain contract
// ─────────────────────────────────────────────────────────────────────────────
interface VideoCallRepository {

    // ── Signaling ────────────────────────────────────────────────────────────
    suspend fun initiateCall(call: VideoCall): Result<VideoCall>
    suspend fun acceptCall(callId: String): Result<VideoCall>
    suspend fun rejectCall(callId: String, reason: EndReason): Result<Unit>
    suspend fun endCall(callId: String, reason: EndReason): Result<Unit>
    suspend fun cancelOutgoingCall(callId: String): Result<Unit>
    suspend fun sendHeartbeat(callId: String): Result<Unit>

    // ── Agora Token ──────────────────────────────────────────────────────────
    suspend fun fetchAgoraToken(channelName: String, uid: Int): Result<String>

    // ── Incoming call stream ─────────────────────────────────────────────────
    fun observeIncomingCalls(userId: String): Flow<VideoCall?>
    fun observeCallStatus(callId: String): Flow<CallStatus>

    // ── Call logs ────────────────────────────────────────────────────────────
    suspend fun saveCallLog(log: CallLog): Result<Unit>
    fun observeCallLogs(userId: String): Flow<List<CallLog>>
    suspend fun deleteCallLog(logId: String): Result<Unit>
    suspend fun clearCallHistory(userId: String): Result<Unit>

    // ── Recording ────────────────────────────────────────────────────────────
    suspend fun startCloudRecording(callId: String, channelName: String): Result<String>
    suspend fun stopCloudRecording(callId: String, resourceId: String): Result<String>
    suspend fun saveLocalRecording(callId: String, filePath: String): Result<Unit>

    // ── Screenshot ───────────────────────────────────────────────────────────
    suspend fun uploadCallScreenshot(callId: String, bitmap: ByteArray): Result<String>
}
