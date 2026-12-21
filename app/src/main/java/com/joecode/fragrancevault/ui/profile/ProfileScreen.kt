package com.joecode.fragrancevault.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.joecode.fragrancevault.FragranceVaultApp
import com.joecode.fragrancevault.data.AppUser

@Composable
fun ProfileScreen(user: AppUser, onOpenAdmin: () -> Unit) {
    val container = (LocalContext.current.applicationContext as FragranceVaultApp).container
    var isAdmin by remember { mutableStateOf(false) }
    LaunchedEffect(user.uid) {
        // Admin tools live in Profile rather than the bottom bar, to keep the bar uncluttered.
        isAdmin = !user.isGuest && runCatching { container.moderationRepository.adminRecord(user.uid) != null }.getOrDefault(false)
    }
    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Profile", style = MaterialTheme.typography.headlineMedium)
        Text(
            when {
                user.isGuest -> "Browsing as a guest"
                else -> user.displayName ?: user.email ?: "Signed in"
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (isAdmin) {
            Button(onClick = onOpenAdmin, modifier = Modifier.fillMaxWidth()) { Text("Open admin tools") }
        }
        OutlinedButton(onClick = container.authRepository::signOut, modifier = Modifier.fillMaxWidth()) {
            Text("Sign out")
        }
    }
}
