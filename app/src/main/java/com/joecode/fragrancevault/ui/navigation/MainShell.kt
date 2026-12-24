package com.joecode.fragrancevault.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.joecode.fragrancevault.data.AppUser
import androidx.navigation.toRoute
import com.joecode.fragrancevault.ui.add.AddScreen
import com.joecode.fragrancevault.ui.add.AddViewModel
import com.joecode.fragrancevault.ui.appViewModel
import com.joecode.fragrancevault.ui.collection.AddTarget
import com.joecode.fragrancevault.ui.home.HomeScreen
import com.joecode.fragrancevault.ui.home.HomeViewModel
import com.joecode.fragrancevault.ui.home.WearLogScreen
import com.joecode.fragrancevault.ui.collection.CollectionScreen
import com.joecode.fragrancevault.ui.collection.CollectionViewModel
import com.joecode.fragrancevault.ui.detail.DetailScreen
import com.joecode.fragrancevault.ui.detail.DetailSource
import com.joecode.fragrancevault.ui.detail.DetailViewModel
import com.joecode.fragrancevault.ui.community.CommunityScreen
import com.joecode.fragrancevault.ui.community.CommunityViewModel
import android.widget.Toast
import com.joecode.fragrancevault.ui.admin.AdminScreen
import com.joecode.fragrancevault.ui.admin.AdminViewModel
import com.joecode.fragrancevault.ui.admin.ReviewScreen
import com.joecode.fragrancevault.ui.admin.ReviewViewModel
import com.joecode.fragrancevault.ui.submit.SubmitScreen
import com.joecode.fragrancevault.ui.submit.SubmitViewModel
import com.joecode.fragrancevault.ui.search.CompareScreen
import com.joecode.fragrancevault.ui.search.SearchScreen
import com.joecode.fragrancevault.ui.search.SearchViewModel
import androidx.compose.ui.platform.LocalContext
import com.joecode.fragrancevault.FragranceVaultApp
import com.joecode.fragrancevault.ui.profile.ProfileScreen
import com.joecode.fragrancevault.ui.profile.ProfileViewModel
import kotlin.reflect.KClass

private data class Tab(
    val route: Any,
    val routeClass: KClass<*>,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)

private val tabs = listOf(
    Tab(HomeTab, HomeTab::class, "Home", Icons.Outlined.Home, Icons.Filled.Home),
    Tab(SearchTab, SearchTab::class, "Search", Icons.Outlined.Search, Icons.Filled.Search),
    Tab(CollectionTab, CollectionTab::class, "Collection", Icons.Outlined.Inventory2, Icons.Filled.Inventory2),
    Tab(CommunityTab, CommunityTab::class, "Community", Icons.Outlined.Groups, Icons.Filled.Groups),
    Tab(ProfileTab, ProfileTab::class, "Profile", Icons.Outlined.Person, Icons.Filled.Person),
)

