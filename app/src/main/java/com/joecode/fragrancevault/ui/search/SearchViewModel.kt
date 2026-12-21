package com.joecode.fragrancevault.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.joecode.fragrancevault.data.CatalogRepository
import com.joecode.fragrancevault.data.Fragrance
import com.joecode.fragrancevault.data.LibraryRepository
import com.joecode.fragrancevault.data.genderGroup
import com.joecode.fragrancevault.data.longevityScore
import com.joecode.fragrancevault.data.search
import com.joecode.fragrancevault.data.seasonGroup
import com.joecode.fragrancevault.data.sillageScore
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class GenderFilter(val label: String, val group: String?) { Any("Any", null), Male("Male", "Male"), Female("Female", "Female"), Unisex("Unisex", "Unisex") }
enum class SeasonFilter(val label: String) { Any("Any season"), Spring("Spring"), Summer("Summer"), Fall("Fall"), Winter("Winter") }
enum class LongevityFilter(val label: String, val range: ClosedFloatingPointRange<Double>?) {
    Any("Any longevity", null), Moderate("Moderate", 0.0..2.4), Long("Long lasting", 2.5..4.4), Eternal("Eternal", 4.5..5.0)
}
enum class SillageFilter(val label: String, val range: ClosedFloatingPointRange<Double>?) {
    Any("Any sillage", null), Soft("Soft", 0.0..1.7), Moderate("Moderate", 1.8..2.4), Strong("Strong", 2.5..4.0)
}

data class Filters(
    val gender: GenderFilter = GenderFilter.Any,
    val season: SeasonFilter = SeasonFilter.Any,
    val longevity: LongevityFilter = LongevityFilter.Any,
    val sillage: SillageFilter = SillageFilter.Any,
) {
    val activeCount: Int get() = listOf(gender != GenderFilter.Any, season != SeasonFilter.Any, longevity != LongevityFilter.Any, sillage != SillageFilter.Any).count { it }

    fun accepts(f: Fragrance): Boolean {
        if (gender.group != null && genderGroup(f.gender) != gender.group) return false
        if (season != SeasonFilter.Any) {
            // A fragrance suits a season when that season is among its top two.
            val top = f.seasonRanking.sortedByDescending { it.score }.take(2).mapNotNull { seasonGroup(it.name) }
            if (season.label !in top) return false
        }
        longevity.range?.let { r -> if (longevityScore(f.longevity)?.let { it in r } != true) return false }
        sillage.range?.let { r -> if (sillageScore(f.sillage)?.let { it in r } != true) return false }
        return true
    }
}

data class SearchUiState(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val query: String = "",
    val filters: Filters = Filters(),
    val results: List<Fragrance> = emptyList(),
    val total: Int = 0,
    val compare: List<Fragrance> = emptyList(),
)

class SearchViewModel(
    uid: String,
    private val catalog: CatalogRepository,
    library: LibraryRepository,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val filters = MutableStateFlow(Filters())
    private val compare = MutableStateFlow<List<Fragrance>>(emptyList())
    private val status = MutableStateFlow(0) // 0 loading, 1 ready, 2 failed

    val owned: StateFlow<List<Fragrance>> = library.shelfFlow(uid)
        .map { list -> list.map { it.fragrance } }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val state: StateFlow<SearchUiState> = combine(catalog.catalogue, query, filters, compare, status) { all, q, f, c, s ->
        val list = all.orEmpty()
        SearchUiState(
            loading = s == 0 && all == null,
            failed = s == 2,
            query = q,
            filters = f,
            results = list.search(q).filter(f::accepts),
            total = list.size,
            compare = c,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState())

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    init {
        reload()
    }

    fun reload(force: Boolean = false) = viewModelScope.launch {
        status.value = 0
        status.value = try {
            catalog.load(force); 1
        } catch (e: Exception) {
            2
        }
    }

    fun onQueryChange(value: String) { query.value = value }
    fun setFilters(value: Filters) { filters.value = value }
    fun clearFilters() { filters.value = Filters() }

    fun toggleCompare(f: Fragrance) {
        val current = compare.value
        compare.value = when {
            current.any { it.id == f.id } -> current.filterNot { it.id == f.id }
            current.size >= 2 -> {
                _messages.tryEmit("You can compare two fragrances at a time.")
                current
            }
            else -> current + f
        }
    }

    fun clearCompare() { compare.value = emptyList() }
}
