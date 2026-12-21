package com.joecode.fragrancevault.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.joecode.fragrancevault.data.CatalogRepository
import com.joecode.fragrancevault.data.Fragrance
import com.joecode.fragrancevault.data.longevityScore
import com.joecode.fragrancevault.data.sillageScore
import com.joecode.fragrancevault.ui.components.FragranceImage
import com.joecode.fragrancevault.ui.components.LoadingState
import com.joecode.fragrancevault.ui.components.MessageState
import com.joecode.fragrancevault.ui.util.capitalized
import com.joecode.fragrancevault.ui.util.formatPrice

private enum class Winner { Left, Right, None }

private fun <T : Comparable<T>> better(a: T?, b: T?, higherWins: Boolean): Winner = when {
    a == null || b == null || a == b -> Winner.None
    (a > b) == higherWins -> Winner.Left
    else -> Winner.Right
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompareScreen(catalog: CatalogRepository, leftId: String, rightId: String, onBack: () -> Unit) {
    var pair by remember { mutableStateOf<Pair<Fragrance?, Fragrance?>?>(null) }
    LaunchedEffect(leftId, rightId) {
        pair = try {
            val all = catalog.load()
            all.firstOrNull { it.id == leftId } to all.firstOrNull { it.id == rightId }
        } catch (e: Exception) {
            null to null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Compare") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
            )
        },
    ) { padding ->
        val current = pair
        val a = current?.first
        val b = current?.second
        when {
            current == null -> LoadingState(Modifier.padding(padding))
            a == null || b == null -> MessageState("Couldn't load both fragrances", "Go back and try again.", Modifier.padding(padding))
            else -> Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    listOf(a, b).forEach { f ->
                        Column(Modifier.weight(1f)) {
                            FragranceImage(f.imageUrl, Modifier.fillMaxWidth().height(160.dp), contentDescription = f.name)
                            Text(f.name, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                            Text(f.brand, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
                CompareRow("Longevity", a.longevity?.capitalized(), b.longevity?.capitalized(), better(longevityScore(a.longevity), longevityScore(b.longevity), higherWins = true))
                CompareRow("Sillage", a.sillage?.capitalized(), b.sillage?.capitalized(), better(sillageScore(a.sillage), sillageScore(b.sillage), higherWins = true))
                CompareRow("Price", a.price?.let(::formatPrice), b.price?.let(::formatPrice), better(a.price, b.price, higherWins = false))
                CompareRow("Blind buy", a.blindBuyScore?.let { "${it.toInt()}/10" }, b.blindBuyScore?.let { "${it.toInt()}/10" }, better(a.blindBuyScore, b.blindBuyScore, higherWins = true))
                CompareRow("Gender", a.gender?.capitalized(), b.gender?.capitalized(), Winner.None)
                CompareRow("Concentration", a.oilType, b.oilType, Winner.None)
                CompareRow("Year", a.year, b.year, Winner.None)
                CompareRow("Accords", a.mainAccords.take(5).joinToString(", ") { it.capitalized() }, b.mainAccords.take(5).joinToString(", ") { it.capitalized() }, Winner.None)
                CompareRow("Top notes", a.notes.top.joinToString(", "), b.notes.top.joinToString(", "), Winner.None)
                CompareRow("Heart notes", a.notes.middle.joinToString(", "), b.notes.middle.joinToString(", "), Winner.None)
                CompareRow("Base notes", a.notes.base.joinToString(", "), b.notes.base.joinToString(", "), Winner.None)
                val shared = a.mainAccords.map { it.lowercase() }.intersect(b.mainAccords.map { it.lowercase() }.toSet())
                if (shared.isNotEmpty()) {
                    Text(
                        "They share ${shared.size} ${if (shared.size == 1) "accord" else "accords"}: ${shared.joinToString(", ")}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CompareRow(label: String, left: String?, right: String?, winner: Winner) {
    Column(Modifier.padding(vertical = 8.dp)) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            CompareValue(left, winner == Winner.Left, Modifier.weight(1f))
            CompareValue(right, winner == Winner.Right, Modifier.weight(1f))
        }
        HorizontalDivider(Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.outline)
    }
}

@Composable
private fun CompareValue(value: String?, wins: Boolean, modifier: Modifier) {
    Text(
        value?.ifBlank { null } ?: "Not listed",
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = if (wins) FontWeight.SemiBold else FontWeight.Normal,
        color = if (wins) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}
