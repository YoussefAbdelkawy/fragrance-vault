package com.joecode.fragrancevault.ui.submit

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.joecode.fragrancevault.data.BottleType
import com.joecode.fragrancevault.data.Fragrance
import com.joecode.fragrancevault.data.LibraryRepository
import com.joecode.fragrancevault.data.ModerationRepository
import com.joecode.fragrancevault.data.Priority
import com.joecode.fragrancevault.ui.collection.AddTarget
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

class SubmitViewModel(
    private val uid: String,
    val target: AddTarget,
    prefillName: String,
    private val moderation: ModerationRepository,
    private val library: LibraryRepository,
) : ViewModel() {
    val form = FragranceFormState(Fragrance(name = prefillName))
    var alsoSave by mutableStateOf(true)
    var busy by mutableStateOf(false)
        private set

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 2)
    val events = _events.asSharedFlow()
    private val _done = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val done = _done.asSharedFlow()

    fun submit() {
        form.showErrors = true
        if (form.errors().isNotEmpty() || busy) return
        busy = true
        val fragrance = form.toFragrance()
        viewModelScope.launch {
            try {
                moderation.submit(uid, fragrance)
                // The submitter keeps their bottle while the submission waits for review.
                if (alsoSave) {
                    if (target == AddTarget.Wishlist) library.addToWishlist(uid, fragrance, BottleType.FullBottle, Priority.Medium, null)
                    else library.addToShelf(uid, fragrance)
                }
                _done.emit("Thanks. ${fragrance.name} will appear in search once an admin approves it.")
            } catch (e: Exception) {
                _events.emit("Couldn't submit. Check your connection and try again.")
            } finally {
                busy = false
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubmitScreen(viewModel: SubmitViewModel, onDone: (message: String) -> Unit, onBack: () -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) { viewModel.events.collect { snackbar.showSnackbar(it) } }
    LaunchedEffect(viewModel) { viewModel.done.collect(onDone) }
    val where = if (viewModel.target == AddTarget.Wishlist) "wishlist" else "shelf"

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Submit a fragrance") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "Can't find it in the catalogue? Add the details you know. Every submission is checked automatically, usually within six hours, and published if it passes.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FragranceForm(viewModel.form)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Also add it to my $where now", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Switch(checked = viewModel.alsoSave, onCheckedChange = { viewModel.alsoSave = it })
            }
            if (viewModel.form.showErrors && viewModel.form.errors().isNotEmpty()) {
                Text("Fix the highlighted fields to submit.", color = MaterialTheme.colorScheme.error)
            }
            Button(onClick = viewModel::submit, enabled = !viewModel.busy, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                if (viewModel.busy) CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                else Text("Submit fragrance")
            }
        }
    }
}
