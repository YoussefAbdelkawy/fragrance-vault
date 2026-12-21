package com.joecode.fragrancevault.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.joecode.fragrancevault.data.LibraryRepository
import com.joecode.fragrancevault.data.SavedFragrance
import com.joecode.fragrancevault.data.Wear
import com.joecode.fragrancevault.data.WearRepository
import com.joecode.fragrancevault.data.WearSummary
import com.joecode.fragrancevault.data.suggestForToday
import com.joecode.fragrancevault.data.summarizeWears
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class HomeState(
    val loading: Boolean = true,
    val shelf: List<SavedFragrance> = emptyList(),
    val wears: List<Wear> = emptyList(),
    val today: List<Wear> = emptyList(),
    val suggestion: SavedFragrance? = null,
    val summary: WearSummary? = null,
    val recentlyAdded: List<SavedFragrance> = emptyList(),
)

class HomeViewModel(
    private val uid: String,
    library: LibraryRepository,
    private val wearRepo: WearRepository,
) : ViewModel() {

    val state: StateFlow<HomeState> = combine(
        library.shelfFlow(uid).catch { emit(emptyList()) },
        wearRepo.wearsFlow(uid).catch { emit(emptyList()) },
    ) { shelf, wears ->
        val todayDate = LocalDate.now()
        val today = wears.filter { it.date == todayDate }
        HomeState(
            loading = false,
            shelf = shelf,
            wears = wears,
            today = today,
            suggestion = if (today.isEmpty()) suggestForToday(shelf, wears, todayDate) else null,
            summary = summarizeWears(wears, todayDate),
            recentlyAdded = shelf.take(5),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    fun logWear(item: SavedFragrance) = act("Couldn't log that. Try again.") {
        wearRepo.logWear(uid, item)
        _messages.emit("Logged ${item.fragrance.name} for today.")
    }

    fun addCompliment(wear: Wear) = act("Couldn't save the compliment.") {
        wearRepo.addCompliment(uid, wear.id)
    }

    fun setNote(wear: Wear, note: String?) = act("Couldn't save the note.") {
        wearRepo.setNote(uid, wear.id, note)
    }

    fun delete(wear: Wear) = act("Couldn't remove that entry.") {
        wearRepo.delete(uid, wear.id)
        _messages.emit("Removed ${wear.name} from your wear log.")
    }

    private fun act(failure: String, block: suspend () -> Unit) = viewModelScope.launch {
        try {
            block()
        } catch (e: Exception) {
            _messages.emit(failure)
        }
    }
}
