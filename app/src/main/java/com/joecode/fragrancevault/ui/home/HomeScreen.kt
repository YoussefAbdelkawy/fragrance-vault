package com.joecode.fragrancevault.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.joecode.fragrancevault.data.AppUser
import com.joecode.fragrancevault.data.SavedFragrance
import com.joecode.fragrancevault.data.Wear
import com.joecode.fragrancevault.data.matches
import com.joecode.fragrancevault.ui.components.FragranceImage
import com.joecode.fragrancevault.ui.components.LoadingState
import com.joecode.fragrancevault.ui.components.SectionLabel
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun HomeScreen(
    user: AppUser,
    viewModel: HomeViewModel,
    onOpenSaved: (SavedFragrance) -> Unit,
    onOpenWearLog: () -> Unit,
    onAddToShelf: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var picking by remember { mutableStateOf(false) }
    LaunchedEffect(viewModel) { viewModel.messages.collect { snackbar.showSnackbar(it) } }

    HomeContent(
        user = user,
        state = state,
        snackbar = snackbar,
        onPick = { picking = true },
        onWearSuggestion = { state.suggestion?.let(viewModel::logWear) },
        onCompliment = viewModel::addCompliment,
        onOpenSaved = onOpenSaved,
        onOpenWearLog = onOpenWearLog,
        onAddToShelf = onAddToShelf,
    )

    if (picking) {
        WearPickerSheet(
            shelf = state.shelf,
            onDismiss = { picking = false },
            onPick = { viewModel.logWear(it); picking = false },
        )
    }
}

/** Stateless Home layout, separated from the ViewModel so screenshot tests can render it. */
@Composable
fun HomeContent(
    user: AppUser,
    state: HomeState,
    onPick: () -> Unit,
    onWearSuggestion: () -> Unit,
    onCompliment: (Wear) -> Unit,
    onOpenSaved: (SavedFragrance) -> Unit,
    onOpenWearLog: () -> Unit,
    onAddToShelf: () -> Unit,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
    now: LocalTime = LocalTime.now(),
) {
    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        if (state.loading) {
            LoadingState()
        } else {
            LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                item { Greeting(user, now) }
                item {
                    TodayCard(
                        state = state,
                        onPick = onPick,
                        onWearSuggestion = onWearSuggestion,
                        onCompliment = onCompliment,
                        onAddToShelf = onAddToShelf,
                    )
                }
                state.summary?.takeIf { it.total > 0 }?.let { s ->
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            MiniStat("${s.streakDays}", if (s.streakDays == 1) "day streak" else "days streak", Modifier.weight(1f))
                            MiniStat("${s.total}", if (s.total == 1) "wear logged" else "wears logged", Modifier.weight(1f))
                            MiniStat("${s.compliments}", if (s.compliments == 1) "compliment" else "compliments", Modifier.weight(1f))
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            s.mostWorn?.let { (name, n) -> Text("Most worn: $name, $n ${if (n == 1) "time" else "times"}", style = MaterialTheme.typography.bodyMedium) }
                            s.mostComplimented?.let { (name, n) -> Text("Most complimented: $name, $n ${if (n == 1) "compliment" else "compliments"}", style = MaterialTheme.typography.bodyMedium) }
                        }
                    }
                }
                if (state.wears.isNotEmpty()) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SectionLabel("Recent wears", Modifier.weight(1f))
                            TextButton(onClick = onOpenWearLog) { Text("See all") }
                        }
                    }
                    items(state.wears.take(5), key = { it.id }) { wear -> WearRow(wear) }
                }
                if (state.recentlyAdded.isNotEmpty()) {
                    item { SectionLabel("Recently added") }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(state.recentlyAdded, key = { it.docId }) { item ->
                                Column(Modifier.width(96.dp).clickable { onOpenSaved(item) }) {
                                    FragranceImage(item.fragrance.imageUrl, Modifier.size(96.dp), contentDescription = item.fragrance.name)
                                    Text(item.fragrance.name, style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }

}

@Composable
private fun Greeting(user: AppUser, now: LocalTime) {
    val hour = now.hour
    val part = when (hour) {
        in 5..11 -> "Good morning"
        in 12..17 -> "Good afternoon"
        else -> "Good evening"
    }
    val first = user.displayName?.substringBefore(' ')?.takeIf { it.isNotBlank() }
    Text(if (first != null) "$part, $first" else part, style = MaterialTheme.typography.headlineMedium)
}

@Composable
private fun TodayCard(
    state: HomeState,
    onPick: () -> Unit,
    onWearSuggestion: () -> Unit,
    onCompliment: (Wear) -> Unit,
    onAddToShelf: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel("Today")
            when {
                state.shelf.isEmpty() -> {
                    Text("Add the fragrances you own to start logging what you wear.", style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = onAddToShelf) { Text("Add to your shelf") }
                }
                state.today.isNotEmpty() -> {
                    state.today.forEach { wear ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FragranceImage(wear.imageUrl, Modifier.size(56.dp))
                        Column(Modifier.weight(1f)) {
                            Text(wear.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (wear.compliments == 0) "No compliments yet" else "${wear.compliments} ${if (wear.compliments == 1) "compliment" else "compliments"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        FilledTonalButton(onClick = { onCompliment(wear) }) {
                            Icon(Icons.Filled.Favorite, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("  Compliment")
                        }
                    }
                    }
                    TextButton(onClick = onPick) { Text("Wearing something else too?") }
                }
                else -> {
                    Text("What are you wearing today?", style = MaterialTheme.typography.titleMedium)
                    state.suggestion?.let { s ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            FragranceImage(s.fragrance.imageUrl, Modifier.size(56.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Suggestion for today", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text(s.fragrance.name, style = MaterialTheme.typography.titleMedium)
                                Text(s.fragrance.brand, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (state.suggestion != null) Button(onClick = onWearSuggestion) { Text("Wear this") }
                        OutlinedButton(onClick = onPick) { Text("Pick from my shelf") }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStat(value: String, label: String, modifier: Modifier) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun WearRow(wear: Wear, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        FragranceImage(wear.imageUrl, Modifier.size(44.dp))
        Column(Modifier.weight(1f)) {
            Text(wear.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val date = wear.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
            val compliments = if (wear.compliments > 0) "  ·  ${wear.compliments} ${if (wear.compliments == 1) "compliment" else "compliments"}" else ""
            Text(date + compliments, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            wear.note?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
        trailing()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WearPickerSheet(shelf: List<SavedFragrance>, onDismiss: () -> Unit, onPick: (SavedFragrance) -> Unit) {
    var query by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 16.dp)) {
            Text("What are you wearing?", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search your shelf") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
                items(shelf.filter { it.fragrance.matches(query) }, key = { it.docId }) { item ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onPick(item) }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        FragranceImage(item.fragrance.imageUrl, Modifier.size(44.dp))
                        Column {
                            Text(item.fragrance.name, style = MaterialTheme.typography.bodyLarge)
                            Text(item.fragrance.brand, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
}
