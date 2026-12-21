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
import com.joecode.fragrancevault.ui.placeholder.ComingSoonScreen
import com.joecode.fragrancevault.ui.profile.ProfileScreen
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

    Scaffold(
        // Each screen handles its own status bar inset; this padding is only the bottom bar.
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            NavigationBar {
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
            startDestination = CollectionTab,
            modifier = Modifier.padding(padding),
        ) {
            composable<HomeTab> { ComingSoonScreen("Home") }
            composable<SearchTab> { ComingSoonScreen("Search") }
            composable<CollectionTab> { ComingSoonScreen("Collection") }
            composable<CommunityTab> { ComingSoonScreen("Community") }
            composable<ProfileTab> { ProfileScreen(user = user) }
        }
    }
}
