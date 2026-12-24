package com.joecode.fragrancevault.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.joecode.fragrancevault.data.BottleType
import com.joecode.fragrancevault.data.CatalogRepository
import com.joecode.fragrancevault.data.Fragrance
import com.joecode.fragrancevault.data.LibraryRepository
import com.joecode.fragrancevault.data.ModerationRepository
import com.joecode.fragrancevault.data.Priority
import com.joecode.fragrancevault.data.SavedFragrance
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class DetailSource { Catalogue, Shelf, Wishlist }

sealed interface DetailState {
    data object Loading : DetailState
    data class Ready(
        val fragrance: Fragrance,
        val saved: SavedFragrance?,
        val onShelf: Boolean,
        val onWishlist: Boolean,
    ) : DetailState
    data object NotFound : DetailState
}

class DetailViewModel(
    private val uid: String,
    private val source: DetailSource,
    private val id: String,
    private val catalog: CatalogRepository,
    private val library: LibraryRepository,
    private val moderation: ModerationRepository? = null,
    val canSuggest: Boolean = false,
) : ViewModel() {

    private val _state = MutableStateFlow<DetailState>(DetailState.Loading)
    val state: StateFlow<DetailState> = _state.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    private val _closed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val closed = _closed.asSharedFlow()

    init {
        refresh()
    }

    private fun refresh() = viewModelScope.launch {
        try {
            val shelf = library.shelfFlow(uid).catch { emit(emptyList()) }.first()
            val wishlist = library.wishlistFlow(uid).catch { emit(emptyList()) }.first()
            val saved = when (source) {
                DetailSource.Shelf -> shelf.firstOrNull { it.docId == id }
                DetailSource.Wishlist -> wishlist.firstOrNull { it.docId == id }
                DetailSource.Catalogue -> null
            }
            val fragrance = saved?.fragrance ?: if (source == DetailSource.Catalogue) {
                catalog.byId(id) ?: catalog.load().firstOrNull { it.id == id }
            } else {
                null
            }
            _state.value = if (fragrance == null) {
                DetailState.NotFound
            } else {
                DetailState.Ready(
                    fragrance = fragrance,
                    saved = saved,
                    onShelf = shelf.any { it.fragrance.dedupeKey == fragrance.dedupeKey },
                    onWishlist = wishlist.any { it.fragrance.dedupeKey == fragrance.dedupeKey },
                )
            }
        } catch (e: Exception) {
            _state.value = DetailState.NotFound
        }
    }

    fun addToShelf(type: BottleType) = act("Couldn't add it. Try again.") { f ->
        library.addToShelf(uid, f, type)
        _messages.emit("Added ${f.name} to your shelf.")
    }

    fun addToWishlist(type: BottleType, priority: Priority, note: String?) = act("Couldn't add it. Try again.") { f ->
        library.addToWishlist(uid, f, type, priority, note)
        _messages.emit("Added ${f.name} to your wishlist.")
    }

    fun removeSaved() {
        val ready = _state.value as? DetailState.Ready ?: return
        val saved = ready.saved ?: return
        viewModelScope.launch {
            try {
                if (source == DetailSource.Wishlist) library.removeFromWishlist(uid, saved.docId)
                else library.removeFromShelf(uid, saved.docId)
                _closed.emit(Unit)
            } catch (e: Exception) {
                _messages.emit("Couldn't remove it. Try again.")
            }
        }
    }

    fun suggestCorrection(field: String, value: String) {
        val ready = _state.value as? DetailState.Ready ?: return
        val repo = moderation ?: return
        if (value.isBlank()) return
        viewModelScope.launch {
            try {
                repo.suggestCorrection(uid, ready.fragrance.id, field, value)
                _messages.emit("Thanks. It's applied once another collector suggests the same fix.")
            } catch (e: Exception) {
                _messages.emit("Couldn't send your suggestion. Try again.")
            }
        }
    }

    private fun act(failure: String, block: suspend (Fragrance) -> Unit) {
        val ready = _state.value as? DetailState.Ready ?: return
        viewModelScope.launch {
            try {
                block(ready.fragrance)
                refresh()
            } catch (e: Exception) {
                _messages.emit(failure)
            }
        }
    }
}
