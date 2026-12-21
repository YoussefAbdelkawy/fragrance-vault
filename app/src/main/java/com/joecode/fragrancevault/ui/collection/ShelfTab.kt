package com.joecode.fragrancevault.ui.collection

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.joecode.fragrancevault.data.SavedFragrance
import com.joecode.fragrancevault.ui.components.FragranceImage
import com.joecode.fragrancevault.ui.components.LoadingState
import com.joecode.fragrancevault.ui.components.MessageState
import com.joecode.fragrancevault.ui.theme.VaultColors

private const val BOTTLES_PER_SHELF = 4

@Composable
fun ShelfTab(
    state: ListState,
    onOpen: (SavedFragrance) -> Unit,
    onRemove: (SavedFragrance) -> Unit,
    onAdd: () -> Unit,
) {
    var pendingRemoval by remember { mutableStateOf<SavedFragrance?>(null) }

    when (state) {
        ListState.Loading -> LoadingState()
        ListState.Failed -> MessageState("Couldn't load your shelf", "Check your connection and reopen the tab.")
        is ListState.Ready -> if (state.items.isEmpty()) {
            MessageState(
                title = "Your shelf is empty",
                body = "Add the bottles, samples and decants you own.",
            ) { Button(onClick = onAdd) { Text("Add a fragrance") } }
        } else {
            Box(Modifier.fillMaxSize()) {
                LazyColumn(contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp)) {
                    items(state.items.chunked(BOTTLES_PER_SHELF), key = { row -> row.first().docId }) { row ->
                        ShelfRow(row, onOpen = onOpen, onLongPress = { pendingRemoval = it })
                    }
                }
                FloatingActionButton(
                    onClick = onAdd,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                ) { Icon(Icons.Filled.Add, contentDescription = "Add a fragrance") }
            }
        }
    }

    pendingRemoval?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingRemoval = null },
            title = { Text("Remove from shelf?") },
            text = { Text("${item.fragrance.name} will be removed from your collection.") },
            confirmButton = {
                TextButton(onClick = { onRemove(item); pendingRemoval = null }) {
                    Text("Remove ${item.fragrance.name}", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { pendingRemoval = null }) { Text("Keep it") } },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShelfRow(
    row: List<SavedFragrance>,
    onOpen: (SavedFragrance) -> Unit,
    onLongPress: (SavedFragrance) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            row.forEach { item ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .combinedClickable(
                            onClick = { onOpen(item) },
                            onLongClick = { onLongPress(item) },
                            onLongClickLabel = "Remove from shelf",
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    FragranceImage(
                        url = item.fragrance.imageUrl,
                        contentDescription = item.fragrance.name,
                        modifier = Modifier.fillMaxWidth().aspectRatio(0.7f),
                    )
                    Text(
                        item.fragrance.name,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            repeat(BOTTLES_PER_SHELF - row.size) { Spacer(Modifier.weight(1f)) }
        }
        // The wooden shelf the bottles stand on.
        Spacer(Modifier.height(4.dp))
        Box(Modifier.fillMaxWidth().height(8.dp).background(VaultColors.ShelfWood))
        Box(Modifier.fillMaxWidth().height(4.dp).background(VaultColors.ShelfShadow))
    }
}
