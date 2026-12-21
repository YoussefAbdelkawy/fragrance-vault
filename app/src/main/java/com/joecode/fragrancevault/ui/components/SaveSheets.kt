package com.joecode.fragrancevault.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.joecode.fragrancevault.data.BottleType
import com.joecode.fragrancevault.data.Fragrance
import com.joecode.fragrancevault.data.Priority

/** Asks what kind of bottle is being added, then adds it to the shelf. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToShelfSheet(fragrance: Fragrance, onDismiss: () -> Unit, onConfirm: (BottleType) -> Unit) {
    var type by remember { mutableStateOf(BottleType.FullBottle) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        SheetBody(title = "Add ${fragrance.name} to your shelf") {
            Text("What do you own?", style = MaterialTheme.typography.labelLarge)
            ChoiceChipRow(BottleType.entries.map { it to it.label }, type, { type = it })
            SheetButtons(confirm = "Add to shelf", onDismiss = onDismiss, onConfirm = { onConfirm(type) })
        }
    }
}

/** Collects bottle type, priority and an optional note, then adds to the wishlist. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToWishlistSheet(
    fragrance: Fragrance,
    onDismiss: () -> Unit,
    onConfirm: (BottleType, Priority, String?) -> Unit,
) {
    var type by remember { mutableStateOf(BottleType.FullBottle) }
    var priority by remember { mutableStateOf(Priority.Medium) }
    var note by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        SheetBody(title = "Add ${fragrance.name} to your wishlist") {
            Text("Looking for", style = MaterialTheme.typography.labelLarge)
            ChoiceChipRow(BottleType.entries.map { it to it.label }, type, { type = it })
            Text("Priority", style = MaterialTheme.typography.labelLarge)
            ChoiceChipRow(Priority.entries.map { it to it.label }, priority, { priority = it })
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(200) },
                label = { Text("Personal note (optional)") },
                modifier = Modifier.fillMaxWidth(),
            )
            SheetButtons(confirm = "Add to wishlist", onDismiss = onDismiss, onConfirm = { onConfirm(type, priority, note) })
        }
    }
}

@Composable
private fun SheetBody(title: String, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        content()
    }
}

@Composable
private fun SheetButtons(confirm: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, androidx.compose.ui.Alignment.End)) {
        TextButton(onClick = onDismiss) { Text("Cancel") }
        Button(onClick = onConfirm) { Text(confirm) }
    }
}
