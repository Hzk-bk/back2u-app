// Access-rule scenarios 1-11 (plus extras) run against the Firestore emulator.
// Run from the project root (the emulator must not already be running on port 8080):
//   firebase emulators:exec --only firestore --project back2u-rules-test "npm --prefix functions run test:rules"
import assert from "node:assert/strict";
import { after, before, describe, it } from "node:test";
import { readFileSync } from "node:fs";
import path from "node:path";
import {
  RulesTestEnvironment,
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from "@firebase/rules-unit-testing";
import {
  Timestamp,
  deleteDoc,
  doc,
  getDoc,
  serverTimestamp,
  setDoc,
  updateDoc,
} from "firebase/firestore";

let env: RulesTestEnvironment;

const DAY = 24 * 60 * 60 * 1000;

// A complete, valid item document. "over" changes single fields for one scenario.
function item(owner: string, over: Record<string, unknown> = {}) {
  return {
    ownerId: owner,
    title: "Black wallet",
    description: "",
    type: "lost",
    categoryId: "bags",
    categoryName: "Bags",
    location: "",
    dateOccurred: Timestamp.fromMillis(Date.now() - DAY),
    status: "open",
    reviewStatus: "pending",
    rejectReason: "",
    createdAt: Timestamp.fromMillis(Date.now() - DAY),
    updatedAt: Timestamp.fromMillis(Date.now() - DAY),
    ...over,
  };
}

const alice = () => env.authenticatedContext("alice").firestore();
const bob = () => env.authenticatedContext("bob").firestore();

describe("Firestore access rules", () => {
  before(async () => {
    env = await initializeTestEnvironment({
      projectId: "back2u-rules-test",
      firestore: { rules: readFileSync(path.resolve(__dirname, "../../firestore.rules"), "utf8") },
    });
  });

  after(async () => {
    await env.cleanup();
  });

  // Fresh data before every scenario (written with the rules switched off).
  async function seed() {
    await env.clearFirestore();
    await env.withSecurityRulesDisabled(async (ctx) => {
      const db = ctx.firestore();
      await setDoc(doc(db, "items/alice-pending"), item("alice"));
      await setDoc(doc(db, "items/alice-confirmed"), item("alice", { title: "Keys", reviewStatus: "confirmed" }));
      await setDoc(doc(db, "items/bob-item"), item("bob", { title: "Phone" }));
      await setDoc(doc(db, "categories/bags"), { name: "Bags", sortOrder: 1 });
    });
  }

  it("Scenario 1: the owner reads an own item -> allowed", async () => {
    await seed();
    await assertSucceeds(getDoc(doc(alice(), "items/alice-pending")));
  });

  it("Scenario 2: another user reads the item -> denied", async () => {
    await seed();
    await assertFails(getDoc(doc(bob(), "items/alice-pending")));
  });

  it("Scenario 3: the owner updates the description of an own item -> allowed", async () => {
    await seed();
    await assertSucceeds(
      updateDoc(doc(alice(), "items/alice-confirmed"), {
        description: "Near the entrance",
        updatedAt: serverTimestamp(),
      })
    );
  });

  it("Scenario 4: the owner changes the owner id -> denied", async () => {
    await seed();
    await assertFails(
      updateDoc(doc(alice(), "items/alice-pending"), { ownerId: "bob", updatedAt: serverTimestamp() })
    );
  });

  it("Scenario 5: create an item with another user's owner id -> denied", async () => {
    await seed();
    await assertFails(
      setDoc(doc(alice(), "items/new-1"), item("bob", { createdAt: serverTimestamp(), updatedAt: serverTimestamp() }))
    );
  });

  it("Scenario 6: create an item with an invalid title (2 characters) -> denied", async () => {
    await seed();
    await assertFails(
      setDoc(
        doc(alice(), "items/new-2"),
        item("alice", { title: "ab", createdAt: serverTimestamp(), updatedAt: serverTimestamp() })
      )
    );
  });

  it("Scenario 7: write to the reference collection categories -> denied", async () => {
    await seed();
    await assertFails(setDoc(doc(alice(), "categories/test"), { name: "Test", sortOrder: 9 }));
  });

  it("Scenario 8: a signed-in user reads a category -> allowed", async () => {
    await seed();
    await assertSucceeds(getDoc(doc(alice(), "categories/bags")));
  });

  it("Scenario 9: create an item with reviewStatus confirmed -> denied", async () => {
    await seed();
    await assertFails(
      setDoc(
        doc(alice(), "items/new-3"),
        item("alice", { reviewStatus: "confirmed", createdAt: serverTimestamp(), updatedAt: serverTimestamp() })
      )
    );
  });

  it("Scenario 10: update an own item from pending to confirmed -> denied", async () => {
    await seed();
    await assertFails(
      updateDoc(doc(alice(), "items/alice-pending"), { reviewStatus: "confirmed", updatedAt: serverTimestamp() })
    );
  });

  it("Scenario 11: change the title of a confirmed item and keep it confirmed -> denied", async () => {
    await seed();
    await assertFails(
      updateDoc(doc(alice(), "items/alice-confirmed"), { title: "Other keys", updatedAt: serverTimestamp() })
    );
  });

  // Extra checks for the allowed paths and the remaining workflow rules.
  it("Extra: create a valid pending item with server timestamps -> allowed", async () => {
    await seed();
    await assertSucceeds(
      setDoc(
        doc(alice(), "items/new-4"),
        item("alice", { createdAt: serverTimestamp(), updatedAt: serverTimestamp() })
      )
    );
  });

  it("Extra: change the title of a confirmed item and set it back to pending -> allowed", async () => {
    await seed();
    await assertSucceeds(
      updateDoc(doc(alice(), "items/alice-confirmed"), {
        title: "Other keys",
        reviewStatus: "pending",
        updatedAt: serverTimestamp(),
      })
    );
  });

  it("Extra: the client changes the reject reason -> denied", async () => {
    await seed();
    await assertFails(
      updateDoc(doc(alice(), "items/alice-pending"), { rejectReason: "nice try", updatedAt: serverTimestamp() })
    );
  });

  it("Extra: the owner deletes an own item -> allowed, another user -> denied", async () => {
    await seed();
    await assertFails(deleteDoc(doc(bob(), "items/alice-pending")));
    await assertSucceeds(deleteDoc(doc(alice(), "items/alice-pending")));
  });

  it("Extra: a signed-out user reads an item -> denied", async () => {
    await seed();
    await assertFails(getDoc(doc(env.unauthenticatedContext().firestore(), "items/alice-pending")));
  });

  // The client cannot fake the server timestamps (checklist: security).
  it("Extra: create an item with a faked updatedAt -> denied", async () => {
    await seed();
    await assertFails(
      setDoc(
        doc(alice(), "items/new-5"),
        item("alice", { createdAt: serverTimestamp(), updatedAt: Timestamp.fromMillis(Date.now() - 5 * DAY) })
      )
    );
  });

  it("Extra: create an item with a faked createdAt -> denied", async () => {
    await seed();
    await assertFails(
      setDoc(
        doc(alice(), "items/new-6"),
        item("alice", { createdAt: Timestamp.fromMillis(Date.now() - 5 * DAY), updatedAt: serverTimestamp() })
      )
    );
  });

  it("Extra: update an item with a faked updatedAt -> denied", async () => {
    await seed();
    await assertFails(
      updateDoc(doc(alice(), "items/alice-confirmed"), {
        description: "Near the entrance",
        updatedAt: Timestamp.fromMillis(Date.now() - 5 * DAY),
      })
    );
  });

  it("Extra: update an item without changing updatedAt -> denied", async () => {
    await seed();
    await assertFails(updateDoc(doc(alice(), "items/alice-confirmed"), { description: "Near the entrance" }));
  });

  it("sanity: the test environment exists", () => {
    assert.ok(env);
  });
});
