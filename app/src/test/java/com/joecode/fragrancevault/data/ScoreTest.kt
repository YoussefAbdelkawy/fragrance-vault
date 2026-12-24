package com.joecode.fragrancevault.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScoreTest {
    private fun f(blind: Double? = null, longevity: String? = null, sillage: String? = null) =
        Fragrance(id = "x", name = "X", brand = "Y", blindBuyScore = blind, longevity = longevity, sillage = sillage)

    @Test fun blendsAllParts() {
        // 9 * 0.5 + 10 * 0.25 + 8.5 * 0.25 = 9.125
        assertEquals(9.1, vaultScore(f(9.0, "very long lasting", "strong"))!!, 0.001)
    }

    @Test fun reweightsMissingParts() {
        assertEquals(8.0, vaultScore(f(longevity = "long lasting"))!!, 0.001)
    }

    @Test fun nullWithoutData() {
        assertNull(vaultScore(f()))
    }

    @Test fun mergeKeepsDatabaseEntries() {
        val remote = listOf(Fragrance(id = "db", name = "Aventus", brand = "Creed"))
        val bundled = listOf(Fragrance(id = "b1", name = "aventus", brand = "creed"), Fragrance(id = "b2", name = "Sauvage", brand = "Dior"))
        assertEquals(listOf("db", "b2"), mergeCatalogues(remote, bundled).map { it.id })
    }
}
