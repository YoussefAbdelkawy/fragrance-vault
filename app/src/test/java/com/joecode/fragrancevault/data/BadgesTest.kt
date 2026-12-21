package com.joecode.fragrancevault.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class BadgesTest {

    private val today = LocalDate.of(2026, 12, 21)

    private fun saved(name: String, brand: String = "House", country: String? = null, season: String? = null) = SavedFragrance(
        docId = name,
        fragrance = Fragrance(
            id = name, name = name, brand = brand, country = country,
            seasonRanking = listOfNotNull(season?.let { RankedValue(it, 1.0) }),
        ),
        type = BottleType.FullBottle,
        addedAt = 0L,
    )

    private fun wear(name: String, daysAgo: Long, compliments: Int = 0) = Wear(
        id = "$name-$daysAgo", shelfDocId = null, name = name, brand = "House", imageUrl = null,
        wornAt = today.minusDays(daysAgo).atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
        compliments = compliments, note = null,
    )

    private fun List<Badge>.byId(id: String) = first { it.id == id }

    @Test
    fun passportMergesAlternativeSpellings() {
        val shelf = listOf(saved("A", country = "USA"), saved("B", country = "United States"), saved("C", country = "France"), saved("D"))
        assertEquals(listOf("united states of america" to 2, "france" to 1), passportCountries(shelf))
    }

    @Test
    fun longestStreakFindsBestRunAnywhereInHistory() {
        val wears = listOf(0L, 5, 6, 7, 8, 20).map { wear("A", it) } + wear("B", 6)
        assertEquals(4, longestStreak(wears))
    }

    @Test
    fun emptyCollectionEarnsNothing() {
        assertTrue(computeBadges(emptyList(), emptyList()).none { it.earned })
    }

    @Test
    fun badgesTrackProgress() {
        val shelf = listOf(
            saved("A", "Chanel", "France", "spring"),
            saved("B", "Dior", "France", "summer"),
            saved("C", "Creed", "UK", "autumn"),
            saved("D", "Amouage", "Oman", "winter"),
        )
        val wears = (0L until 10).map { wear("A", it, compliments = 1) }
        val badges = computeBadges(shelf, wears)

        assertTrue(badges.byId("first_bottle").earned)
        assertFalse(badges.byId("collector").earned)
        assertEquals(0.4f, badges.byId("collector").fraction, 0.001f)
        assertEquals(4, badges.byId("house_explorer").progress)
        assertEquals(3, badges.byId("globetrotter").progress)
        assertTrue(badges.byId("four_seasons").earned)
        assertTrue(badges.byId("week_streak").earned)
        assertTrue(badges.byId("signature").earned)
        assertTrue(badges.byId("crowd_pleaser").earned)
    }
}
