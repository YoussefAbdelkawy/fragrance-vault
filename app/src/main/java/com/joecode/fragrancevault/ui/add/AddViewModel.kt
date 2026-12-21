package com.joecode.fragrancevault.ui.add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.joecode.fragrancevault.data.BarcodeRepository
import com.joecode.fragrancevault.data.BottleType
import com.joecode.fragrancevault.data.CatalogRepository
import com.joecode.fragrancevault.data.Fragrance
import com.joecode.fragrancevault.data.LibraryRepository
import com.joecode.fragrancevault.data.Priority
import com.joecode.fragrancevault.data.search
import com.joecode.fragrancevault.ui.collection.AddTarget
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AddUiState(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val query: String = "",
    val results: List<Fragrance> = emptyList(),
    /** A scanned barcode with no fragrance linked yet; the next pick links it. */
    val unlinkedBarcode: String? = null,
)

class AddViewModel(
    private val uid: String,
    val target: AddTarget,
    private val catalog: CatalogRepository,
    private val library: LibraryRepository,
    private val barcodes: BarcodeRepository,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val loadState = MutableStateFlow(LoadState.Loading)
    private val barcode = MutableStateFlow<String?>(null)

    private enum class LoadState { Loading, Ready, Failed }

    /** Keys of everything already on the shelf, so duplicates can be flagged. */
    val ownedKeys: StateFlow<Set<String>> = library.shelfFlow(uid)
        .map { list -> list.map { it.fragrance.dedupeKey }.toSet() }
        .catch { emit(emptySet()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val state: StateFlow<AddUiState> = combine(catalog.catalogue, query, loadState, barcode) { all, q, load, code ->
        AddUiState(
            loading = load == LoadState.Loading,
            failed = load == LoadState.Failed,
            query = q,
            results = if (q.trim().length >= 2) all.orEmpty().search(q).take(60) else emptyList(),
            unlinkedBarcode = code,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AddUiState())

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    private val _done = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val done = _done.asSharedFlow()

    init {
        reload()
    }

    fun reload() = viewModelScope.launch {
        loadState.value = LoadState.Loading
        loadState.value = try {
            catalog.load()
            LoadState.Ready
        } catch (e: Exception) {
            LoadState.Failed
        }
    }

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onBarcodeScanned(code: String) = viewModelScope.launch {
        val match = barcodes.lookup(code, catalog.load())
        if (match != null) {
            barcode.value = null
            query.value = match.name
            _messages.emit("Found ${match.name} by ${match.brand}.")
        } else {
            barcode.value = code
            _messages.emit("This barcode isn't linked yet. Search for the fragrance and pick it to link it.")
        }
    }

    fun addToShelf(fragrance: Fragrance, type: BottleType) = save(fragrance) {
        if (fragrance.dedupeKey in ownedKeys.value) {
            _messages.emit("${fragrance.name} is already on your shelf.")
            return@save false
        }
        library.addToShelf(uid, fragrance, type)
        _messages.emit("Added ${fragrance.name} to your shelf.")
        true
    }

    fun addToWishlist(fragrance: Fragrance, type: BottleType, priority: Priority, note: String?) = save(fragrance) {
        library.addToWishlist(uid, fragrance, type, priority, note)
        _messages.emit("Added ${fragrance.name} to your wishlist.")
        true
    }

    private fun save(fragrance: Fragrance, block: suspend () -> Boolean) = viewModelScope.launch {
        try {
            if (block()) {
                barcode.value?.let { code ->
                    barcodes.link(code, fragrance.id, uid)
                    barcode.value = null
                }
                if (target == AddTarget.Wishlist) _done.emit(Unit)
            }
        } catch (e: Exception) {
            _messages.emit("Couldn't save ${fragrance.name}. Check your connection and try again.")
        }
    }
}
