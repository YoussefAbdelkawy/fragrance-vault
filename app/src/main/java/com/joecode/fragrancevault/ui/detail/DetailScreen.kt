package com.joecode.fragrancevault.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.joecode.fragrancevault.data.CORRECTABLE_FIELDS
import com.joecode.fragrancevault.data.Fragrance
import com.joecode.fragrancevault.data.SEASONS
import com.joecode.fragrancevault.data.seasonGroup
import com.joecode.fragrancevault.ui.components.AddToShelfSheet
import com.joecode.fragrancevault.ui.components.AddToWishlistSheet
import com.joecode.fragrancevault.ui.components.FragranceImage
import com.joecode.fragrancevault.ui.components.LoadingState
import com.joecode.fragrancevault.ui.components.MessageState
import com.joecode.fragrancevault.ui.components.OriginMap
import com.joecode.fragrancevault.ui.components.SectionLabel
import com.joecode.fragrancevault.ui.util.capitalized
import com.joecode.fragrancevault.ui.util.formatPrice

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(viewModel: DetailViewModel, source: DetailSource, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var sheet by remember { mutableStateOf<String?>(null) }
    var confirmRemove by remember { mutableStateOf(false) }
    var suggesting by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) { viewModel.messages.collect { snackbar.showSnackbar(it) } }
    LaunchedEffect(viewModel) { viewModel.closed.collect { onBack() } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        when (val s = state) {
            DetailState.Loading -> LoadingState(Modifier.padding(padding))
            DetailState.NotFound -> MessageState(
                "Fragrance not found",
                "It may have been removed. Go back and try again.",
                Modifier.padding(padding),
            )
            is DetailState.Ready -> {
                DetailContent(
                    state = s,
                    source = source,
                    onAddShelf = { sheet = "shelf" },
                    onAddWishlist = { sheet = "wishlist" },
                    onRemove = { confirmRemove = true },
                    modifier = Modifier.padding(padding),
                    onSuggest = if (source == DetailSource.Catalogue && viewModel.canSuggest) ({ suggesting = true }) else null,
                )
                if (suggesting) {
                    CorrectionDialog(
                        onDismiss = { suggesting = false },
                        onSend = { field, value -> viewModel.suggestCorrection(field, value); suggesting = false },
                    )
                }
                when (sheet) {
                    "shelf" -> AddToShelfSheet(s.fragrance, onDismiss = { sheet = null }) {
                        viewModel.addToShelf(it); sheet = null
                    }
                    "wishlist" -> AddToWishlistSheet(s.fragrance, onDismiss = { sheet = null }) { type, priority, note ->
                        viewModel.addToWishlist(type, priority, note); sheet = null
                    }
                }
                if (confirmRemove) {
                    val where = if (source == DetailSource.Wishlist) "wishlist" else "shelf"
                    AlertDialog(
                        onDismissRequest = { confirmRemove = false },
                        title = { Text("Remove from your $where?") },
                        confirmButton = {
                            TextButton(onClick = { confirmRemove = false; viewModel.removeSaved() }) {
                                Text("Remove from $where", color = MaterialTheme.colorScheme.error)
                            }
                        },
                        dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text("Keep it") } },
                    )
                }
            }
        }
    }
}

/** Stateless detail layout, separated from the ViewModel so screenshot tests can render it. */
@Composable
fun DetailContent(
    state: DetailState.Ready,
    source: DetailSource,
    onAddShelf: () -> Unit,
    onAddWishlist: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    onSuggest: (() -> Unit)? = null,
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Header(state.fragrance, animate)
        StatTiles(state.fragrance)
        Actions(state = state, source = source, onAddShelf = onAddShelf, onAddWishlist = onAddWishlist, onRemove = onRemove)
        Body(state.fragrance)
        if (onSuggest != null) {
            TextButton(onClick = onSuggest, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Suggest a correction") }
        }
        Row(Modifier.height(24.dp)) {}
    }
}

