package com.joecode.fragrancevault.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.joecode.fragrancevault.data.Wear
import com.joecode.fragrancevault.ui.components.LoadingState
import com.joecode.fragrancevault.ui.components.MessageState
import java.time.format.DateTimeFormatter

private val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy")

/** Full history of logged wears, grouped by month, with note editing and removal. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WearLogScreen(viewModel: HomeViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var editing by remember { mutableStateOf<Wear?>(null) }
    LaunchedEffect(viewModel) { viewModel.messages.collect { snackbar.showSnackbar(it) } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Wear log") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                state.loading -> LoadingState()
                state.wears.isEmpty() -> MessageState("Nothing logged yet", "Log what you wear from the Home tab and it shows up here.")
                else -> {
                    val byMonth = state.wears.groupBy { it.date.withDayOfMonth(1) }
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        byMonth.forEach { (month, wears) ->
                            item(key = "header-$month") {
                                Text(
                                    "${month.format(monthFormat)}  ·  ${wears.size}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                            items(wears, key = { it.id }) { wear ->
                                WearRow(wear) {
                                    WearMenu(
                                        onCompliment = { viewModel.addCompliment(wear) },
                                        onEditNote = { editing = wear },
                                        onDelete = { viewModel.delete(wear) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { wear ->
        NoteDialog(
            initial = wear.note.orEmpty(),
            onDismiss = { editing = null },
            onSave = {
                viewModel.setNote(wear, it.trim().ifEmpty { null })
                editing = null
            },
        )
    }
}

@Composable
private fun WearMenu(onCompliment: () -> Unit, onEditNote: () -> Unit, onDelete: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "Options") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text("Add a compliment") }, onClick = { open = false; onCompliment() })
            DropdownMenuItem(text = { Text("Edit note") }, onClick = { open = false; onEditNote() })
            DropdownMenuItem(text = { Text("Remove from log") }, onClick = { open = false; onDelete() })
        }
    }
}

@Composable
private fun NoteDialog(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Note") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 280) text = it },
                placeholder = { Text("Weather, occasion, how it lasted") },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { TextButton(onClick = { onSave(text) }) { Text("Save note") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
