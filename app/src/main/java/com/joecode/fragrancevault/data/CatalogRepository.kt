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
class CatalogRepository(private val db: FirebaseFirestore) {

    private val _catalogue = MutableStateFlow<List<Fragrance>?>(null)
    val catalogue: StateFlow<List<Fragrance>?> = _catalogue.asStateFlow()
    private val mutex = Mutex()

    suspend fun load(force: Boolean = false): List<Fragrance> = mutex.withLock {
        _catalogue.value?.takeIf { !force }?.let { return it }
        val docs = db.collection("fragrances").get().await()
        val list = docs.documents
            .map { it.data.orEmpty().toFragrance(it.id) }
            .filter { it.name.isNotBlank() }
            .sortedWith(compareBy({ it.brand.lowercase() }, { it.name.lowercase() }))
        _catalogue.value = list
        list
    }

    fun byId(id: String): Fragrance? = _catalogue.value?.firstOrNull { it.id == id }
}