@Composable
private fun Header(f: Fragrance, animate: Boolean) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        ScoreHero(f, animate = animate)
        Text(f.brand.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(f.name, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        val facts = listOfNotNull(f.oilType, f.gender?.capitalized())
        if (facts.isNotEmpty()) {
            Text(facts.joinToString("  ·  "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Key numbers in a row of tiles under the hero. */
@Composable
private fun StatTiles(f: Fragrance) {
    val tiles = listOfNotNull(
        f.longevity?.let { "Longevity" to it.capitalized() },
        f.sillage?.let { "Sillage" to it.capitalized() },
        f.price?.let { "Price" to formatPrice(it) },
        f.year?.let { "Released" to it },
    )
    if (tiles.isEmpty()) return
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        tiles.forEach { (label, value) ->
            Column(
                Modifier.weight(1f).fillMaxHeight().clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(vertical = 12.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            ) {
                Text(value, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center, maxLines = 2)
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun Actions(
    state: DetailState.Ready,
    source: DetailSource,
    onAddShelf: () -> Unit,
    onAddWishlist: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        when (source) {
            DetailSource.Catalogue -> {
                Button(onClick = onAddShelf, enabled = !state.onShelf, modifier = Modifier.weight(1f)) {
                    Text(if (state.onShelf) "On your shelf" else "Add to shelf")
                }
                OutlinedButton(onClick = onAddWishlist, enabled = !state.onWishlist && !state.onShelf, modifier = Modifier.weight(1f)) {
                    Text(if (state.onWishlist) "On your wishlist" else "Add to wishlist")
                }
            }
            DetailSource.Shelf, DetailSource.Wishlist -> {
                OutlinedButton(onClick = onRemove, modifier = Modifier.weight(1f)) {
                    Text(if (source == DetailSource.Wishlist) "Remove from wishlist" else "Remove from shelf")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Body(f: Fragrance) {
    if (f.mainAccords.isNotEmpty()) {
        Section("Main accords") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                f.mainAccords.forEach { AssistChip(onClick = {}, label = { Text(it.capitalized()) }) }
            }
        }
    }
    if (!f.notes.isEmpty) {
        Section("Notes") {
            NoteLayer("Top", f.notes.top)
            NoteLayer("Heart", f.notes.middle)
            NoteLayer("Base", f.notes.base)
        }
    }
    val seasons = f.seasonRanking.mapNotNull { r -> seasonGroup(r.name)?.let { it to r.score } }
        .groupBy({ it.first }, { it.second }).mapValues { it.value.sum() }
    if (seasons.isNotEmpty()) {
        Section("Best seasons") {
            val max = seasons.values.max().takeIf { it > 0 } ?: 1.0
            SEASONS.forEach { season ->
                val score = seasons[season] ?: 0.0
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(season, Modifier.weight(0.3f), style = MaterialTheme.typography.bodyMedium)
                    Row(Modifier.weight(0.7f).height(8.dp).clip(MaterialTheme.shapes.extraSmall).background(MaterialTheme.colorScheme.surfaceVariant)) {
                        val fraction = (score / max).toFloat().coerceIn(0f, 1f)
                        if (fraction > 0f) {
                            Row(Modifier.fillMaxWidth(fraction).height(8.dp).background(MaterialTheme.colorScheme.primary)) {}
                        }
                    }
                }
            }
        }
    }
    if (f.perfumers != null) {
        Section("Perfumer") { Text(f.perfumers, style = MaterialTheme.typography.bodyLarge) }
    }
    if (f.country != null) {
        Section("Origin") {
            Text(f.country, style = MaterialTheme.typography.bodyLarge)
            OriginMap(country = f.country, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionLabel(title)
        content()
    }
}

@Composable
private fun NoteLayer(label: String, notes: List<String>) {
    if (notes.isEmpty()) return
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.25f))
        Text(notes.joinToString(", "), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(0.75f))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CorrectionDialog(onDismiss: () -> Unit, onSend: (String, String) -> Unit) {
    var field by remember { mutableStateOf(CORRECTABLE_FIELDS.first().first) }
    var value by remember { mutableStateOf("") }
    val hint = when (field) {
        "longevity" -> "very weak, weak, moderate, long lasting or very long lasting"
        "sillage" -> "intimate, soft, moderate, strong or enormous"
        "gender" -> "for men, for women or for women and men"
        "year" -> "For example 2015"
        "price" -> "For example 120"
        else -> null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Suggest a correction") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Fixes are applied automatically once two collectors suggest the same value.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CORRECTABLE_FIELDS.forEach { (key, label) ->
                        FilterChip(selected = field == key, onClick = { field = key }, label = { Text(label) })
                    }
                }
                OutlinedTextField(
                    value = value,
                    onValueChange = { if (it.length <= 120) value = it },
                    label = { Text("Correct value") },
                    supportingText = hint?.let { { Text(it) } },
                    singleLine = true,
                )
            }
        },
        confirmButton = { TextButton(onClick = { onSend(field, value) }, enabled = value.isNotBlank()) { Text("Send suggestion") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
