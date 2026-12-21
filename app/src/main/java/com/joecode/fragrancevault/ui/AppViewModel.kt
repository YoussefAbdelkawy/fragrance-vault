package com.joecode.fragrancevault.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.joecode.fragrancevault.AppContainer
import com.joecode.fragrancevault.FragranceVaultApp

/** Creates a screen's ViewModel with access to the app's repositories. */
@Composable
inline fun <reified VM : ViewModel> appViewModel(
    key: String? = null,
    crossinline create: (AppContainer) -> VM,
): VM {
    val container = (LocalContext.current.applicationContext as FragranceVaultApp).container
    return viewModel(key = key) { create(container) }
}
