package com.joecode.fragrancevault.ui.community

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.joecode.fragrancevault.data.REVIEW_MAX_LENGTH
import com.joecode.fragrancevault.data.Review
import com.joecode.fragrancevault.ui.components.LoadingState
import com.joecode.fragrancevault.ui.components.MessageState
import com.joecode.fragrancevault.ui.theme.Spacing
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityScreen(viewModel: CommunityViewModel) {
    val state by viewModel.state.collectAsState()
    val posting by viewModel.posting.collectAsState()
    val formError by viewModel.formError.collectAsState()
    var writing by rememberSaveable { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Review?>(null) }
    val canPost = !viewModel.user.isGuest

    Scaffold(
        topBar = { TopAppBar(title = { Text("Community") }) },
        floatingActionButton = {
            if (canPost) {
                ExtendedFloatingActionButton(
                    onClick = { viewModel.clearFormError(); writing = true },
                    icon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                    text = { Text("Write a review") },
                )
            }
        },
    ) { padding ->
        val modifier = Modifier.padding(padding)
        when {
            state.loading -> LoadingState(modifier)
            state.error != null -> MessageState(state.error!!, modifier = modifier)
            state.reviews.isEmpty() -> MessageState(
                title = "No reviews yet",
                body = if (canPost) "Share what you think of a fragrance you own." else "Create an account in Profile to post reviews.",
                modifier = modifier,
            )
            else -> LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(Spacing.screen, Spacing.lg, Spacing.screen, 96.dp),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                if (!canPost) {
                    item {
                        Text(
                            "Create an account in Profile to post your own reviews.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(state.reviews, key = { it.id }) { review ->
                    ReviewCard(
                        review = review,
                        isMine = review.uid == viewModel.user.uid,
                        onDelete = { pendingDelete = review },
                    )
                }
            }
        }
    }

    if (writing) {
        ReviewDialog(
            posting = posting,
            error = formError,
            onDismiss = { writing = false },
            onPost = { name, brand, rating, text -> viewModel.post(name, brand, rating, text) { writing = false } },
        )
    }
    pendingDelete?.let { review ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete your review of ${review.name}?") },
            text = { Text("This removes it from the community feed.") },
            confirmButton = {
                TextButton(onClick = { viewModel.delete(review); pendingDelete = null }) { Text("Delete review") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Keep it") } },
        )
    }
}



@Composable
private fun ReviewCard(review: Review, isMine: Boolean, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(review.brand, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(review.name, style = MaterialTheme.typography.titleMedium)
            Stars(review.rating)
            Text(review.text, style = MaterialTheme.typography.bodyMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "${review.author} · ${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(review.createdAt))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (isMine) {
                    Text(
                        "Delete",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable(onClick = onDelete),
                    )
                }
            }
        }
    }
}

@Composable
private fun Stars(rating: Int, onPick: ((Int) -> Unit)? = null) {
    Row(Modifier.semantics { contentDescription = "$rating out of 5 stars" }) {
        for (i in 1..5) {
            val icon = if (i <= rating) Icons.Filled.Star else Icons.Outlined.StarOutline
            if (onPick != null) {
                IconButton(onClick = { onPick(i) }) {
                    Icon(icon, contentDescription = "$i stars", tint = MaterialTheme.colorScheme.primary)
                }
            } else {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun ReviewDialog(
    posting: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onPost: (String, String, Int, String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var brand by rememberSaveable { mutableStateOf("") }
    var rating by rememberSaveable { mutableIntStateOf(0) }
    var text by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Write a review") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                OutlinedTextField(name, { name = it }, label = { Text("Fragrance") }, singleLine = true)
                OutlinedTextField(brand, { brand = it }, label = { Text("House") }, singleLine = true)
                Stars(rating) { rating = it }
                OutlinedTextField(
                    text,
                    { if (it.length <= REVIEW_MAX_LENGTH) text = it },
                    label = { Text("Your review") },
                    supportingText = { Text("${text.length} / $REVIEW_MAX_LENGTH") },
                    minLines = 3,
                )
                if (error != null) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = { onPost(name, brand, rating, text) }, enabled = !posting) {
                Text(if (posting) "Posting..." else "Post review")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
