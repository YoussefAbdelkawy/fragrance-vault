package com.joecode.fragrancevault.ui.collection

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.joecode.fragrancevault.data.BottleType
import com.joecode.fragrancevault.data.CollectionStats
import com.joecode.fragrancevault.data.computeStats
import com.joecode.fragrancevault.ui.components.LoadingState
import com.joecode.fragrancevault.ui.components.MessageState
import com.joecode.fragrancevault.ui.components.SectionLabel
import com.joecode.fragrancevault.ui.util.capitalized
import com.joecode.fragrancevault.ui.util.formatPrice

@Composable
fun StatsTab(state: ListState) {
    when (state) {
        ListState.Loading -> LoadingState()
        ListState.Failed -> MessageState("Couldn't load your stats", "Check your connection and reopen the tab.")
        is ListState.Ready -> if (state.items.isEmpty()) {
            MessageState("No stats yet", "Add fragrances to your shelf to see your scent profile.")
        } else {
            val stats = remember(state.items) { computeStats(state.items) }
            StatsContent(stats)
        }
    }
}

@Composable
private fun StatsContent(stats: CollectionStats) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        StatCard("Collection") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                BigNumber(stats.total.toString(), if (stats.total == 1) "fragrance" else "fragrances")
                BigNumber(formatPrice(stats.totalValue), "estimated value")
            }
            Text(
                BottleType.entries.joinToString("  ·  ") { "${stats.byType[it] ?: 0} ${it.label.lowercase()}" },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (stats.topAccords.isNotEmpty()) {
            StatCard("Scent profile") {
                val (top, count) = stats.topAccords.first()
                Text(
                    "${top.capitalized()} is your signature accord. It appears in $count of your fragrances.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                stats.topAccords.forEach { (accord, n) -> BarRow(accord.capitalized(), n, stats.total) }
            }
        }

        if (stats.topHouses.isNotEmpty()) {
            StatCard("Houses") {
                Text(
                    "${stats.houseCount} ${if (stats.houseCount == 1) "house" else "houses"} in your collection",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                stats.topHouses.forEach { (house, n) -> BarRow(house, n, stats.total) }
            }
        }

        if (stats.averageLongevity != null || stats.averageSillage != null) {
            StatCard("Performance") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    BigNumber(stats.averageLongevity ?: "Unknown", "average longevity")
                    BigNumber(stats.averageSillage ?: "Unknown", "average sillage")
                }
            }
        }

        if (stats.genders.isNotEmpty()) {
            StatCard("Gender") { stats.genders.forEach { (g, n) -> BarRow(g, n, stats.total) } }
        }

        if (stats.concentrations.isNotEmpty()) {
            StatCard("Concentration") { stats.concentrations.forEach { (c, n) -> BarRow(c, n, stats.total) } }
        }

        if (stats.seasons.any { it.second > 0 }) {
            StatCard("Seasons") {
                stats.dominantSeason?.let {
                    Text("Your collection leans toward $it.", style = MaterialTheme.typography.bodyMedium)
                }
                val max = stats.seasons.maxOf { it.second }
                Row(
                    Modifier.fillMaxWidth().height(120.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    stats.seasons.forEach { (season, score) ->
                        Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                            val fraction = if (max > 0) (score / max).toFloat().coerceIn(0.04f, 1f) else 0.04f
                            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight(fraction)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (season == stats.dominantSeason) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                                )
                            }
                            Text(season, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel(title)
            content()
        }
    }
}

@Composable
private fun BigNumber(value: String, label: String) {
    Column {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun BarRow(label: String, count: Int, total: Int, color: Color = MaterialTheme.colorScheme.primary) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text("$count", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
            Box(Modifier.fillMaxWidth(if (total > 0) count.toFloat() / total else 0f).height(6.dp).background(color))
        }
    }
}
