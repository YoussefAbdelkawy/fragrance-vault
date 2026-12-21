package com.joecode.fragrancevault.ui.add

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.joecode.fragrancevault.data.Fragrance
import com.joecode.fragrancevault.ui.collection.AddTarget
import com.joecode.fragrancevault.ui.components.AddToShelfSheet
import com.joecode.fragrancevault.ui.components.AddToWishlistSheet
import com.joecode.fragrancevault.ui.components.FragranceImage
import com.joecode.fragrancevault.ui.components.LoadingState
import com.joecode.fragrancevault.ui.components.MessageState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddScreen(
    viewModel: AddViewModel,
    onBack: () -> Unit,
    onSubmitNew: ((prefillName: String) -> Unit)?,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val owned by viewModel.ownedKeys.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var picked by remember { mutableStateOf<Fragrance?>(null) }

    LaunchedEffect(viewModel) { viewModel.messages.collect { snackbar.showSnackbar(it) } }
    LaunchedEffect(viewModel) { viewModel.done.collect { onBack() } }

    val title = if (viewModel.target == AddTarget.Wishlist) "Add to wishlist" else "Add to shelf"

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    IconButton(onClick = {
                        // Google's code scanner runs in Play services and needs no camera permission.
                        val options = GmsBarcodeScannerOptions.Builder()
                            .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E)
                            .build()
                        GmsBarcodeScanning.getClient(context, options).startScan()
                            .addOnSuccessListener { code -> code.rawValue?.let(viewModel::onBarcodeScanned) }
                    }) { Icon(Icons.Filled.QrCodeScanner, contentDescription = "Scan a barcode") }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                placeholder = { Text("Search by name, house, note or accord") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
            state.unlinkedBarcode?.let {
                Text(
                    "Pick the right fragrance to link barcode $it for everyone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            when {
                state.loading -> LoadingState()
                state.failed -> MessageState("Couldn't load the catalogue", "Check your connection.") {
                    Button(onClick = { viewModel.reload() }) { Text("Try again") }
                }
                state.query.trim().length < 2 -> MessageState(
                    "Find a fragrance",
                    "Type at least two letters, or scan the barcode on the box.",
                )
                state.results.isEmpty() -> MessageState(
                    "No matches for \u201C${state.query.trim()}\u201D",
                    if (onSubmitNew != null) "Submit it and it will be added once an admin reviews it." else null,
                ) {
                    if (onSubmitNew != null) {
                        Button(onClick = { onSubmitNew(state.query.trim()) }) { Text("Submit a new fragrance") }
                    }
                }
                else -> LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(state.results, key = { it.id }) { f ->
                        ResultRow(f, owned = f.dedupeKey in owned, onClick = { picked = f })
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    }
                }
            }
        }
    }

    picked?.let { f ->
        if (viewModel.target == AddTarget.Wishlist) {
            AddToWishlistSheet(f, onDismiss = { picked = null }) { type, priority, note ->
                viewModel.addToWishlist(f, type, priority, note); picked = null
            }
        } else {
            AddToShelfSheet(f, onDismiss = { picked = null }) { type ->
                viewModel.addToShelf(f, type); picked = null
            }
        }
    }
}

@Composable
private fun ResultRow(f: Fragrance, owned: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FragranceImage(f.imageUrl, Modifier.size(56.dp))
        Column(Modifier.weight(1f)) {
            Text(f.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(f.brand, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (f.mainAccords.isNotEmpty()) {
                Text(f.mainAccords.take(3).joinToString("  ·  "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (owned) {
            Icon(Icons.Filled.CheckCircle, contentDescription = "On your shelf", tint = MaterialTheme.colorScheme.primary)
        }
    }
}
