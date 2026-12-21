package com.joecode.fragrancevault.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InsightsTest {

    private fun f(name: String, brand: String = "House", accords: List<String> = emptyList()) =
        Fragrance(id = name, name = name, brand = brand, mainAccords = accords)

    @Test
    fun similarNeedsTwoSharedAccords() {
        val owned = listOf(f("A", accords = listOf("woody", "amber")), f("B", accords = listOf("citrus", "woody", "aromatic")))
        assertEquals("B", findSimilarOwned(f("C", accords = listOf("Citrus", "Woody")), owned)?.name)
        assertNull(findSimilarOwned(f("D", accords = listOf("woody", "floral")), owned))
    }

    @Test
    fun fragranceIsNeverSimilarToItself() {
        val owned = listOf(f("A", accords = listOf("woody", "amber")))
        assertNull(findSimilarOwned(f("A", accords = listOf("woody", "amber")), owned))
    }

    @Test
    fun genderFilterDoesNotConfuseMaleAndFemale() {
        assertEquals("Female", genderGroup("female"))
        assertEquals("Female", genderGroup("for women"))
        assertEquals("Male", genderGroup("for men"))
        assertEquals("Male", genderGroup("Male"))
        assertEquals("Unisex", genderGroup("for women and men"))
        assertEquals("Unisex", genderGroup("Unisex"))
    }

    @Test
    fun performanceAcceptsBothVocabularies() {
        assertEquals(5.0, longevityScore("Very long lasting")!!, 0.0)
        assertEquals(5.0, longevityScore("eternal")!!, 0.0)
        assertEquals(1.5, sillageScore("Soft")!!, 0.0)
        assertNull(sillageScore("mystery"))
    }

    @Test
    fun statsGroupAutumnWithFall() {
        val items = listOf(
            SavedFragrance("1", Fragrance(name = "A", brand = "X", seasonRanking = listOf(RankedValue("autumn", 2.0)), price = 100.0), BottleType.FullBottle, 0),
            SavedFragrance("2", Fragrance(name = "B", brand = "X", seasonRanking = listOf(RankedValue("summer", 1.0)), price = 50.0), BottleType.Sample, 0),
        )
        val stats = computeStats(items)
        assertEquals("Fall", stats.dominantSeason)
        assertEquals(150.0, stats.totalValue, 0.0)
        assertEquals(1, stats.byType[BottleType.Sample])
        assertEquals(1, stats.houseCount)
    }

    @Test
    fun searchRanksNameMatchesFirst() {
        val list = listOf(f("Oud Wood", "Tom Ford"), f("Rose", "Oudh House"), f("Aoud", "Montale"))
        assertEquals(listOf("Oud Wood", "Aoud", "Rose"), list.search("oud").map { it.name })
    }
}
