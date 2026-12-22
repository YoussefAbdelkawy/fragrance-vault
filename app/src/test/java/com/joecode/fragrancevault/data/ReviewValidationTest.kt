package com.joecode.fragrancevault.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReviewValidationTest {
    @Test fun acceptsCompleteReview() {
        assertNull(validateReview("Aventus", "Creed", 5, "Bright pineapple opening."))
    }

    @Test fun rejectsMissingFields() {
        assertEquals("Add the fragrance name and house.", validateReview("", "Creed", 4, "Nice"))
        assertEquals("Pick a rating from 1 to 5.", validateReview("Aventus", "Creed", 0, "Nice"))
        assertEquals("Write a few words about it.", validateReview("Aventus", "Creed", 3, "  "))
    }

    @Test fun rejectsOverlongText() {
        assertEquals(
            "Keep it under $REVIEW_MAX_LENGTH characters.",
            validateReview("Aventus", "Creed", 3, "a".repeat(REVIEW_MAX_LENGTH + 1)),
        )
    }
}
