package com.joecode.fragrancevault.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FirestoreMappingTest {

    @Test
    fun readsCatalogueShapes() {
        val doc = mapOf(
            "name" to "Aventus",
            "brand" to "Creed",
            "year" to 2010L,
            "price" to "$435",
            "perfumers" to listOf("Olivier Creed", "Erwin Creed"),
            "mainAccords" to listOf("fruity", " woody "),
            "notes" to mapOf(
                "Top" to listOf(mapOf("name" to "Pineapple"), mapOf("name" to "Bergamot")),
                "Middle" to listOf(mapOf("name" to "Birch")),
                "Base" to listOf("Musk"),
            ),
            "seasonRanking" to listOf(mapOf("name" to "summer", "score" to 1.5)),
        )

        val f = doc.toFragrance("abc")

        assertEquals("2010", f.year)
        assertEquals(435.0, f.price!!, 0.0)
        assertEquals("Olivier Creed, Erwin Creed", f.perfumers)
        assertEquals(listOf("fruity", "woody"), f.mainAccords)
        assertEquals(listOf("Pineapple", "Bergamot"), f.notes.top)
        assertEquals(listOf("Musk"), f.notes.base)
        assertEquals(1.5, f.seasonRanking.single().score, 0.0)
    }

    @Test
    fun wishlistNoteDoesNotClashWithNotePyramid() {
        val withPyramid = mapOf<String, Any?>(
            "name" to "X",
            "notes" to mapOf("Top" to listOf(mapOf("name" to "Lemon"))),
            "type" to "sample",
        ).toSaved("1")
        assertNull(withPyramid.personalNote)
        assertEquals(BottleType.Sample, withPyramid.type)

        val legacyNote = mapOf<String, Any?>("name" to "X", "notes" to "Smelled it at a store").toSaved("2")
        assertEquals("Smelled it at a store", legacyNote.personalNote)
    }

    @Test
    fun roundTripsThroughFirestoreShape() {
        val original = Fragrance(
            name = "Bleu",
            brand = "Chanel",
            mainAccords = listOf("citrus"),
            notes = NotePyramid(top = listOf("Grapefruit"), middle = listOf("Ginger"), base = listOf("Cedar")),
        )
        val back = original.toMap().toFragrance("")
        assertEquals(original, back)
    }
}
