package com.joecode.fragrancevault.ui.components

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.joecode.fragrancevault.ui.theme.VaultColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/*
 * World map with the fragrance's country of origin highlighted.
 *
 * The original app drew this in a WebView with D3, TopoJSON and the map data
 * fetched from three CDNs, and matched countries against 34 hard-coded names.
 * The map now ships with the app (Natural Earth 1:110m, pre-projected to SVG
 * paths) and is drawn natively, so it works offline and matches every
 * country in the dataset plus common alternative spellings.
 */

private class WorldMap(val width: Float, val height: Float, val countries: Map<String, Path>)

private var cachedMap: WorldMap? = null

private fun loadWorldMap(context: Context): WorldMap {
    cachedMap?.let { return it }
    val json = JSONObject(context.assets.open("world_map.json").bufferedReader().use { it.readText() })
    val list = json.getJSONArray("countries")
    val countries = buildMap {
        for (i in 0 until list.length()) {
            val c = list.getJSONObject(i)
            put(c.getString("name").lowercase(), PathParser().parsePathString(c.getString("path")).toPath())
        }
    }
    return WorldMap(json.getDouble("width").toFloat(), json.getDouble("height").toFloat(), countries)
        .also { cachedMap = it }
}

/** Alternative spellings mapped to the dataset's country names. */
private val aliases = mapOf(
    "usa" to "united states of america",
    "us" to "united states of america",
    "u.s.a." to "united states of america",
    "united states" to "united states of america",
    "america" to "united states of america",
    "uk" to "united kingdom",
    "u.k." to "united kingdom",
    "england" to "united kingdom",
    "great britain" to "united kingdom",
    "britain" to "united kingdom",
    "scotland" to "united kingdom",
    "uae" to "united arab emirates",
    "u.a.e." to "united arab emirates",
    "emirates" to "united arab emirates",
    "dubai" to "united arab emirates",
    "czech republic" to "czechia",
    "korea" to "south korea",
    "republic of korea" to "south korea",
    "holland" to "netherlands",
    "the netherlands" to "netherlands",
    "ivory coast" to "côte d'ivoire",
    "north macedonia" to "macedonia",
    "bosnia and herzegovina" to "bosnia and herz.",
    "dominican republic" to "dominican rep.",
    "türkiye" to "turkey",
    "turkiye" to "turkey",
    "russian federation" to "russia",
    "kingdom of saudi arabia" to "saudi arabia",
    "ksa" to "saudi arabia",
)

internal fun normalizeCountry(raw: String?): String? {
    val key = raw?.trim()?.lowercase()?.removePrefix("the ")?.takeIf { it.isNotEmpty() } ?: return null
    return aliases[key] ?: key
}

@Composable
fun OriginMap(country: String?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var map by remember { mutableStateOf(cachedMap) }
    LaunchedEffect(Unit) {
        if (map == null) map = withContext(Dispatchers.IO) { loadWorldMap(context) }
    }
    val target = normalizeCountry(country)
    val loaded = map ?: return
    val highlighted = target?.let { loaded.countries[it] }

    Canvas(
        modifier
            .fillMaxWidth()
            .aspectRatio(loaded.width / loaded.height)
            .semantics { contentDescription = "World map" + (country?.let { " highlighting $it" } ?: "") },
    ) {
        val s = size.width / loaded.width
        scale(s, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            loaded.countries.values.forEach { path ->
                drawPath(path, VaultColors.SurfaceHigh)
                drawPath(path, VaultColors.Background, style = Stroke(width = 0.6f))
            }
            if (highlighted != null) {
                drawPath(highlighted, VaultColors.Gold)
            }
        }
    }
}
