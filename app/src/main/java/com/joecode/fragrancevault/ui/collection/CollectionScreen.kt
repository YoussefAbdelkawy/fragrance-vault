package com.joecode.fragrancevault.ui.collection

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.joecode.fragrancevault.data.SavedFragrance
import com.joecode.fragrancevault.ui.components.ConfettiBurst
import kotlinx.coroutines.launch

enum class AddTarget { Shelf, Wishlist }

@Composable
fun CollectionScreen(
    viewModel: CollectionViewModel,
    onOpenSaved: (SavedFragrance, fromWishlist: Boolean) -> Unit,
    onAdd: (AddTarget) -> Unit,
) {
    val pages = listOf("Shelf", "Wishlist", "Stats")
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var confettiKey by remember { mutableStateOf<Long?>(null) }

    val shelf by viewModel.shelf.collectAsStateWithLifecycle()
    val wishlist by viewModel.wishlist.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) { viewModel.messages.collect { snackbar.showSnackbar(it) } }
    LaunchedEffect(viewModel) { viewModel.celebrate.collect { confettiKey = it } }

    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        Column(Modifier.fillMaxSize()) {
            Text(
                "My Collection",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 8.dp),
            )
            SecondaryTabRow(selectedTabIndex = pager.currentPage) {
                pages.forEachIndexed { index, title ->
                    Tab(
                        selected = pager.currentPage == index,
                        onClick = { scope.launch { pager.animateScrollToPage(index) } },
                        text = { Text(title) },
                    )
                }
            }
            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                when (page) {
                    0 -> ShelfTab(
                        state = shelf,
                        onOpen = { onOpenSaved(it, false) },
                        onRemove = viewModel::removeFromShelf,
                        onAdd = { onAdd(AddTarget.Shelf) },
                    )
                    1 -> WishlistTab(
                        state = wishlist,
                        shelf = (shelf as? ListState.Ready)?.items.orEmpty(),
                        onOpen = { onOpenSaved(it, true) },
                        onMoveToShelf = viewModel::moveToShelf,
                        onRemove = viewModel::removeFromWishlist,
                        onUpdate = viewModel::updateWishlistItem,
                        onAdd = { onAdd(AddTarget.Wishlist) },
                    )
                    else -> StatsTab(state = shelf)
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(16.dp))
        confettiKey?.let { key -> ConfettiBurst(key = key, onFinished = { confettiKey = null }) }
    }
}
