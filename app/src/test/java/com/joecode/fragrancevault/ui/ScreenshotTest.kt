package com.joecode.fragrancevault.ui

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.joecode.fragrancevault.data.AppUser
import com.joecode.fragrancevault.data.BottleType
import com.joecode.fragrancevault.data.Fragrance
import com.joecode.fragrancevault.data.NotePyramid
import com.joecode.fragrancevault.data.Priority
import com.joecode.fragrancevault.data.RankedValue
import com.joecode.fragrancevault.data.SavedFragrance
import com.joecode.fragrancevault.data.Wear
import com.joecode.fragrancevault.data.computeBadges
import com.joecode.fragrancevault.data.passportCountries
import com.joecode.fragrancevault.data.suggestForToday
import com.joecode.fragrancevault.data.summarizeWears
import com.joecode.fragrancevault.ui.collection.ListState
import com.joecode.fragrancevault.ui.collection.ShelfTab
import com.joecode.fragrancevault.ui.collection.StatsTab
import com.joecode.fragrancevault.ui.collection.WishlistTab
import com.joecode.fragrancevault.ui.components.loadWorldMap
import com.joecode.fragrancevault.ui.detail.DetailContent
import com.joecode.fragrancevault.ui.detail.DetailSource
import com.joecode.fragrancevault.ui.detail.DetailState
import com.joecode.fragrancevault.ui.home.HomeContent
import com.joecode.fragrancevault.ui.home.HomeState
import com.joecode.fragrancevault.ui.profile.ProfileContent
import com.joecode.fragrancevault.ui.profile.ProfileState
import com.joecode.fragrancevault.ui.theme.FragranceVaultTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Renders the main screens with sample data on the JVM. CI records the images
 * and uploads them as the "screenshots" artifact, so every UI change can be
 * reviewed without a device. See docs/DESIGN.md.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = Application::class, qualifiers = "w412dp-h1600dp-xxhdpi")
class ScreenshotTest {

