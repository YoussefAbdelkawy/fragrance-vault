package com.joecode.fragrancevault.ui.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.joecode.fragrancevault.data.AppUser
import com.joecode.fragrancevault.data.AuthRepository
import com.joecode.fragrancevault.data.Badge
import com.joecode.fragrancevault.data.LibraryRepository
import com.joecode.fragrancevault.data.ModerationRepository
import com.joecode.fragrancevault.data.WearRepository
import com.joecode.fragrancevault.data.computeBadges
import com.joecode.fragrancevault.data.computeStats
import com.joecode.fragrancevault.data.passportCountries
import com.joecode.fragrancevault.ui.auth.AuthViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileState(
    val loading: Boolean = true,
    val bottles: Int = 0,
    val wishlist: Int = 0,
    val collectionValue: Double = 0.0,
    val wears: Int = 0,
    val countries: List<Pair<String, Int>> = emptyList(),
    val badges: List<Badge> = emptyList(),
)

class ProfileViewModel(
    private val user: AppUser,
    private val auth: AuthRepository,
    library: LibraryRepository,
    wearRepo: WearRepository,
    private val moderation: ModerationRepository,
) : ViewModel() {

    val state: StateFlow<ProfileState> = combine(
        library.shelfFlow(user.uid).catch { emit(emptyList()) },
        library.wishlistFlow(user.uid).catch { emit(emptyList()) },
        wearRepo.wearsFlow(user.uid).catch { emit(emptyList()) },
    ) { shelf, wishlist, wears ->
        val stats = computeStats(shelf)
        ProfileState(
            loading = false,
            bottles = shelf.size,
            wishlist = wishlist.size,
            collectionValue = stats.totalValue,
            wears = wears.size,
            countries = passportCountries(shelf),
            badges = computeBadges(shelf, wears),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileState())

    var isAdmin by mutableStateOf(false)
        private set

    // Guest upgrade form
    var linking by mutableStateOf(false)
        private set
    var linkError by mutableStateOf<String?>(null)
        private set

    /** True on a brand-new database where nobody owns the admin tools yet. */
    var canClaimOwner by mutableStateOf(false)
        private set

    init {
        if (!user.isGuest) {
            // Admin tools live in Profile rather than the bottom bar, to keep the bar uncluttered.
            viewModelScope.launch {
                isAdmin = runCatching { moderation.adminRecord(user.uid) != null }.getOrDefault(false)
                canClaimOwner = !isAdmin && runCatching { !moderation.ownerClaimed() }.getOrDefault(false)
            }
        }
    }

    var claimError by mutableStateOf<String?>(null)
        private set

    fun claimOwner() = viewModelScope.launch {
        claimError = null
        try {
            moderation.claimOwnership(user.uid, user.email)
            isAdmin = true
            canClaimOwner = false
        } catch (e: Exception) {
            claimError = "Couldn't set you up as owner. Someone may have done it already."
            canClaimOwner = runCatching { !moderation.ownerClaimed() }.getOrDefault(false)
        }
    }

    fun linkGuest(email: String, password: String, onDone: () -> Unit) {
        if (linking) return
        val problem = AuthViewModel.validateEmail(email) ?: AuthViewModel.validatePassword(password)
        if (problem != null) {
            linkError = problem
            return
        }
        linking = true
        linkError = null
        viewModelScope.launch {
            try {
                auth.linkGuestWithEmail(email.trim(), password)
                onDone()
            } catch (e: Exception) {
                linkError = AuthViewModel.friendlyMessage(e)
            } finally {
                linking = false
            }
        }
    }

    fun clearLinkError() {
        linkError = null
    }

    fun signOut() = auth.signOut()
}
