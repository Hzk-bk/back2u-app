import assert from "node:assert/strict";
import { test } from "node:test";
import { ItemLite, LIMIT_PER_DAY, WINDOW_MS, decide, normalizeTitle } from "./review";

const T0 = 1_796_119_200_000; // a fixed "now", so no test depends on today's date

function item(over: Partial<ItemLite> & { id: string }): ItemLite {
  return {
    ownerId: "alice",
    title: "Black wallet",
    reviewStatus: "confirmed",
    createdAtMs: T0 - 1000,
    ...over,
  };
}

const mine = item({ id: "m", title: "Phone", reviewStatus: "pending", createdAtMs: T0 });

test("first item of a user is confirmed", () => {
  assert.deepEqual(decide(mine, [mine]), { status: "confirmed", reason: "" });
});

test("same title within 24 h is rejected, ignoring case and extra spaces", () => {
  const other = item({ id: "a", title: "  PHONE  " });
  const result = decide(mine, [other]);
  assert.equal(result.status, "rejected");
  assert.match(result.reason, /same title|this title/);
});

test("same title from another user is allowed", () => {
  const other = item({ id: "a", title: "Phone", ownerId: "bob" });
  assert.equal(decide(mine, [other]).status, "confirmed");
});

test("the 5th item of the day is confirmed (boundary)", () => {
  const four = [1, 2, 3, 4].map((n) => item({ id: `o${n}`, title: `Item ${n}` }));
  assert.equal(decide(mine, four).status, "confirmed");
});

test("the 6th item of the day is rejected with a readable reason (boundary)", () => {
  const five = [1, 2, 3, 4, 5].map((n) => item({ id: `o${n}`, title: `Item ${n}` }));
  const result = decide(mine, five);
  assert.equal(result.status, "rejected");
  assert.equal(result.reason, `You can post at most ${LIMIT_PER_DAY} items per 24 hours.`);
});

test("items older than 24 h do not count, 24 h minus 1 ms still counts", () => {
  const old = item({ id: "old", title: "Phone", createdAtMs: T0 - WINDOW_MS });
  assert.equal(decide(mine, [old]).status, "confirmed");
  const recent = item({ id: "recent", title: "Phone", createdAtMs: T0 - WINDOW_MS + 1 });
  assert.equal(decide(mine, [recent]).status, "rejected");
});

test("rejected items of the user do not count", () => {
  const five = [1, 2, 3, 4, 5].map((n) =>
    item({ id: `o${n}`, title: `Item ${n}`, reviewStatus: "rejected" })
  );
  assert.equal(decide(mine, five).status, "confirmed");
});

test("an earlier pending item counts, a later pending item does not", () => {
  const earlier = item({ id: "e", title: "Phone", reviewStatus: "pending", createdAtMs: T0 - 5 });
  const later = item({ id: "l", title: "Phone", reviewStatus: "pending", createdAtMs: T0 + 5 });
  assert.equal(decide(mine, [earlier]).status, "rejected");
  assert.equal(decide(mine, [later]).status, "confirmed");
});

test("two simultaneous conflicting items: exactly one is confirmed", () => {
  const a = item({ id: "a", title: "Keys", reviewStatus: "pending", createdAtMs: T0 });
  const b = item({ id: "b", title: "Keys", reviewStatus: "pending", createdAtMs: T0 });
  const results = [decide(a, [a, b]).status, decide(b, [a, b]).status];
  assert.deepEqual(results.sort(), ["confirmed", "rejected"]);
  assert.equal(decide(a, [a, b]).status, "confirmed"); // the id breaks the tie
});

test("normalizeTitle trims, collapses spaces and lowercases", () => {
  assert.equal(normalizeTitle("  Black   WALLET "), "black wallet");
});
