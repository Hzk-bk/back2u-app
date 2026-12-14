package com.hzk.back2u.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ItemReviewTest {

    @Test
    fun reviewLabel_showsPending_forPendingItems() {
        assertEquals("Pending", reviewLabel(ReviewStatus.PENDING))
    }

    @Test
    fun reviewLabel_showsConfirmedAndRejected() {
        assertEquals("Confirmed", reviewLabel(ReviewStatus.CONFIRMED))
        assertEquals("Rejected", reviewLabel(ReviewStatus.REJECTED))
    }

    @Test
    fun reviewLabel_treatsAnUnknownOrMissingStatus_asPending() {
        assertEquals("Pending", reviewLabel(""))
    }

    @Test
    fun needsNewReview_isTrue_whenTheTitleChanges() {
        assertTrue(needsNewReview("Black wallet", "Blue wallet"))
    }

    @Test
    fun needsNewReview_isFalse_whenTheTitleIsTheSame() {
        assertFalse(needsNewReview("Black wallet", "Black wallet"))
    }

    @Test
    fun needsNewReview_ignoresSpacesAroundTheNewTitle() {
        assertFalse(needsNewReview("Black wallet", "  Black wallet "))
    }
}
