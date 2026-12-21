package com.joecode.fragrancevault.ui.search

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.joecode.fragrancevault.data.Fragrance
import com.joecode.fragrancevault.data.findSimilarOwned
import com.joecode.fragrancevault.ui.components.ChoiceChipRow
import com.joecode.fragrancevault.ui.components.FragranceImage
import com.joecode.fragrancevault.ui.components.LoadingState
import com.joecode.fragrancevault.ui.components.MessageState
import com.joecode.fragrancevault.ui.util.capitalized

@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onOpen: (Fragrance) -> Unit,
    onCompare: (Fragrance, Fragrance) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val owned by viewModel.owned.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var showFilters by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) { viewModel.messages.collect { snackbar.showSnackbar(it) } }

    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        Column(Modifier.fillMaxSize()) {
            Text("Search", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(start = 16.dp, top = 24.dp))
            Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = viewModel::onQueryChange,
                    placeholder = { Text("Name, house, perfumer, note") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onQueryChange("") }) { Icon(Icons.Filled.Close, contentDescription = "Clear search") }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { showFilters = true }) {
                    BadgedBox(badge = { if (state.filters.activeCount > 0) Badge { Text("${state.filters.activeCount}") } }) {
                        Icon(Icons.Filled.Tune, contentDescription = "Filters")
                    }
                }
            }
            if (!state.loading && !state.failed) {
                Text(
                    "${state.results.size} of ${state.total} fragrances" + if (state.compare.isEmpty()) "  ·  Long-press two to compare" else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            when {
                state.loading -> LoadingState()
                state.failed -> MessageState("Couldn't load the catalogue", "Check your connection.") {
                    Button(onClick = { viewModel.reload(force = true) }) { Text("Try again") }
                }
                state.results.isEmpty() -> MessageState("No fragrances match", "Try a different search or clear the filters.") {
                    if (state.filters.activeCount > 0) TextButton(onClick = viewModel::clearFilters) { Text("Clear filters") }
                }
                else -> LazyColumn(contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)) {
                    items(state.results, key = { it.id }) { f ->
                        SearchRow(
                            f = f,
                            similarTo = findSimilarOwned(f, owned)?.name,
                            owned = owned.any { it.dedupeKey == f.dedupeKey },
                            selected = state.compare.any { it.id == f.id },
                            onClick = { onOpen(f) },
                            onLongClick = { viewModel.toggleCompare(f) },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    }
                }
            }
        }

        if (state.compare.isNotEmpty()) {
            Row(
                Modifier.align(Alignment.BottomCenter).padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = viewModel::clearCompare) { Text("Clear") }
                ExtendedFloatingActionButton(
                    onClick = { if (state.compare.size == 2) onCompare(state.compare[0], state.compare[1]) },
                    icon = { Icon(Icons.Filled.CompareArrows, contentDescription = null) },
                    text = { Text(if (state.compare.size == 2) "Compare" else "Pick one more") },
                    expanded = true,
                )
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 80.dp))
    }

    if (showFilters) {
        FilterSheet(state.filters, onDismiss = { showFilters = false }, onApply = { viewModel.setFilters(it); showFilters = false })
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SearchRow(
    f: Fragrance,
    similarTo: String?,
    owned: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.background)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick, onLongClickLabel = if (selected) "Remove from compare" else "Add to compare")
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FragranceImage(f.imageUrl, Modifier.size(56.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(f.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(f.brand, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (f.mainAccords.isNotEmpty()) {
                Text(f.mainAccords.take(3).joinToString("  ·  ") { it.capitalized() }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val perf = listOfNotNull(f.longevity?.capitalized(), f.sillage?.capitalized())
            if (perf.isNotEmpty()) Text(perf.joinToString("  ·  "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (similarTo != null && !owned) {
                Text("Similar to $similarTo", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
        if (selected) Icon(Icons.Filled.CompareArrows, contentDescription = "Selected for compare", tint = MaterialTheme.colorScheme.primary)
        else if (owned) Icon(Icons.Filled.CheckCircle, contentDescription = "On your shelf", tint = MaterialTheme.colorScheme.primary)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterSheet(initial: Filters, onDismiss: () -> Unit, onApply: (Filters) -> Unit) {
    var f by remember { mutableStateOf(initial) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.navigationBarsPadding().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Filters", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 16.dp))
            FilterGroup("Gender") { ChoiceChipRow(GenderFilter.entries.map { it to it.label }, f.gender, { f = f.copy(gender = it) }) }
            FilterGroup("Season") { ChoiceChipRow(SeasonFilter.entries.map { it to it.label }, f.season, { f = f.copy(season = it) }) }
            FilterGroup("Longevity") { ChoiceChipRow(LongevityFilter.entries.map { it to it.label }, f.longevity, { f = f.copy(longevity = it) }) }
            FilterGroup("Sillage") { ChoiceChipRow(SillageFilter.entries.map { it to it.label }, f.sillage, { f = f.copy(sillage = it) }) }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                TextButton(onClick = { f = Filters() }) { Text("Reset") }
                Button(onClick = { onApply(f) }) { Text("Show results") }
            }
        }
    }
}

@Composable
private fun FilterGroup(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 16.dp))
        content()
    }
}
