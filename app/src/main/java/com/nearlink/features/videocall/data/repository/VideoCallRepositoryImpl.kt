package com.nearlink.features.videocall.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.ktx.toObject
import com.google.firebase.storage.FirebaseStorage
import com.nearlink.features.videocall.domain.model.*
import com.nearlink.features.videocall.domain.repository.VideoCallRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

// ─────────────────────────────────────────────────────────────────────────────
// VideoCallRepositoryImpl — Firestore-backed signaling + call log storage
// ─────────────────────────────────────────────────────────────────────────────
@Singleton
class VideoCallRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage,
) : VideoCallRepository {

    // Firestore collection paths
    companion object {
        const val CALLS_COLLECTION     = "video_calls"
        const val CALL_LOGS_COLLECTION = "call_logs"
        const val SIGNALING_COLLECTION = "signaling_events"
        const val USERS_COLLECTION     = "users"
        const val TOKEN_FUNCTION_URL   = "https://YOUR_REGION-YOUR_PROJECT.cloudfunctions.net/generateAgoraToken"
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Agora token — calls Cloud Function
    // ─────────────────────────────────────────────────────────────────────────
    override suspend fun fetchAgoraToken(channelName: String, uid: Int): Result<String> {
        return try {
            // In production: call your Cloud Function
            // For dev/testing: return a temp token from Agora console
            // val url = "$TOKEN_FUNCTION_URL?channel=$channelName&uid=$uid"
            // val token = URL(url).readText()
            // Result.success(token)
            Result.success("TEMP_TOKEN_$channelName") // Replace with real token fetch
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Signaling — initiate call
    // ─────────────────────────────────────────────────────────────────────────
    override suspend fun initiateCall(call: VideoCall): Result<VideoCall> {
        return try {
            val callData = mapOf(
                "callId"       to call.callId,
                "channelName"  to call.channelName,
                "callerId"     to call.callerId,
                "callerName"   to call.callerName,
                "callerAvatar" to call.callerAvatar,
                "calleeId"     to call.calleeId,
                "calleeName"   to call.calleeName,
                "calleeAvatar" to call.calleeAvatar,
                "callType"     to call.callType.name,
                "status"       to CallStatus.RINGING.name,
                "startTime"    to call.startTime,
                "agoraToken"   to call.agoraToken,
                "uid"          to call.uid,
                "endTime"      to 0L,
                "duration"     to 0L,
            )
            firestore.collection(CALLS_COLLECTION)
                .document(call.callId)
                .set(callData)
                .await()

            // Signal the callee via their user document
            firestore.collection(USERS_COLLECTION)
                .document(call.calleeId)
                .update("activeCallId", call.callId)
                .await()

            Result.success(call)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Accept call
    // ─────────────────────────────────────────────────────────────────────────
    override suspend fun acceptCall(callId: String): Result<VideoCall> {
        return try {
            firestore.collection(CALLS_COLLECTION)
                .document(callId)
                .update("status", CallStatus.CONNECTING.name)
                .await()

            val snap = firestore.collection(CALLS_COLLECTION)
                .document(callId)
                .get()
                .await()

            val data = snap.data ?: return Result.failure(Exception("Call not found"))
            val call = data.toVideoCall()
            Result.success(call)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Reject call
    // ─────────────────────────────────────────────────────────────────────────
    override suspend fun rejectCall(callId: String, reason: EndReason): Result<Unit> {
        return try {
            firestore.collection(CALLS_COLLECTION)
                .document(callId)
                .update(
                    mapOf(
                        "status"    to CallStatus.REJECTED.name,
                        "endTime"   to System.currentTimeMillis(),
                        "endReason" to reason.name,
                    )
                ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // End call
    // ─────────────────────────────────────────────────────────────────────────
    override suspend fun endCall(callId: String, reason: EndReason): Result<Unit> {
        return try {
            val endTime = System.currentTimeMillis()
            val snap = firestore.collection(CALLS_COLLECTION)
                .document(callId).get().await()
            val startTime = snap.getLong("startTime") ?: endTime
            val duration = endTime - startTime

            firestore.collection(CALLS_COLLECTION)
                .document(callId)
                .update(
                    mapOf(
                        "status"    to CallStatus.ENDED.name,
                        "endTime"   to endTime,
                        "duration"  to duration,
                        "endReason" to reason.name,
                    )
                ).await()

            // Clear activeCallId from both users
            val callerId = snap.getString("callerId") ?: ""
            val calleeId = snap.getString("calleeId") ?: ""
            listOf(callerId, calleeId).forEach { uid ->
                if (uid.isNotEmpty()) {
                    firestore.collection(USERS_COLLECTION)
                        .document(uid)
                        .update("activeCallId", "")
                        .await()
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Cancel outgoing call
    // ─────────────────────────────────────────────────────────────────────────
    override suspend fun cancelOutgoingCall(callId: String): Result<Unit> {
        return try {
            firestore.collection(CALLS_COLLECTION)
                .document(callId)
                .update(
                    mapOf(
                        "status"    to CallStatus.MISSED.name,
                        "endTime"   to System.currentTimeMillis(),
                        "endReason" to EndReason.CALLER_CANCELLED.name,
                    )
                ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Heartbeat — keeps call alive
    // ─────────────────────────────────────────────────────────────────────────
    override suspend fun sendHeartbeat(callId: String): Result<Unit> {
        return try {
            firestore.collection(CALLS_COLLECTION)
                .document(callId)
                .update("lastHeartbeat", System.currentTimeMillis())
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Observe incoming calls via user document listener
    // ─────────────────────────────────────────────────────────────────────────
    override fun observeIncomingCalls(userId: String): Flow<VideoCall?> = callbackFlow {
        var callListener: ListenerRegistration? = null

        val userListener = firestore.collection(USERS_COLLECTION)
            .document(userId)
            .addSnapshotListener { snap, error ->
                if (error != null || snap == null) { trySend(null); return@addSnapshotListener }

                val activeCallId = snap.getString("activeCallId") ?: ""
                callListener?.remove()

                if (activeCallId.isNotEmpty()) {
                    callListener = firestore.collection(CALLS_COLLECTION)
                        .document(activeCallId)
                        .addSnapshotListener { callSnap, callError ->
                            if (callError != null || callSnap == null) {
                                trySend(null); return@addSnapshotListener
                            }
                            val data = callSnap.data
                            if (data != null) {
                                val call = data.toVideoCall()
                                // Only surface it when status is RINGING and callee is this user
                                if (call.status == CallStatus.RINGING && call.calleeId == userId) {
                                    trySend(call)
                                } else {
                                    trySend(null)
                                }
                            } else {
                                trySend(null)
                            }
                        }
                } else {
                    trySend(null)
                }
            }

        awaitClose {
            userListener.remove()
            callListener?.remove()
        }
    }.distinctUntilChanged()

    // ─────────────────────────────────────────────────────────────────────────
    // Observe call status changes
    // ─────────────────────────────────────────────────────────────────────────
    override fun observeCallStatus(callId: String): Flow<CallStatus> = callbackFlow {
        val listener = firestore.collection(CALLS_COLLECTION)
            .document(callId)
            .addSnapshotListener { snap, error ->
                if (error != null || snap == null) return@addSnapshotListener
                val statusStr = snap.getString("status") ?: return@addSnapshotListener
                trySend(CallStatus.valueOf(statusStr))
            }
        awaitClose { listener.remove() }
    }.distinctUntilChanged()

    // ─────────────────────────────────────────────────────────────────────────
    // Call logs
    // ─────────────────────────────────────────────────────────────────────────
    override suspend fun saveCallLog(log: CallLog): Result<Unit> {
        return try {
            val data = mapOf(
                "logId"      to log.logId,
                "callId"     to log.callId,
                "peerId"     to log.peerId,
                "peerName"   to log.peerName,
                "peerAvatar" to log.peerAvatar,
                "callType"   to log.callType.name,
                "direction"  to log.direction.name,
                "status"     to log.status.name,
                "startTime"  to log.startTime,
                "duration"   to log.duration,
            )
            firestore.collection(CALL_LOGS_COLLECTION)
                .document(log.logId)
                .set(data)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun observeCallLogs(userId: String): Flow<List<CallLog>> = callbackFlow {
        val listener = firestore.collection(CALL_LOGS_COLLECTION)
            .whereEqualTo("peerId", userId)
            .orderBy("startTime", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener { snap, error ->
                if (error != null || snap == null) { trySend(emptyList()); return@addSnapshotListener }
                val logs = snap.documents.mapNotNull { doc ->
                    doc.data?.toCallLog()
                }
                trySend(logs)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun deleteCallLog(logId: String): Result<Unit> {
        return try {
            firestore.collection(CALL_LOGS_COLLECTION).document(logId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun clearCallHistory(userId: String): Result<Unit> {
        return try {
            val batch = firestore.batch()
            val docs = firestore.collection(CALL_LOGS_COLLECTION)
                .whereEqualTo("peerId", userId)
                .get().await()
            docs.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Recording stubs (production: integrate Agora Cloud Recording REST API)
    // ─────────────────────────────────────────────────────────────────────────
    override suspend fun startCloudRecording(callId: String, channelName: String): Result<String> {
        return try {
            // POST https://api.agora.io/v1/apps/{appid}/cloud_recording/acquire
            // POST .../cloud_recording/resourceid/{resourceId}/mode/mix/start
            val resourceId = UUID.randomUUID().toString()
            firestore.collection(CALLS_COLLECTION)
                .document(callId)
                .update("recordingResourceId", resourceId)
                .await()
            Result.success(resourceId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun stopCloudRecording(callId: String, resourceId: String): Result<String> {
        return try {
            // POST .../cloud_recording/resourceid/{resourceId}/sid/{sid}/mode/mix/stop
            val recordingUrl = "https://storage.nearlink.app/recordings/$callId.mp4"
            firestore.collection(CALLS_COLLECTION)
                .document(callId)
                .update("recordingUrl", recordingUrl)
                .await()
            Result.success(recordingUrl)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun saveLocalRecording(callId: String, filePath: String): Result<Unit> {
        return try {
            firestore.collection(CALLS_COLLECTION)
                .document(callId)
                .update("localRecordingPath", filePath)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Screenshot upload
    // ─────────────────────────────────────────────────────────────────────────
    override suspend fun uploadCallScreenshot(callId: String, bitmap: ByteArray): Result<String> {
        return try {
            val ref = storage.reference
                .child("call_screenshots/$callId/${System.currentTimeMillis()}.jpg")
            
            var lastException: Exception? = null
            for (attempt in 1..3) {
                try {
                    ref.putBytes(bitmap).await()
                    val url = ref.downloadUrl.await().toString()
                    return Result.success(url)
                } catch (e: Exception) {
                    lastException = e
                    if (attempt < 3) kotlinx.coroutines.delay(1000L * attempt)
                }
            }
            Result.failure(lastException ?: Exception("Upload failed after 3 attempts"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Extension mappers
    // ─────────────────────────────────────────────────────────────────────────
    private fun Map<String, Any>.toVideoCall() = VideoCall(
        callId       = getString("callId"),
        channelName  = getString("channelName"),
        callerId     = getString("callerId"),
        callerName   = getString("callerName"),
        callerAvatar = getString("callerAvatar"),
        calleeId     = getString("calleeId"),
        calleeName   = getString("calleeName"),
        calleeAvatar = getString("calleeAvatar"),
        callType     = CallType.valueOf(getString("callType").ifEmpty { "VIDEO" }),
        status       = CallStatus.valueOf(getString("status").ifEmpty { "RINGING" }),
        startTime    = (get("startTime") as? Long) ?: 0L,
        endTime      = (get("endTime") as? Long) ?: 0L,
        duration     = (get("duration") as? Long) ?: 0L,
        agoraToken   = getString("agoraToken"),
        uid          = (get("uid") as? Long)?.toInt() ?: 0,
        endReason    = getString("endReason").ifEmpty { EndReason.NORMAL.name },
    )

    private fun Map<String, Any>.toCallLog() = CallLog(
        logId      = getString("logId"),
        callId     = getString("callId"),
        peerId     = getString("peerId"),
        peerName   = getString("peerName"),
        peerAvatar = getString("peerAvatar"),
        callType   = CallType.valueOf(getString("callType").ifEmpty { "VIDEO" }),
        direction  = CallDirection.valueOf(getString("direction").ifEmpty { "OUTGOING" }),
        status     = CallStatus.valueOf(getString("status").ifEmpty { "ENDED" }),
        startTime  = (get("startTime") as? Long) ?: 0L,
        duration   = (get("duration") as? Long) ?: 0L,
    )

    private fun Map<String, Any>.getString(key: String) = (get(key) as? String) ?: ""
}
