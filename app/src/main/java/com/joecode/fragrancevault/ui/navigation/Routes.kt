package com.joecode.fragrancevault.ui.navigation

import kotlinx.serialization.Serializable

@Serializable data object LoginRoute
@Serializable data object EmailAuthRoute
@Serializable data object MainRoute

// Bottom navigation tabs
@Serializable data object HomeTab
@Serializable data object SearchTab
@Serializable data object CollectionTab
@Serializable data object CommunityTab
@Serializable data object ProfileTab
