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

// Screens opened from the tabs
@Serializable data class DetailRoute(val source: String, val id: String)
@Serializable data class AddRoute(val target: String)
@Serializable data class CompareRoute(val leftId: String, val rightId: String)
@Serializable data class SubmitRoute(val target: String, val prefill: String)
@Serializable data object AdminRoute
@Serializable data object WearLogRoute
@Serializable data class ReviewRoute(val docId: String)
