package com.joecode.fragrancevault

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.joecode.fragrancevault.ui.navigation.AppRoot
import com.joecode.fragrancevault.ui.theme.FragranceVaultTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            FragranceVaultTheme {
                AppRoot()
            }
        }
    }
}
