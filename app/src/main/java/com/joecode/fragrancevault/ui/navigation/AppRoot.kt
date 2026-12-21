package com.joecode.fragrancevault.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.joecode.fragrancevault.FragranceVaultApp
import com.joecode.fragrancevault.data.AppUser
import com.joecode.fragrancevault.ui.appViewModel
import com.joecode.fragrancevault.ui.auth.AuthViewModel
import com.joecode.fragrancevault.ui.auth.EmailAuthScreen
import com.joecode.fragrancevault.ui.auth.LoginScreen

/** Shows the sign-in flow when signed out and the main app when signed in. */
@Composable
fun AppRoot() {
    val container = (LocalContext.current.applicationContext as FragranceVaultApp).container
    val authRepository = container.authRepository
    val user by authRepository.userFlow.collectAsState(initial = authRepository.currentUser)

    val signedIn: AppUser? = user
    if (signedIn == null) AuthFlow() else MainShell(user = signedIn)
}

@Composable
private fun AuthFlow() {
    val nav = rememberNavController()
    val viewModel = appViewModel { AuthViewModel(it.authRepository) }
    NavHost(navController = nav, startDestination = LoginRoute) {
        composable<LoginRoute> {
            LoginScreen(viewModel = viewModel, onEmailSignIn = {
                viewModel.clearMessages()
                nav.navigate(EmailAuthRoute)
            })
        }
        composable<EmailAuthRoute> {
            EmailAuthScreen(viewModel = viewModel, onBack = {
                viewModel.clearMessages()
                nav.popBackStack()
            })
        }
    }
}
