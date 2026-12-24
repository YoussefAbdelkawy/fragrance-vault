package com.joecode.fragrancevault.data

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await

/**
 * The shared fragrance catalogue. It is loaded once per app session and kept
 * in memory, instead of being downloaded again on every screen visit.
 */
class CatalogRepository(
    private val db: FirebaseFirestore,
    private val bundled: () -> List<Fragrance> = { emptyList() },
) {

    private val _catalogue = MutableStateFlow<List<Fragrance>?>(null)
    val catalogue: StateFlow<List<Fragrance>?> = _catalogue.asStateFlow()
    private val mutex = Mutex()

    suspend fun load(force: Boolean = false): List<Fragrance> = mutex.withLock {
        _catalogue.value?.takeIf { !force }?.let { return it }
        // The bundled starter catalogue is always available, so the app has
        // fragrances on first open, offline, or before the database is filled.
        val remote = runCatching {
            db.collection("fragrances").get().await().documents
                .map { it.data.orEmpty().toFragrance(it.id) }
                .filter { it.name.isNotBlank() }
        }
        val local = runCatching(bundled).getOrDefault(emptyList())
        if (remote.isFailure && local.isEmpty()) throw remote.exceptionOrNull()!!
        val list = mergeCatalogues(remote.getOrDefault(emptyList()), local)
        _catalogue.value = list
        list
    }

    fun byId(id: String): Fragrance? = _catalogue.value?.firstOrNull { it.id == id }
}

/** Database entries win; bundled entries fill in anything the database lacks. */
fun mergeCatalogues(remote: List<Fragrance>, bundled: List<Fragrance>): List<Fragrance> {
    val known = remote.map { it.dedupeKey }.toHashSet()
    return (remote + bundled.filter { it.dedupeKey !in known })
        .sortedWith(compareBy({ it.brand.lowercase() }, { it.name.lowercase() }))
}
