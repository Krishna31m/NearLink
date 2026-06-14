// ═══════════════════════════════════════════════════════════════════════════
// Firebase Cloud Functions — NearLink Module 8
// functions/src/index.ts
// Deploy: firebase deploy --only functions
// ═══════════════════════════════════════════════════════════════════════════

import * as functions from "firebase-functions";
import * as admin from "firebase-admin";
import { RtcTokenBuilder, RtcRole } from "agora-access-token";

admin.initializeApp();

const APP_ID          = functions.config().agora.app_id;
const APP_CERTIFICATE = functions.config().agora.app_certificate;
const TOKEN_EXPIRY_S  = 3600; // 1 hour

// ── generateAgoraToken ──────────────────────────────────────────────────────
// HTTPS callable: generates a short-lived Agora RTC token for a channel+uid.
// Validates that the caller is the authenticated Firebase user.
export const generateAgoraToken = functions.https.onCall(
  async (data, context) => {
    if (!context.auth) {
      throw new functions.https.HttpsError(
        "unauthenticated",
        "Must be authenticated."
      );
    }

    const { channelName, uid } = data as { channelName: string; uid: number };

    if (!channelName || uid === undefined) {
      throw new functions.https.HttpsError(
        "invalid-argument",
        "channelName and uid are required."
      );
    }

    const expirationTime = Math.floor(Date.now() / 1000) + TOKEN_EXPIRY_S;

    const token = RtcTokenBuilder.buildTokenWithUid(
      APP_ID,
      APP_CERTIFICATE,
      channelName,
      uid,
      RtcRole.PUBLISHER,
      expirationTime
    );

    return { token, expiresAt: expirationTime * 1000 };
  }
);

// ── notifyIncomingCall ──────────────────────────────────────────────────────
// Triggered when a new call doc is created; sends FCM to the callee.
export const notifyIncomingCall = functions.firestore
  .document("video_calls/{callId}")
  .onCreate(async (snap, context) => {
    const call = snap.data();
    if (!call || call.status !== "RINGING") return null;

    // Fetch callee's FCM token
    const calleeDoc = await admin.firestore()
      .collection("users")
      .doc(call.calleeId)
      .get();

    const fcmToken: string | undefined = calleeDoc.data()?.fcmToken;
    if (!fcmToken) {
      functions.logger.warn("No FCM token for callee", call.calleeId);
      return null;
    }

    const message = {
      token: fcmToken,
      data: {
        type:        "INCOMING_CALL",
        callId:      context.params.callId,
        callerId:    call.callerId,
        callerName:  call.callerName,
        callerAvatar: call.callerAvatar ?? "",
        callType:    call.callType,
        channelName: call.channelName,
        agoraToken:  call.agoraToken,
        uid:         String(call.uid),
      },
      android: {
        priority: "high" as const,
        ttl:      30_000, // 30 seconds
      },
      apns: {
        headers: { "apns-priority": "10", "apns-expiration": "30" },
        payload: {
          aps: {
            alert: {
              title: "Incoming Video Call",
              body:  call.callerName,
            },
            sound:    "default",
            category: "CALL",
            badge:    1,
          },
        },
      },
    };

    try {
      await admin.messaging().send(message);
      functions.logger.info("FCM sent for call", context.params.callId);
    } catch (err) {
      functions.logger.error("FCM send failed", err);
    }
    return null;
  });

// ── notifyCallEnded ─────────────────────────────────────────────────────────
// Sends a silent FCM to dismiss the incoming call notification when call ends.
export const notifyCallEnded = functions.firestore
  .document("video_calls/{callId}")
  .onUpdate(async (change, context) => {
    const before = change.before.data();
    const after  = change.after.data();

    if (!before || !after) return null;
    if (before.status === after.status) return null;

    // Only care about terminal state transitions
    const terminalStatuses = ["ENDED", "REJECTED", "MISSED"];
    if (!terminalStatuses.includes(after.status)) return null;

    // Notify BOTH parties so they can dismiss the notification
    const targets = [after.callerId, after.calleeId].filter(Boolean);
    for (const uid of targets) {
      const userDoc = await admin.firestore().collection("users").doc(uid).get();
      const token: string | undefined = userDoc.data()?.fcmToken;
      if (!token) continue;

      await admin.messaging().send({
        token,
        data: {
          type:   "CALL_ENDED",
          callId: context.params.callId,
          reason: after.endReason ?? "NORMAL",
        },
        android: { priority: "high" as const },
      }).catch((e) => functions.logger.warn("FCM call_ended failed", e));
    }
    return null;
  });

// ── cleanupStaleCalls ───────────────────────────────────────────────────────
// Scheduled function: marks calls with no heartbeat for >60s as ended.
export const cleanupStaleCalls = functions.pubsub
  .schedule("every 2 minutes")
  .onRun(async () => {
    const cutoff = Date.now() - 60_000;
    const stale = await admin.firestore()
      .collection("video_calls")
      .where("status", "in", ["RINGING", "CONNECTING", "ACTIVE"])
      .where("lastHeartbeat", "<", cutoff)
      .get();

    const batch = admin.firestore().batch();
    stale.forEach((doc) => {
      batch.update(doc.ref, {
        status:    "ENDED",
        endTime:   Date.now(),
        endReason: "TIMEOUT",
      });
    });
    await batch.commit();
    functions.logger.info(`Cleaned up ${stale.size} stale calls`);
    return null;
  });

// ── package.json dependencies ───────────────────────────────────────────────
// {
//   "dependencies": {
//     "firebase-admin": "^11.11.1",
//     "firebase-functions": "^4.5.0",
//     "agora-access-token": "^2.0.4"
//   }
// }
//
// Set config:
// firebase functions:config:set agora.app_id="YOUR_APP_ID" agora.app_certificate="YOUR_CERT"
