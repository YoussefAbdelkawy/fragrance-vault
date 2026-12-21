package com.joecode.fragrancevault.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

// org.json is an Android API, so this runs under Robolectric.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class StarterCatalogueTest {

    private val entries = parseStarterCatalogue(File("src/main/assets/catalogue/starter.json").readText())

    @Test
    fun everyEntryIsComplete() {
        assertTrue(entries.size >= 100)
        entries.forEach { f ->
            assertTrue(f.id, f.name.isNotBlank() && f.brand.isNotBlank())
            assertNotNull(f.id, longevityScore(f.longevity))
            assertNotNull(f.id, sillageScore(f.sillage))
            assertNotNull(f.id, genderGroup(f.gender))
            assertNotNull(f.id, normalizeCountry(f.country))
            assertTrue(f.id, f.mainAccords.isNotEmpty() && f.notes.top.isNotEmpty() && f.notes.base.isNotEmpty())
            assertEquals(f.id, 4, f.seasonRanking.mapNotNull { seasonGroup(it.name) }.toSet().size)
        }
    }

    @Test
    fun idsAndNamesAreUnique() {
        assertEquals(entries.size, entries.map { it.id }.toSet().size)
        assertEquals(entries.size, entries.map { it.dedupeKey }.toSet().size)
    }
}
