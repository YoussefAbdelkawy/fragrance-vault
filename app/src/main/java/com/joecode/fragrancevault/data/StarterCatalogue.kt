package com.joecode.fragrancevault.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Parses the starter catalogue bundled in assets/catalogue/starter.json: about a
 * hundred well-known fragrances, so a new database is useful from day one.
 * Admins import it from the admin screen; see ModerationRepository.importCatalogue.
 */
fun parseStarterCatalogue(json: String): List<Fragrance> {
    val list = JSONObject(json).getJSONArray("fragrances")
    return (0 until list.length()).map { i ->
        val o = list.getJSONObject(i)
        val notes = o.getJSONObject("notes")
        Fragrance(
            id = o.getString("id"),
            name = o.getString("name"),
            brand = o.getString("brand"),
            gender = o.optString("gender").ifBlank { null },
            oilType = o.optString("oilType").ifBlank { null },
            longevity = o.optString("longevity").ifBlank { null },
            sillage = o.optString("sillage").ifBlank { null },
            price = if (o.has("price")) o.getDouble("price") else null,
            year = o.optString("year").ifBlank { null },
            country = o.optString("country").ifBlank { null },
            mainAccords = o.getJSONArray("mainAccords").strings(),
            notes = NotePyramid(
                top = notes.getJSONArray("top").strings(),
                middle = notes.getJSONArray("middle").strings(),
                base = notes.getJSONArray("base").strings(),
            ),
            seasonRanking = o.getJSONArray("seasonRanking").let { arr ->
                (0 until arr.length()).map { arr.getJSONObject(it).let { s -> RankedValue(s.getString("name"), s.getDouble("score")) } }
            },
            blindBuyScore = if (o.has("blindBuyScore")) o.getDouble("blindBuyScore") else null,
        )
    }
}

private fun JSONArray.strings(): List<String> = (0 until length()).map { getString(it) }