@Composable
fun MainShell(user: AppUser) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val destination = backStack?.destination

    val onTab = tabs.any { tab -> destination?.hasRoute(tab.routeClass) == true }

    Scaffold(
        // Each screen handles its own status bar inset; this padding is only the bottom bar.
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (onTab) NavigationBar {
                tabs.forEach { tab ->
                    val selected = destination?.hierarchy?.any { it.hasRoute(tab.routeClass) } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            nav.navigate(tab.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = null) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = HomeTab,
            modifier = Modifier.padding(padding),
        ) {
            composable<HomeTab> {
                val vm = appViewModel(key = "home-${user.uid}") {
                    HomeViewModel(user.uid, it.libraryRepository, it.wearRepository)
                }
                HomeScreen(
                    user = user,
                    viewModel = vm,
                    onOpenSaved = { nav.navigate(DetailRoute(DetailSource.Shelf.name, it.docId)) },
                    onOpenWearLog = { nav.navigate(WearLogRoute) },
                    onAddToShelf = { nav.navigate(AddRoute(AddTarget.Shelf.name)) },
                )
            }
            composable<SearchTab> {
                val vm = appViewModel(key = "search-${user.uid}") {
                    SearchViewModel(user.uid, it.catalogRepository, it.libraryRepository)
                }
                SearchScreen(
                    viewModel = vm,
                    onOpen = { nav.navigate(DetailRoute(DetailSource.Catalogue.name, it.id)) },
                    onCompare = { a, b -> nav.navigate(CompareRoute(a.id, b.id)) },
                )
            }
            composable<CollectionTab> {
                val vm = appViewModel(key = "collection-${user.uid}") {
                    CollectionViewModel(user.uid, it.libraryRepository)
                }
                CollectionScreen(
                    viewModel = vm,
                    onOpenSaved = { item, fromWishlist ->
                        val source = if (fromWishlist) DetailSource.Wishlist else DetailSource.Shelf
                        nav.navigate(DetailRoute(source.name, item.docId))
                    },
                    onAdd = { target -> nav.navigate(AddRoute(target.name)) },
                )
            }
            composable<CommunityTab> {
                val vm = appViewModel(key = "community-${user.uid}-${user.isGuest}") {
                    CommunityViewModel(user, it.communityRepository)
                }
                CommunityScreen(viewModel = vm)
            }
            composable<ProfileTab> {
                val vm = appViewModel(key = "profile-${user.uid}-${user.isGuest}") {
                    ProfileViewModel(user, it.authRepository, it.libraryRepository, it.wearRepository, it.moderationRepository)
                }
                ProfileScreen(user = user, viewModel = vm, onOpenAdmin = { nav.navigate(AdminRoute) })
            }

            composable<WearLogRoute> {
                val vm = appViewModel(key = "wearlog-${user.uid}") {
                    HomeViewModel(user.uid, it.libraryRepository, it.wearRepository)
                }
                WearLogScreen(viewModel = vm, onBack = { nav.popBackStack() })
            }

            composable<DetailRoute> { entry ->
                val route = entry.toRoute<DetailRoute>()
                val source = DetailSource.valueOf(route.source)
                val vm = appViewModel(key = "detail-${route.source}-${route.id}") {
                    DetailViewModel(user.uid, source, route.id, it.catalogRepository, it.libraryRepository, it.moderationRepository, canSuggest = !user.isGuest)
                }
                DetailScreen(viewModel = vm, source = source, onBack = { nav.popBackStack() })
            }
            composable<CompareRoute> { entry ->
                val route = entry.toRoute<CompareRoute>()
                val container = (LocalContext.current.applicationContext as FragranceVaultApp).container
                CompareScreen(container.catalogRepository, route.leftId, route.rightId, onBack = { nav.popBackStack() })
            }
            composable<AddRoute> { entry ->
                val target = AddTarget.valueOf(entry.toRoute<AddRoute>().target)
                val vm = appViewModel(key = "add-${target.name}") {
                    AddViewModel(user.uid, target, it.catalogRepository, it.libraryRepository, it.barcodeRepository)
                }
                AddScreen(
                    viewModel = vm,
                    onBack = { nav.popBackStack() },
                    onSubmitNew = { name -> nav.navigate(SubmitRoute(target.name, name)) },
                )
            }
            composable<SubmitRoute> { entry ->
                val route = entry.toRoute<SubmitRoute>()
                val context = LocalContext.current
                val vm = appViewModel(key = "submit-${route.target}") {
                    SubmitViewModel(user.uid, AddTarget.valueOf(route.target), route.prefill, it.moderationRepository, it.libraryRepository)
                }
                SubmitScreen(
                    viewModel = vm,
                    onDone = { message ->
                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                        nav.popBackStack()
                    },
                    onBack = { nav.popBackStack() },
                )
            }
            composable<AdminRoute> {
                val vm = appViewModel(key = "admin-${user.uid}") { AdminViewModel(user.uid, it.moderationRepository, it.catalogRepository) }
                LaunchedEffect(Unit) { vm.refresh() }
                AdminScreen(viewModel = vm, onReview = { nav.navigate(ReviewRoute(it.docId)) }, onBack = { nav.popBackStack() })
            }
            composable<ReviewRoute> { entry ->
                val docId = entry.toRoute<ReviewRoute>().docId
                val context = LocalContext.current
                val vm = appViewModel(key = "review-$docId") {
                    ReviewViewModel(user.uid, docId, it.moderationRepository, it.catalogRepository)
                }
                ReviewScreen(
                    viewModel = vm,
                    onDone = { message ->
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                        nav.popBackStack()
                    },
                    onBack = { nav.popBackStack() },
                )
            }
        }
    }
}
