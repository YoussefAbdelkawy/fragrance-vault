package com.joecode.fragrancevault.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.joecode.fragrancevault.data.AppUser
import com.joecode.fragrancevault.data.Badge
import com.joecode.fragrancevault.ui.components.CountriesMap
import com.joecode.fragrancevault.ui.components.SectionLabel
import com.joecode.fragrancevault.ui.util.capitalized
import com.joecode.fragrancevault.ui.util.formatPrice

@Composable
fun ProfileScreen(user: AppUser, viewModel: ProfileViewModel, onOpenAdmin: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showLink by rememberSaveable { mutableStateOf(false) }
    var confirmGuestSignOut by rememberSaveable { mutableStateOf(false) }

    ProfileContent(
        user = user,
        state = state,
        isAdmin = viewModel.isAdmin,
        canClaimOwner = viewModel.canClaimOwner,
        claimError = viewModel.claimError,
        onClaimOwner = viewModel::claimOwner,
        onCreateAccount = { showLink = true },
        onOpenAdmin = onOpenAdmin,
        onSignOut = { if (user.isGuest) confirmGuestSignOut = true else viewModel.signOut() },
    )

    if (showLink) {
        LinkAccountDialog(
            busy = viewModel.linking,
            error = viewModel.linkError,
            onDismiss = { showLink = false; viewModel.clearLinkError() },
            onSubmit = { email, password -> viewModel.linkGuest(email, password) { showLink = false } },
        )
    }
    if (confirmGuestSignOut) {
        AlertDialog(
            onDismissRequest = { confirmGuestSignOut = false },
            title = { Text("Sign out of the guest account?") },
            text = { Text("Everything you saved as a guest will be lost. Create an account first to keep it.") },
            confirmButton = {
                TextButton(onClick = { confirmGuestSignOut = false; viewModel.signOut() }) { Text("Sign out and lose data") }
            },
            dismissButton = { TextButton(onClick = { confirmGuestSignOut = false }) { Text("Keep me signed in") } },
        )
    }
}

/** Stateless Profile layout, separated from the ViewModel so screenshot tests can render it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileContent(
    user: AppUser,
    state: ProfileState,
    isAdmin: Boolean,
    onCreateAccount: () -> Unit,
    canClaimOwner: Boolean = false,
    claimError: String? = null,
    onClaimOwner: () -> Unit = {},
    onOpenAdmin: () -> Unit,
    onSignOut: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Header(user)

        if (user.isGuest) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = MaterialTheme.shapes.large,
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("You're using a guest account", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Your shelf, wishlist and wear log are saved to this guest account only. If you sign out or reinstall, they're gone. Create an account to keep them.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(onClick = onCreateAccount) { Text("Create account") }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Stat(state.bottles.toString(), if (state.bottles == 1) "bottle" else "bottles", Modifier.weight(1f))
            Stat(formatPrice(state.collectionValue), "est. value", Modifier.weight(1f))
            Stat(state.wears.toString(), if (state.wears == 1) "wear" else "wears", Modifier.weight(1f))
        }

        SectionLabel("Scent passport")
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            shape = MaterialTheme.shapes.large,
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val count = state.countries.size
                Text(
                    when (count) {
                        0 -> "Countries of origin from your shelf show up here."
                        1 -> "Your shelf comes from 1 country."
                        else -> "Your shelf comes from $count countries."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                CountriesMap(
                    countries = state.countries.map { it.first },
                    description = "World map highlighting $count countries of origin",
                )
                if (count > 0) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.countries.forEach { (country, n) ->
                            Text(
                                "${countryDisplayName(country)}  $n",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.shapes.small)
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        val earned = state.badges.count { it.earned }
        SectionLabel("Badges  ·  $earned of ${state.badges.size}")
        state.badges.sortedByDescending { it.earned }.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { BadgeCard(it, Modifier.weight(1f)) }
                if (pair.size == 1) Box(Modifier.weight(1f))
            }
        }

        if (canClaimOwner) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = MaterialTheme.shapes.large,
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Set up as owner", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Nobody runs this catalogue yet. As owner you can import the starter catalogue, review submissions and choose other admins. Only the first account to do this becomes owner.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (claimError != null) Text(claimError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = onClaimOwner) { Text("Make me the owner") }
                }
            }
        }

        if (isAdmin) {
            Button(onClick = onOpenAdmin, modifier = Modifier.fillMaxWidth()) { Text("Open catalogue tools") }
        }
        OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Sign out") }
    }

}

@Composable
private fun Header(user: AppUser) {
    val name = when {
        user.isGuest -> "Guest"
        else -> user.displayName?.takeIf { it.isNotBlank() } ?: user.email?.substringBefore("@") ?: "Collector"
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(
            Modifier.size(56.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                name.first().uppercase(),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
        Column {
            Text(name, style = MaterialTheme.typography.headlineSmall)
            if (!user.isGuest && user.email != null) {
                Text(user.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = modifier,
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun BadgeCard(badge: Badge, modifier: Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier,
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
                if (badge.earned) Icons.Filled.WorkspacePremium else Icons.Filled.Lock,
                contentDescription = if (badge.earned) "Earned" else "Locked",
                tint = if (badge.earned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(badge.title, style = MaterialTheme.typography.titleSmall)
            Text(badge.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (!badge.earned) {
                LinearProgressIndicator(progress = { badge.fraction }, modifier = Modifier.fillMaxWidth())
                Text(
                    "${badge.progress.coerceAtMost(badge.goal)} / ${badge.goal}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun LinkAccountDialog(
    busy: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Create account") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Everything you saved as a guest moves to the new account.", style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    supportingText = { Text("At least 6 characters") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error != null) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = { onSubmit(email, password) }, enabled = !busy) {
                Text(if (busy) "Creating account" else "Create account")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") } },
    )
}

private val lowercaseWords = setOf("of", "and", "the", "d'ivoire")

/** "united states of america" becomes "United States of America". */
internal fun countryDisplayName(key: String): String =
    key.split(" ").mapIndexed { i, word -> if (i > 0 && word in lowercaseWords) word else word.capitalized() }.joinToString(" ")
