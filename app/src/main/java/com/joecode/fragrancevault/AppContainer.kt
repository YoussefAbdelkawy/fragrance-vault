package com.joecode.fragrancevault

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.joecode.fragrancevault.data.AuthRepository
import com.joecode.fragrancevault.data.BarcodeRepository
import com.joecode.fragrancevault.data.CatalogRepository
import com.joecode.fragrancevault.data.CommunityRepository
import com.joecode.fragrancevault.data.LibraryRepository
import com.joecode.fragrancevault.data.ModerationRepository
import com.joecode.fragrancevault.data.WearRepository

/** Creates the app's single instances of each repository. */
class AppContainer {
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val db by lazy { FirebaseFirestore.getInstance() }

    val authRepository by lazy { AuthRepository(auth, db) }
    val catalogRepository by lazy { CatalogRepository(db) }
    val libraryRepository by lazy { LibraryRepository(db) }
    val moderationRepository by lazy { ModerationRepository(db) }
    val barcodeRepository by lazy { BarcodeRepository(db) }
    val wearRepository by lazy { WearRepository(db) }
    val communityRepository by lazy { CommunityRepository(db) }
}
