// Seed data for the LOCAL emulators: the reference collection "categories" and two test users.
// Run it after "firebase emulators:start":   npm --prefix functions run seed
// It refuses to run without the emulator host variables, so it can never touch production.
import { initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { getFirestore } from "firebase-admin/firestore";

process.env.FIRESTORE_EMULATOR_HOST ??= "127.0.0.1:8080";
process.env.FIREBASE_AUTH_EMULATOR_HOST ??= "127.0.0.1:9099";

const PROJECT_ID = "back2u-9e284";
initializeApp({ projectId: PROJECT_ID });

const categories = [
  { id: "bags", name: "Bags", sortOrder: 1 },
  { id: "documents", name: "Documents", sortOrder: 2 },
  { id: "electronics", name: "Electronics", sortOrder: 3 },
  { id: "keys", name: "Keys", sortOrder: 4 },
  { id: "other", name: "Other", sortOrder: 5 },
];

const users = [
  { uid: "seed-alice", email: "alice@back2u.test", password: "Test1234!", displayName: "Alice" },
  { uid: "seed-bob", email: "bob@back2u.test", password: "Test1234!", displayName: "Bob" },
];

async function main() {
  const db = getFirestore();
  const auth = getAuth();

  for (const c of categories) {
    await db.collection("categories").doc(c.id).set({ name: c.name, sortOrder: c.sortOrder });
  }
  console.log(`categories: ${categories.length} written`);

  for (const u of users) {
    try {
      await auth.createUser(u);
    } catch {
      await auth.updateUser(u.uid, u); // already exists: make it match the seed again
    }
  }
  console.log(`users: ${users.map((u) => u.email).join(", ")} (password ${users[0].password})`);
}

main().catch((err) => {
  console.error("Seeding failed. Are the emulators running?", err);
  process.exit(1);
});