    private fun shot(name: String, content: @Composable () -> Unit) {
        captureRoboImage(
            filePath = "build/outputs/roborazzi/$name.png",
            roborazziOptions = RoborazziOptions(recordOptions = RoborazziOptions.RecordOptions(resizeScale = 0.5)),
        ) {
            FragranceVaultTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.fillMaxSize()) { content() }
                }
            }
        }
    }

    @Test
    fun home() = shot("home") {
        HomeContent(
            user = user,
            state = homeState(),
            onPick = {}, onWearSuggestion = {}, onCompliment = {}, onOpenSaved = {}, onOpenWearLog = {}, onAddToShelf = {},
            now = LocalTime.of(9, 0),
        )
    }

    @Test
    fun homeLoggedToday() = shot("home_logged_today") {
        val wears = listOf(wear(shelf[1], 0, compliments = 2)) + sampleWears
        HomeContent(
            user = user,
            state = homeState(wears),
            onPick = {}, onWearSuggestion = {}, onCompliment = {}, onOpenSaved = {}, onOpenWearLog = {}, onAddToShelf = {},
            now = LocalTime.of(19, 0),
        )
    }

    @Test
    fun homeEmpty() = shot("home_empty") {
        HomeContent(
            user = guest,
            state = HomeState(loading = false),
            onPick = {}, onWearSuggestion = {}, onCompliment = {}, onOpenSaved = {}, onOpenWearLog = {}, onAddToShelf = {},
            now = LocalTime.of(15, 0),
        )
    }

    @Test
    fun profile() {
        loadWorldMap(RuntimeEnvironment.getApplication())
        shot("profile") {
            ProfileContent(user = user, state = profileState(), isAdmin = true, onCreateAccount = {}, onOpenAdmin = {}, onSignOut = {})
        }
    }

    @Test
    fun profileGuest() {
        loadWorldMap(RuntimeEnvironment.getApplication())
        shot("profile_guest") {
            ProfileContent(user = guest, state = ProfileState(loading = false, badges = computeBadges(emptyList(), emptyList())), isAdmin = false, onCreateAccount = {}, onOpenAdmin = {}, onSignOut = {})
        }
    }

    @Test
    fun detail() {
        loadWorldMap(RuntimeEnvironment.getApplication())
        shot("detail") {
            DetailContent(
                state = DetailState.Ready(fragrance = catalogue[2], saved = null, onShelf = false, onWishlist = false),
                source = DetailSource.Catalogue, onAddShelf = {}, onAddWishlist = {}, onRemove = {}, animate = false,
            )
        }
    }

    @Test
    fun detailOnShelf() {
        loadWorldMap(RuntimeEnvironment.getApplication())
        shot("detail_on_shelf") {
            DetailContent(
                state = DetailState.Ready(fragrance = catalogue[0], saved = shelf[0], onShelf = true, onWishlist = false),
                source = DetailSource.Shelf, onAddShelf = {}, onAddWishlist = {}, onRemove = {}, animate = false,
            )
        }
    }

    @Test
    fun shelf() = shot("shelf") {
        ShelfTab(state = ListState.Ready(shelf), onOpen = {}, onRemove = {}, onAdd = {})
    }

    @Test
    fun shelfEmpty() = shot("shelf_empty") {
        ShelfTab(state = ListState.Ready(emptyList()), onOpen = {}, onRemove = {}, onAdd = {})
    }

    @Test
    fun wishlist() = shot("wishlist") {
        WishlistTab(state = ListState.Ready(wishlist), shelf = shelf, onOpen = {}, onMoveToShelf = {}, onRemove = {}, onUpdate = { _, _, _ -> }, onAdd = {})
    }

    @Test
    fun stats() = shot("stats") {
        StatsTab(state = ListState.Ready(shelf))
    }

    private companion object {
        val today: LocalDate = LocalDate.now()
        val user = AppUser(uid = "u1", email = "youssef@example.com", displayName = "Youssef Abdelkawy", isGuest = false)
        val guest = AppUser(uid = "g1", email = null, displayName = null, isGuest = true)

        fun fragrance(
            name: String, brand: String, country: String, price: Double, accords: List<String>,
            season: String, gender: String = "for men", longevity: String = "long lasting", sillage: String = "moderate",
        ) = Fragrance(
            id = name.lowercase().replace(' ', '_'), name = name, brand = brand, country = country, price = price,
            gender = gender, oilType = "Eau de Parfum", longevity = longevity, sillage = sillage, year = "2015",
            mainAccords = accords,
            notes = NotePyramid(top = listOf("Bergamot", "Pink pepper"), middle = listOf("Iris", "Lavender"), base = listOf("Vetiver", "Ambroxan")),
            seasonRanking = listOf(RankedValue(season, 0.9), RankedValue("Spring", 0.4)),
            blindBuyScore = 7.5,
        )

        val catalogue = listOf(
            fragrance("Aventus", "Creed", "France", 445.0, listOf("fruity", "woody", "smoky"), "Summer"),
            fragrance("Bleu de Chanel", "Chanel", "France", 165.0, listOf("citrus", "woody", "aromatic"), "Fall"),
            fragrance("Interlude Man", "Amouage", "Oman", 380.0, listOf("smoky", "amber", "spicy"), "Winter", sillage = "enormous"),
            fragrance("Oud Wood", "Tom Ford", "USA", 295.0, listOf("oud", "woody", "warm spicy"), "Winter"),
            fragrance("Terre d'Hermes", "Hermes", "France", 140.0, listOf("citrus", "woody", "earthy"), "Spring"),
            fragrance("Baccarat Rouge 540", "Maison Francis Kurkdjian", "France", 325.0, listOf("amber", "woody", "sweet"), "Fall", gender = "unisex"),
            fragrance("Tobacco Vanille", "Tom Ford", "USA", 295.0, listOf("tobacco", "vanilla", "sweet"), "Winter", gender = "unisex"),
            fragrance("Wonderwood", "Comme des Garcons", "Japan", 150.0, listOf("woody", "aromatic"), "Fall", gender = "unisex"),
        )

        val shelf = catalogue.take(6).mapIndexed { i, f ->
            SavedFragrance(docId = "s$i", fragrance = f, type = if (i == 2) BottleType.Decant else BottleType.FullBottle, addedAt = 1_700_000_000_000L - i * 86_400_000L)
        }
        val wishlist = catalogue.drop(5).mapIndexed { i, f ->
            SavedFragrance(
                docId = "w$i", fragrance = f, type = BottleType.FullBottle, addedAt = 0L,
                priority = Priority.entries[i % 3], personalNote = if (i == 0) "Try at the airport duty free" else null,
            )
        }

        fun wear(item: SavedFragrance, daysAgo: Long, compliments: Int = 0) = Wear(
            id = "${item.docId}-$daysAgo", shelfDocId = item.docId, name = item.fragrance.name, brand = item.fragrance.brand,
            imageUrl = null,
            wornAt = today.minusDays(daysAgo).atTime(10, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            compliments = compliments, note = if (daysAgo == 2L) "Office, rainy day" else null,
        )

        val sampleWears = listOf(
            wear(shelf[0], 1, 3), wear(shelf[1], 2), wear(shelf[3], 3, 1), wear(shelf[0], 4, 2), wear(shelf[4], 5), wear(shelf[0], 8),
        )

        fun homeState(wears: List<Wear> = sampleWears) = HomeState(
            loading = false,
            shelf = shelf,
            wears = wears,
            today = wears.filter { it.date == today },
            suggestion = if (wears.none { it.date == today }) suggestForToday(shelf, wears, today) else null,
            summary = summarizeWears(wears, today),
            recentlyAdded = shelf.take(5),
        )

        fun profileState() = ProfileState(
            loading = false,
            bottles = shelf.size,
            wishlist = wishlist.size,
            collectionValue = shelf.sumOf { it.fragrance.price ?: 0.0 },
            wears = sampleWears.size,
            countries = passportCountries(shelf),
            badges = computeBadges(shelf, sampleWears),
        )
    }
}
