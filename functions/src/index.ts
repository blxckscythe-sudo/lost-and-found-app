// Cloud Functions backing push notifications: two Firestore triggers watch the "claims"
// collection and push an FCM notification to the relevant user (the item's reporter on a new
// claim, the claimant when their claim is approved/declined) via the shared sendPushToUser
// helper below.

import { initializeApp } from "firebase-admin/app";
import { FieldValue, getFirestore } from "firebase-admin/firestore";
import { getMessaging } from "firebase-admin/messaging";
import * as logger from "firebase-functions/logger";
import { onDocumentCreated, onDocumentUpdated } from "firebase-functions/v2/firestore";

initializeApp();

const db = getFirestore();
const messaging = getMessaging();

/** Firestore triggers must run in the same region as the Firestore database itself — this
 *  project's database is in europe-west2 (Firebase console > Firestore > Database location). */
const REGION = "europe-west2";

interface ClaimDoc {
  itemId?: string;
  claimantUid?: string;
  claimantName?: string;
  status?: string;
}

interface ItemDoc {
  title?: string;
  reporterUid?: string;
}

interface UserDoc {
  fcmToken?: string;
  notifyPushEnabled?: boolean;
}

/**
 * Sends a data-only FCM message to [uid]'s stored token (set by the Android app in
 * `users/{uid}.fcmToken`). Data-only (no `notification` block) so the app's
 * FirebaseMessagingService always gets to build the notification itself and attach the
 * itemId deep link — a plain `notification` payload would bypass onMessageReceived while the
 * app is backgrounded.
 *
 * Silently no-ops if the user has no token yet, or has turned off push notifications
 * (`notifyPushEnabled === false`) in Settings. Clears a token that FCM reports as
 * dead/unregistered so we stop retrying against it.
 */
async function sendPushToUser(
  uid: string,
  title: string,
  body: string,
  data: Record<string, string>
): Promise<void> {
  const userSnap = await db.collection("users").doc(uid).get();
  if (!userSnap.exists) return;

  const user = userSnap.data() as UserDoc;
  if (user.notifyPushEnabled === false) return;

  const token = user.fcmToken;
  if (!token) return;

  try {
    await messaging.send({
      token,
      data: { title, body, ...data },
      android: { priority: "high" },
    });
  } catch (error) {
    const code = (error as { code?: string }).code;
    if (
      code === "messaging/registration-token-not-registered" ||
      code === "messaging/invalid-registration-token"
    ) {
      logger.info(`Clearing dead FCM token for user ${uid}`);
      await db.collection("users").doc(uid).update({ fcmToken: FieldValue.delete() });
    } else {
      logger.error(`Failed to send push notification to user ${uid}`, error);
    }
  }
}

/** New claim submitted on an item — notify the item's reporter. */
export const onClaimCreated = onDocumentCreated(
  { document: "claims/{claimId}", region: REGION },
  async (event) => {
    const snapshot = event.data;
    if (!snapshot) return;

    const claim = snapshot.data() as ClaimDoc;
    if (!claim.itemId || !claim.claimantUid) return;

    const itemSnap = await db.collection("items").doc(claim.itemId).get();
    if (!itemSnap.exists) return;

    const item = itemSnap.data() as ItemDoc;
    // Reporters can't claim their own items in the app, but guard anyway — never notify
    // someone about their own action.
    if (!item.reporterUid || item.reporterUid === claim.claimantUid) return;

    const claimantName = claim.claimantName?.trim() || "Someone";
    const itemTitle = item.title?.trim() || "your item";

    await sendPushToUser(
      item.reporterUid,
      "New claim on your item",
      `${claimantName} submitted a claim on "${itemTitle}".`,
      { type: "new_claim", itemId: claim.itemId, claimId: event.params.claimId }
    );
  }
);

/** A claim's status changed to Approved or Declined — notify the claimant with the result. */
export const onClaimStatusChanged = onDocumentUpdated(
  { document: "claims/{claimId}", region: REGION },
  async (event) => {
    const before = event.data?.before?.data() as ClaimDoc | undefined;
    const after = event.data?.after?.data() as ClaimDoc | undefined;
    if (!before || !after) return;
    if (before.status === after.status) return;

    // The Android app stores the ClaimStatus enum's name verbatim ("Approved"/"Declined"/
    // "Pending") — compare case-insensitively so this doesn't silently break if that ever
    // changes.
    const newStatus = after.status?.toLowerCase();
    if (newStatus !== "approved" && newStatus !== "declined") return;
    if (!after.itemId || !after.claimantUid) return;

    const itemSnap = await db.collection("items").doc(after.itemId).get();
    const item = itemSnap.exists ? (itemSnap.data() as ItemDoc) : undefined;
    const itemTitle = item?.title?.trim() || "your item";

    await sendPushToUser(
      after.claimantUid,
      newStatus === "approved" ? "Claim approved" : "Claim declined",
      `Your claim on "${itemTitle}" was ${newStatus}.`,
      { type: "claim_status", itemId: after.itemId, claimId: event.params.claimId, status: newStatus }
    );
  }
);
