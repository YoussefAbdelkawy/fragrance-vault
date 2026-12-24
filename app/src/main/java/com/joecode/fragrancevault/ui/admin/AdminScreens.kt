package com.joecode.fragrancevault.ui.admin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.joecode.fragrancevault.data.AdminEntry
import com.joecode.fragrancevault.data.BotStatus
import com.joecode.fragrancevault.data.PendingSubmission
import com.joecode.fragrancevault.ui.components.FragranceImage
import com.joecode.fragrancevault.ui.components.LoadingState
import com.joecode.fragrancevault.ui.components.MessageState
import com.joecode.fragrancevault.ui.submit.FragranceForm
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(viewModel: AdminViewModel, onReview: (PendingSubmission) -> Unit, onBack: () -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(viewModel) { viewModel.messages.collect { snackbar.showSnackbar(it) } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Catalogue") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
                actions = { TextButton(onClick = { viewModel.refresh() }) { Text("Refresh") } },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            when {
                !viewModel.checked -> LoadingState()
                viewModel.failed -> MessageState("Couldn't load the admin tools", "Check your connection.") {
                    Button(onClick = { viewModel.refresh() }) { Text("Try again") }
                }
                viewModel.me == null -> MessageState("Admins only", "Your account doesn't have admin access.")
                else -> {
                    val superAdmin = viewModel.me?.superAdmin == true
                    if (superAdmin) {
                        SecondaryTabRow(selectedTabIndex = tab) {
                            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Automation") })
                            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Admins") })
                        }
                    }
                    if (tab == 1 && superAdmin) AdminsTab(viewModel) else PendingTab(viewModel.bot, viewModel.pending, onReview)
                }
            }
        }
    }
}

@Composable
private fun PendingTab(bot: BotStatus?, pending: List<PendingSubmission>?, onReview: (PendingSubmission) -> Unit) {
    when {
        pending == null -> LoadingState()
        else -> LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
            item { BotCard(bot) }
            item {
                Text(
                    if (pending.isEmpty()) "Nothing waiting. New submissions are checked automatically."
                    else "${pending.size} waiting for the next automatic check. Tap one to review it yourself now.",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            items(pending, key = { it.docId }) { s ->
                Row(
                    Modifier.fillMaxWidth().clickable { onReview(s) }.padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FragranceImage(s.fragrance.imageUrl, Modifier.size(48.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.fragrance.name, style = MaterialTheme.typography.titleMedium)
                        Text(s.fragrance.brand, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        s.submittedAt?.let {
                            Text("Submitted ${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(it))}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Text("Review now", color = MaterialTheme.colorScheme.primary)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            }
        }
    }
}

@Composable
private fun BotCard(bot: BotStatus?) {
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Catalogue bot", style = MaterialTheme.typography.titleMedium)
            if (bot?.lastRun == null) {
                Text(
                    "Not running yet. Add the FIREBASE_SERVICE_ACCOUNT secret to the GitHub repository to turn it on.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    "Last run ${DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(bot.lastRun))}. Runs every six hours.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "${bot.catalogueSize} fragrances. Last run: ${bot.published} published, ${bot.merged} merged into existing entries, ${bot.rejected} rejected, ${bot.corrected} corrections applied.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun AdminsTab(viewModel: AdminViewModel) {
    var email by rememberSaveable { mutableStateOf("") }
    var revoking by remember { mutableStateOf<AdminEntry?>(null) }
    val context = LocalContext.current
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Starter catalogue", style = MaterialTheme.typography.titleMedium)
            Text(
                "Adds about a hundred well-known fragrances. Anything already in the catalogue is skipped, so it's safe to run again.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
            )
            OutlinedButton(
                onClick = {
                    val json = context.assets.open("catalogue/starter.json").bufferedReader().use { it.readText() }
                    viewModel.importStarter(json)
                },
                enabled = !viewModel.importing,
            ) { Text(if (viewModel.importing) "Importing" else "Import starter catalogue") }
        }
        item {
            Text("Grant admin access", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Their account email") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = { viewModel.grant(email); email = "" }, enabled = email.isNotBlank()) { Text("Grant") }
            }
        }
        item { Text("Current admins", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp)) }
        items(viewModel.admins, key = { it.uid }) { a ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(a.email ?: a.uid, style = MaterialTheme.typography.bodyLarge)
                    Text(if (a.superAdmin) "Super admin" else "Admin", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (!a.superAdmin) TextButton(onClick = { revoking = a }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
            }
        }
    }
    revoking?.let { a ->
        AlertDialog(
            onDismissRequest = { revoking = null },
            title = { Text("Remove admin access?") },
            text = { Text("${a.email ?: "This account"} will no longer be able to review submissions.") },
            confirmButton = { TextButton(onClick = { viewModel.revoke(a); revoking = null }) { Text("Remove access", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { revoking = null }) { Text("Cancel") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewScreen(viewModel: ReviewViewModel, onDone: (String) -> Unit, onBack: () -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    var rejecting by remember { mutableStateOf(false) }
    var reason by remember { mutableStateOf("") }
    LaunchedEffect(viewModel) { viewModel.messages.collect { snackbar.showSnackbar(it) } }
    LaunchedEffect(viewModel) { viewModel.done.collect(onDone) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Review submission") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val form = viewModel.form
        when {
            viewModel.missing -> MessageState("Submission not found", "Another admin may have reviewed it already.", Modifier.padding(padding))
            form == null -> LoadingState(Modifier.padding(padding))
            else -> Column(
                Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text("Check and correct the details before publishing.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FragranceForm(form, showImageUrl = true)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { rejecting = true }, enabled = !viewModel.busy, modifier = Modifier.weight(1f)) {
                        Text("Reject", color = MaterialTheme.colorScheme.error)
                    }
                    Button(onClick = viewModel::approve, enabled = !viewModel.busy, modifier = Modifier.weight(1f)) { Text("Approve and publish") }
                }
            }
        }
    }

    if (rejecting) {
        AlertDialog(
            onDismissRequest = { rejecting = false },
            title = { Text("Reject this submission?") },
            text = {
                OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason (optional)") }, placeholder = { Text("Duplicate, incomplete, not a real fragrance") })
            },
            confirmButton = { TextButton(onClick = { rejecting = false; viewModel.reject(reason) }) { Text("Reject submission", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { rejecting = false }) { Text("Cancel") } },
        )
    }
}
