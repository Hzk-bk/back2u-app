import { initializeApp } from "firebase-admin/app";
import { FieldValue, Timestamp, getFirestore } from "firebase-admin/firestore";
import * as logger from "firebase-functions/logger";
import { onDocumentWritten } from "firebase-functions/v2/firestore";
import { ItemLite, decide } from "./review";

initializeApp();
const db = getFirestore();

function toLite(id: string, data: FirebaseFirestore.DocumentData): ItemLite | null {
  const created = data.createdAt;
  if (!(created instanceof Timestamp)) return null;
  return {
    id,
    ownerId: String(data.ownerId ?? ""),
    title: String(data.title ?? ""),
    reviewStatus: String(data.reviewStatus ?? ""),
    createdAtMs: created.toMillis(),
  };
}

// Runs on every write to items/{itemId}. Only items that are "pending" get a decision.
export const reviewItem = onDocumentWritten("items/{itemId}", async (event) => {
  const after = event.data?.after;
  if (!after?.exists) return; // the item was deleted

  const data = after.data()!;
  // Loop guard: our own update sets confirmed or rejected, and that write comes back here.
  if (data.reviewStatus !== "pending") return;

  const itemId = event.params.itemId;
  const mine = toLite(itemId, data);
  if (!mine) {
    logger.warn("item without a valid createdAt, skipped", { itemId });
    return;
  }

  const snapshot = await db.collection("items").where("ownerId", "==", mine.ownerId).get();
  const items = snapshot.docs
    .map((doc) => toLite(doc.id, doc.data()))
    .filter((item): item is ItemLite => item !== null);

  const decision = decide(mine, items);

  // Re-read the item inside a transaction: write only if it is still pending and its title
  // did not change meanwhile (a newer edit triggers its own check).
  const applied = await db.runTransaction(async (tx) => {
    const current = await tx.get(after.ref);
    if (!current.exists) return false;
    if (current.get("reviewStatus") !== "pending") return false;
    if (current.get("title") !== data.title) return false;
    tx.update(after.ref, {
      reviewStatus: decision.status,
      rejectReason: decision.reason,
      updatedAt: FieldValue.serverTimestamp(),
    });
    return true;
  });

  if (applied) {
    logger.info("review decision", {
      itemId,
      ownerId: mine.ownerId,
      decision: decision.status,
      reason: decision.reason,
    });
  }
});
