package com.joecode.fragrancevault.ui.community

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.joecode.fragrancevault.data.AppUser
import com.joecode.fragrancevault.data.CommunityRepository
import com.joecode.fragrancevault.data.Review
import com.joecode.fragrancevault.data.validateReview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CommunityState(
    val loading: Boolean = true,
    val reviews: List<Review> = emptyList(),
    val error: String? = null,
)

class CommunityViewModel(
    val user: AppUser,
    private val community: CommunityRepository,
) : ViewModel() {

    val state: StateFlow<CommunityState> = community.latestFlow()
        .map { CommunityState(loading = false, reviews = it) }
        .catch { emit(CommunityState(loading = false, error = "Couldn't load reviews. Check your connection.")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CommunityState())

    private val _posting = MutableStateFlow(false)
    val posting = _posting.asStateFlow()
    private val _formError = MutableStateFlow<String?>(null)
    val formError = _formError.asStateFlow()

    fun clearFormError() { _formError.value = null }

    /** Posts the review and calls [onDone] on success. */
    fun post(name: String, brand: String, rating: Int, text: String, onDone: () -> Unit) {
        validateReview(name, brand, rating, text)?.let { _formError.value = it; return }
        viewModelScope.launch {
            _posting.value = true
            runCatching { community.post(user, name, brand, rating, text) }
                .onSuccess { _formError.value = null; onDone() }
                .onFailure { _formError.value = "Couldn't post your review. Try again." }
            _posting.value = false
        }
    }

    fun delete(review: Review) = viewModelScope.launch {
        runCatching { community.delete(review.id) }
    }
}
