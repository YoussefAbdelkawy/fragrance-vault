package com.joecode.fragrancevault.ui.collection

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.joecode.fragrancevault.data.BottleType
import com.joecode.fragrancevault.data.Priority
import com.joecode.fragrancevault.data.SavedFragrance
import com.joecode.fragrancevault.data.findSimilarOwned
import com.joecode.fragrancevault.ui.components.ChoiceChipRow
import com.joecode.fragrancevault.ui.components.FragranceImage
import com.joecode.fragrancevault.ui.components.LoadingState
import com.joecode.fragrancevault.ui.components.MessageState
import com.joecode.fragrancevault.ui.theme.VaultColors
import com.joecode.fragrancevault.ui.util.formatPrice

private enum class WishlistFilter(val label: String) { All("All"), FullBottles("Full bottles"), Samples("Samples and decants") }

@Composable
fun WishlistTab(
    state: ListState,
    shelf: List<SavedFragrance>,
    onOpen: (SavedFragrance) -> Unit,
    onMoveToShelf: (SavedFragrance) -> Unit,
    onRemove: (SavedFragrance) -> Unit,
    onUpdate: (SavedFragrance, Priority, String?) -> Unit,
    onAdd: () -> Unit,
) {
    var filter by rememberSaveable { mutableStateOf(WishlistFilter.All) }
    var editing by remember { mutableStateOf<SavedFragrance?>(null) }

    when (state) {
        ListState.Loading -> LoadingState()
        ListState.Failed -> MessageState("Couldn't load your wishlist", "Check your connection and reopen the tab.")
        is ListState.Ready -> if (state.items.isEmpty()) {
            MessageState(
                title = "Nothing on your wishlist yet",
                body = "Save fragrances you want to buy or sample.",
            ) { Button(onClick = onAdd) { Text("Add to wishlist") } }
        } else {
            val owned = remember(shelf) { shelf.map { it.fragrance } }
            val visible = state.items
                .filter {
                    when (filter) {
                        WishlistFilter.All -> true
                        WishlistFilter.FullBottles -> it.type == BottleType.FullBottle
                        WishlistFilter.Samples -> it.type != BottleType.FullBottle
                    }
                }
                .sortedBy { it.priority.ordinal }
            val total = state.items.sumOf { it.fragrance.price ?: 0.0 }

            Box(Modifier.fillMaxSize()) {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Column(Modifier.padding(top = 16.dp)) {
                            ChoiceChipRow(
                                options = WishlistFilter.entries.map { it to it.label },
                                selected = filter,
                                onSelect = { filter = it },
                            )
                            if (total > 0) {
                                Text(
                                    "Total wishlist value: ${formatPrice(total)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 20.dp, top = 12.dp),
                                )
                            }
                        }
                    }
                    if (visible.isEmpty()) {
                        item {
                            Text(
                                "No ${filter.label.lowercase()} on your wishlist.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp),
                            )
                        }
                    }
                    items(visible, key = { it.docId }) { item ->
                        WishlistCard(
                            item = item,
                            similarTo = findSimilarOwned(item.fragrance, owned)?.name,
                            onOpen = { onOpen(item) },
                            onMove = { onMoveToShelf(item) },
                            onEdit = { editing = item },
                            onRemove = { onRemove(item) },
                        )
                    }
                }
                FloatingActionButton(
                    onClick = onAdd,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
                ) { Icon(Icons.Filled.Add, contentDescription = "Add to wishlist") }
            }
        }
    }

    editing?.let { item ->
        WishlistEditSheet(
            item = item,
            onDismiss = { editing = null },
            onSave = { priority, note ->
                onUpdate(item, priority, note)
                editing = null
            },
        )
    }
}

fun priorityColor(priority: Priority): Color = when (priority) {
    Priority.High -> VaultColors.Error
    Priority.Medium -> VaultColors.Warning
    Priority.Low -> VaultColors.TextSecondary
}

@Composable
private fun WishlistCard(
    item: SavedFragrance,
    similarTo: String?,
    onOpen: () -> Unit,
    onMove: () -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
) {
    val f = item.fragrance
    var menuOpen by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clickable(onClick = onOpen),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(4.dp).fillMaxHeight().background(priorityColor(item.priority)))
            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FragranceImage(f.imageUrl, Modifier.size(64.dp), contentDescription = null)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f)) {
                            Text(f.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(f.brand, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        f.price?.let { Text(formatPrice(it), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary) }
                        Box {
                            IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "More options for ${f.name}")
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(text = { Text("Edit priority and note") }, onClick = { menuOpen = false; onEdit() })
                                DropdownMenuItem(
                                    text = { Text("Remove from wishlist", color = MaterialTheme.colorScheme.error) },
                                    onClick = { menuOpen = false; onRemove() },
                                )
                            }
                        }
                    }
                    val tags = buildList {
                        if (item.type != BottleType.FullBottle) add(item.type.label)
                        add("${item.priority.label} priority")
                    }
                    Text(tags.joinToString("  ·  "), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    f.blindBuyScore?.let { score ->
                        val color = when {
                            score >= 7 -> VaultColors.Success
                            score >= 4 -> VaultColors.Warning
                            else -> VaultColors.Error
                        }
                        Text("Blind buy: ${score.toInt()}/10", style = MaterialTheme.typography.labelMedium, color = color)
                    }
                    similarTo?.let {
                        Text("Similar to $it, which you own", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    item.personalNote?.let {
                        Text("\u201C$it\u201D", style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    FilledTonalButton(onClick = onMove, modifier = Modifier.padding(top = 4.dp)) { Text("I bought it") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WishlistEditSheet(item: SavedFragrance, onDismiss: () -> Unit, onSave: (Priority, String?) -> Unit) {
    var priority by remember(item.docId) { mutableStateOf(item.priority) }
    var note by remember(item.docId) { mutableStateOf(item.personalNote.orEmpty()) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(item.fragrance.name, style = MaterialTheme.typography.titleLarge)
            Text("Priority", style = MaterialTheme.typography.labelLarge)
            ChoiceChipRow(
                options = Priority.entries.map { it to it.label },
                selected = priority,
                onSelect = { priority = it },
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(200) },
                label = { Text("Personal note") },
                placeholder = { Text("Where you smelled it, what you liked") },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Button(onClick = { onSave(priority, note) }) { Text("Save changes") }
            }
        }
    }
}
