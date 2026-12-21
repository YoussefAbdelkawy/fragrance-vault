package com.joecode.fragrancevault.ui.collection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.joecode.fragrancevault.data.LibraryRepository
import com.joecode.fragrancevault.data.Priority
import com.joecode.fragrancevault.data.SavedFragrance
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ListState {
    data object Loading : ListState
    data class Ready(val items: List<SavedFragrance>) : ListState
    data object Failed : ListState
}

class CollectionViewModel(
    private val uid: String,
    private val library: LibraryRepository,
) : ViewModel() {

    val shelf: StateFlow<ListState> = library.shelfFlow(uid).asListState()
    val wishlist: StateFlow<ListState> = library.wishlistFlow(uid).asListState()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    private val _celebrate = MutableSharedFlow<Long>(extraBufferCapacity = 1)
    val celebrate = _celebrate.asSharedFlow()

    fun removeFromShelf(item: SavedFragrance) = act("Couldn't remove ${item.fragrance.name}.") {
        library.removeFromShelf(uid, item.docId)
        _messages.emit("Removed ${item.fragrance.name} from your shelf.")
    }

    fun removeFromWishlist(item: SavedFragrance) = act("Couldn't remove ${item.fragrance.name}.") {
        library.removeFromWishlist(uid, item.docId)
        _messages.emit("Removed ${item.fragrance.name} from your wishlist.")
    }

    fun moveToShelf(item: SavedFragrance) = act("Couldn't move ${item.fragrance.name}. Try again.") {
        library.moveToShelf(uid, item)
        _celebrate.emit(System.currentTimeMillis())
        _messages.emit("${item.fragrance.name} is on your shelf.")
    }

    fun updateWishlistItem(item: SavedFragrance, priority: Priority, note: String?) =
        act("Couldn't save your changes.") {
            library.updateWishlistItem(uid, item.docId, priority, note)
        }

    private fun act(failure: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: Exception) {
                _messages.emit(failure)
            }
        }
    }

    private fun kotlinx.coroutines.flow.Flow<List<SavedFragrance>>.asListState(): StateFlow<ListState> =
        map<List<SavedFragrance>, ListState> { ListState.Ready(it) }
            .catch { emit(ListState.Failed) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ListState.Loading)
}
