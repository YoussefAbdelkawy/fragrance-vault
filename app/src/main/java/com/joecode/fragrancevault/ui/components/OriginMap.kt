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
import com.joecode.fragrancevault.data.normalizeCountry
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

internal class WorldMap(val width: Float, val height: Float, val countries: Map<String, Path>)

private var cachedMap: WorldMap? = null

internal fun loadWorldMap(context: Context): WorldMap {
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

@Composable
fun OriginMap(country: String?, modifier: Modifier = Modifier) {
    CountriesMap(
        countries = listOfNotNull(country),
        description = "World map" + (country?.let { " highlighting $it" } ?: ""),
        modifier = modifier,
    )
}

/** World map with every country in [countries] highlighted, used for the scent passport. */
@Composable
fun CountriesMap(countries: Collection<String>, description: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var map by remember { mutableStateOf(cachedMap) }
    LaunchedEffect(Unit) {
        if (map == null) map = withContext(Dispatchers.IO) { loadWorldMap(context) }
    }
    val loaded = map ?: return
    val highlighted = countries.mapNotNull { normalizeCountry(it)?.let(loaded.countries::get) }

    Canvas(
        modifier
            .fillMaxWidth()
            .aspectRatio(loaded.width / loaded.height)
            .semantics { contentDescription = description },
    ) {
        val s = size.width / loaded.width
        scale(s, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            loaded.countries.values.forEach { path ->
                drawPath(path, VaultColors.SurfaceHigh)
                drawPath(path, VaultColors.Background, style = Stroke(width = 0.6f))
            }
            highlighted.forEach { drawPath(it, VaultColors.Gold) }
        }
    }
}
