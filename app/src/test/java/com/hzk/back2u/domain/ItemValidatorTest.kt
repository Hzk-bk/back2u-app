package com.hzk.back2u.domain

import com.hzk.back2u.testing.DAY
import com.hzk.back2u.testing.NOW
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ItemValidatorTest {

    private fun validInput() = ItemInput(
        title = "Black wallet",
        description = "Found near the entrance",
        type = ItemType.LOST,
        categoryId = "bags",
        categoryName = "Bags",
        location = "Library",
        dateMillis = NOW - DAY
    )

    @Test
    fun validInput_hasNoErrors() {
        val errors = ItemValidator.validate(validInput(), NOW)
        assertFalse(errors.hasErrors)
    }

    @Test
    fun emptyTitle_isRequired() {
        val errors = ItemValidator.validate(validInput().copy(title = "   "), NOW)
        assertEquals("Title is required", errors.title)
    }

    @Test
    fun title_withTwoCharacters_isTooShort() {
        val errors = ItemValidator.validate(validInput().copy(title = "ab"), NOW)
        assertEquals("Title must be at least 3 characters", errors.title)
    }

    @Test
    fun title_withExactlyThreeCharacters_isAccepted() {
        val errors = ItemValidator.validate(validInput().copy(title = "abc"), NOW)
        assertNull(errors.title)
    }

    @Test
    fun title_withSixtyCharacters_isAccepted() {
        val errors = ItemValidator.validate(validInput().copy(title = "a".repeat(60)), NOW)
        assertNull(errors.title)
    }

    @Test
    fun title_withSixtyOneCharacters_isTooLong() {
        val errors = ItemValidator.validate(validInput().copy(title = "a".repeat(61)), NOW)
        assertEquals("Title must be at most 61 characters", errors.title)
    }

    @Test
    fun description_withThreeHundredCharacters_isAccepted() {
        val errors = ItemValidator.validate(validInput().copy(description = "d".repeat(300)), NOW)
        assertNull(errors.description)
    }

    @Test
    fun description_withThreeHundredAndOneCharacters_isTooLong() {
        val errors = ItemValidator.validate(validInput().copy(description = "d".repeat(301)), NOW)
        assertEquals("Description must be at most 300 characters", errors.description)
    }

    @Test
    fun missingCategory_asksToChooseOne() {
        val errors = ItemValidator.validate(validInput().copy(categoryId = ""), NOW)
        assertEquals("Choose a category", errors.category)
    }

    @Test
    fun foundItem_withoutLocation_isRejected() {
        val input = validInput().copy(type = ItemType.FOUND, location = " ")
        val errors = ItemValidator.validate(input, NOW)
        assertEquals("Location is required for a found item", errors.location)
    }

    @Test
    fun lostItem_withoutLocation_isAccepted() {
        val input = validInput().copy(type = ItemType.LOST, location = "")
        val errors = ItemValidator.validate(input, NOW)
        assertNull(errors.location)
    }

    @Test
    fun missingDate_isRequired() {
        val errors = ItemValidator.validate(validInput().copy(dateMillis = null), NOW)
        assertEquals("Date is required", errors.date)
    }

    @Test
    fun date_exactlyNow_isAccepted() {
        val errors = ItemValidator.validate(validInput().copy(dateMillis = NOW), NOW)
        assertNull(errors.date)
    }

    @Test
    fun date_oneMillisecondInTheFuture_isRejected() {
        val errors = ItemValidator.validate(validInput().copy(dateMillis = NOW + 1), NOW)
        assertEquals("Date cannot be in the future", errors.date)
    }

    @Test
    fun severalBrokenRules_reportOneErrorPerField() {
        val input = ItemInput(type = ItemType.FOUND)
        val errors = ItemValidator.validate(input, NOW)
        assertTrue(errors.hasErrors)
        assertEquals("Title is required", errors.title)
        assertEquals("Choose a category", errors.category)
        assertEquals("Location is required for a found item", errors.location)
        assertEquals("Date is required", errors.date)
    }
}
