package com.joecode.fragrancevault.ui.admin

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.joecode.fragrancevault.data.AdminEntry
import com.joecode.fragrancevault.data.BotStatus
import com.joecode.fragrancevault.data.CatalogRepository
import com.joecode.fragrancevault.data.ModerationRepository
import com.joecode.fragrancevault.data.parseStarterCatalogue
import com.joecode.fragrancevault.data.ModerationRepository.GrantResult
import com.joecode.fragrancevault.data.PendingSubmission
import com.joecode.fragrancevault.ui.submit.FragranceFormState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

class AdminViewModel(
    private val uid: String,
    private val moderation: ModerationRepository,
    private val catalog: CatalogRepository,
) : ViewModel() {
    var importing by mutableStateOf(false)
        private set

    var me by mutableStateOf<AdminEntry?>(null)
        private set
    var checked by mutableStateOf(false)
        private set
    var pending by mutableStateOf<List<PendingSubmission>?>(null)
        private set
    var admins by mutableStateOf<List<AdminEntry>>(emptyList())
        private set
    var failed by mutableStateOf(false)
        private set
    var bot by mutableStateOf<BotStatus?>(null)
        private set

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    fun refresh() = viewModelScope.launch {
        failed = false
        try {
            me = moderation.adminRecord(uid)
            checked = true
            if (me != null) {
                pending = moderation.pending()
                bot = runCatching { moderation.botStatus() }.getOrNull()
                if (me?.superAdmin == true) {
                    admins = moderation.admins()
                    runCatching { moderation.closeOwnerClaim(uid) }
                }
            }
        } catch (e: Exception) {
            checked = true
            failed = true
        }
    }

    fun grant(email: String) = viewModelScope.launch {
        if (email.isBlank()) return@launch
        try {
            val message = when (val r = moderation.grantAdmin(email, uid)) {
                is GrantResult.Granted -> "${r.email} is now an admin."
                GrantResult.AlreadyAdmin -> "That person is already an admin."
                GrantResult.NoSuchUser -> "No account uses that email. They need to sign in once with email or Google first."
            }
            _messages.emit(message)
            admins = moderation.admins()
        } catch (e: Exception) {
            _messages.emit("Couldn't grant admin access.")
        }
    }

    /** Adds the bundled starter catalogue, skipping fragrances that already exist. */
    fun importStarter(json: String) = viewModelScope.launch {
        if (importing) return@launch
        importing = true
        try {
            val added = moderation.importCatalogue(parseStarterCatalogue(json), catalog.load(force = true))
            catalog.load(force = true)
            _messages.emit(if (added == 0) "The catalogue already has every starter fragrance." else "Added $added fragrances to the catalogue.")
        } catch (e: Exception) {
            _messages.emit("Couldn't import the starter catalogue. Check your connection and try again.")
        } finally {
            importing = false
        }
    }

    fun revoke(entry: AdminEntry) = viewModelScope.launch {
        if (entry.superAdmin) {
            _messages.emit("Super admins can't be removed here.")
            return@launch
        }
        try {
            moderation.revokeAdmin(entry.uid)
            admins = moderation.admins()
            _messages.emit("Removed admin access for ${entry.email ?: "that account"}.")
        } catch (e: Exception) {
            _messages.emit("Couldn't remove admin access.")
        }
    }
}

class ReviewViewModel(
    private val uid: String,
    private val docId: String,
    private val moderation: ModerationRepository,
    private val catalog: CatalogRepository,
) : ViewModel() {
    var submission by mutableStateOf<PendingSubmission?>(null)
        private set
    var form by mutableStateOf<FragranceFormState?>(null)
        private set
    var missing by mutableStateOf(false)
        private set
    var busy by mutableStateOf(false)
        private set

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 2)
    val messages = _messages.asSharedFlow()
    private val _done = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val done = _done.asSharedFlow()

    init {
        viewModelScope.launch {
            try {
                val found = moderation.pending().firstOrNull { it.docId == docId }
                submission = found
                form = found?.let { FragranceFormState(it.fragrance) }
                missing = found == null
            } catch (e: Exception) {
                missing = true
            }
        }
    }

    fun approve() {
        val s = submission ?: return
        val f = form ?: return
        f.showErrors = true
        if (f.errors().isNotEmpty() || busy) return
        busy = true
        viewModelScope.launch {
            try {
                moderation.approve(s, f.toFragrance(), uid)
                catalog.load(force = true)
                _done.emit("Published ${f.name}.")
            } catch (e: Exception) {
                _messages.emit("Couldn't approve. Check your connection and admin access.")
            } finally {
                busy = false
            }
        }
    }

    fun reject(reason: String) {
        val s = submission ?: return
        if (busy) return
        busy = true
        viewModelScope.launch {
            try {
                moderation.reject(s, reason.trim().ifEmpty { "No reason given" }, uid)
                _done.emit("Rejected ${s.fragrance.name}.")
            } catch (e: Exception) {
                _messages.emit("Couldn't reject. Check your connection and admin access.")
            } finally {
                busy = false
            }
        }
    }
}
