// Pure business rule of Back2U (no Firebase imports, so it can be unit-tested).
//
// Rule: a user may post at most 5 new items per 24 hours, and may not post an item
// with the same title twice within 24 hours. The decision needs the user's OTHER items,
// so access rules alone cannot check it.

export const LIMIT_PER_DAY = 5;
export const WINDOW_MS = 24 * 60 * 60 * 1000;

export interface ItemLite {
  id: string;
  ownerId: string;
  title: string;
  reviewStatus: string;
  createdAtMs: number;
}

export interface Decision {
  status: "confirmed" | "rejected";
  reason: string; // empty when confirmed
}

export function normalizeTitle(title: string): string {
  return title.trim().replace(/\s+/g, " ").toLowerCase();
}

// "a is earlier than b": older creation time, the id breaks a tie.
// This ordering is what makes simultaneous conflicts deterministic: exactly one wins.
function isEarlier(a: ItemLite, b: ItemLite): boolean {
  return a.createdAtMs < b.createdAtMs || (a.createdAtMs === b.createdAtMs && a.id < b.id);
}

// Does `other` count against `mine`? Only the same user's items inside the 24 h window,
// and only confirmed ones or pending ones that were created earlier. Rejected items never count.
function counts(mine: ItemLite, other: ItemLite): boolean {
  if (other.id === mine.id || other.ownerId !== mine.ownerId) return false;
  if (Math.abs(other.createdAtMs - mine.createdAtMs) >= WINDOW_MS) return false;
  if (other.reviewStatus === "confirmed") return true;
  if (other.reviewStatus === "pending") return isEarlier(other, mine);
  return false;
}

export function decide(mine: ItemLite, allItems: ItemLite[]): Decision {
  const relevant = allItems.filter((other) => counts(mine, other));

  const sameTitle = relevant.some(
    (other) => normalizeTitle(other.title) === normalizeTitle(mine.title)
  );
  if (sameTitle) {
    return {
      status: "rejected",
      reason: "You already posted an item with this title in the last 24 hours.",
    };
  }
  if (relevant.length >= LIMIT_PER_DAY) {
    return {
      status: "rejected",
      reason: `You can post at most ${LIMIT_PER_DAY} items per 24 hours.`,
    };
  }
  return { status: "confirmed", reason: "" };
}
