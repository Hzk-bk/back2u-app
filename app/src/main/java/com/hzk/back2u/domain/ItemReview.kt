package com.hzk.back2u.domain

/** Result of the server-side check (Cloud Function). The app only ever creates "pending". */
object ReviewStatus {
    const val PENDING = "pending"
    const val CONFIRMED = "confirmed"
    const val REJECTED = "rejected"
}

/** Text shown in the list and on the detail screen. */
fun reviewLabel(status: String): String = when (status) {
    ReviewStatus.CONFIRMED -> "Confirmed"
    ReviewStatus.REJECTED -> "Rejected"
    else -> "Pending"
}

/**
 * The title is the field the business rule (no duplicate title in 24 h) depends on.
 * When it changes, the item must be checked again, so the app sets it back to pending.
 */
fun needsNewReview(originalTitle: String, newTitle: String): Boolean =
    originalTitle != newTitle.trim()
