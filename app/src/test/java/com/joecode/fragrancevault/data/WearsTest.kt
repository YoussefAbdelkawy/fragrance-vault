package com.joecode.fragrancevault.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class WearsTest {

    private val today = LocalDate.of(2026, 12, 21)

    private fun wear(name: String, daysAgo: Long, compliments: Int = 0) = Wear(
        id = "$name-$daysAgo",
        shelfDocId = null,
        name = name,
        brand = "House",
        imageUrl = null,
        wornAt = today.minusDays(daysAgo).atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
        compliments = compliments,
        note = null,
    )

    private fun saved(name: String, vararg seasons: Pair<String, Double>) = SavedFragrance(
        docId = name,
        fragrance = Fragrance(id = name, name = name, brand = "House", seasonRanking = seasons.map { RankedValue(it.first, it.second) }),
        type = BottleType.FullBottle,
        addedAt = 0L,
    )

    @Test
    fun streakCountsConsecutiveDaysEndingToday() {
        val summary = summarizeWears(listOf(wear("A", 0), wear("B", 1), wear("A", 2), wear("C", 4)), today)
        assertEquals(3, summary.streakDays)
    }

    @Test
    fun streakSurvivesUntilTodayIsLogged() {
        val summary = summarizeWears(listOf(wear("A", 1), wear("B", 2)), today)
        assertEquals(2, summary.streakDays)
    }

    @Test
    fun streakBreaksAfterAMissedDay() {
        assertEquals(0, summarizeWears(listOf(wear("A", 2), wear("B", 3)), today).streakDays)
    }

    @Test
    fun twoWearsOnOneDayCountOnceForTheStreak() {
        val summary = summarizeWears(listOf(wear("A", 0), wear("B", 0)), today)
        assertEquals(1, summary.streakDays)
        assertEquals(2, summary.total)
    }

    @Test
    fun summaryFindsMostWornAndMostComplimented() {
        val summary = summarizeWears(listOf(wear("A", 0), wear("A", 1), wear("B", 2, compliments = 3), wear("A", 3, compliments = 1)), today)
        assertEquals("A" to 3, summary.mostWorn)
        assertEquals("B" to 3, summary.mostComplimented)
        assertEquals(4, summary.compliments)
    }

    @Test
    fun noComplimentsMeansNoMostComplimented() {
        assertNull(summarizeWears(listOf(wear("A", 0)), today).mostComplimented)
    }

    @Test
    fun suggestionPrefersSeasonThenLeastRecentlyWorn() {
        val shelf = listOf(
            saved("Summer", "summer" to 0.9),
            saved("WinterWornYesterday", "winter" to 0.9),
            saved("WinterNeverWorn", "winter" to 0.4),
        )
        val wears = listOf(wear("WinterWornYesterday", 1))
        assertEquals("WinterNeverWorn", suggestForToday(shelf, wears, today)?.fragrance?.name)
    }

    @Test
    fun suggestionIsNullForEmptyShelf() {
        assertNull(suggestForToday(emptyList(), emptyList(), today))
    }
}
