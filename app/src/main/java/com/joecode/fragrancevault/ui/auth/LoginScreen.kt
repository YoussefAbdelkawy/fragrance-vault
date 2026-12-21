package com.joecode.fragrancevault.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.joecode.fragrancevault.R
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(viewModel: AuthViewModel, onEmailSignIn: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_bottle),
            contentDescription = null,
            modifier = Modifier.size(64.dp),
        )
        Spacer(Modifier.height(24.dp))
        Text("Fragrance Vault", style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(8.dp))
        Text(
            "Your collection, wishlist and scent profile in one place.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(48.dp))

        Button(
            onClick = {
                scope.launch {
                    when (val result = requestGoogleIdToken(context)) {
                        is GoogleSignInResult.Success -> viewModel.signInWithGoogle(result.idToken)
                        is GoogleSignInResult.Failed -> viewModel.showError(result.message)
                        GoogleSignInResult.Cancelled -> Unit
                    }
                }
            },
            enabled = !viewModel.busy,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text("Continue with Google") }

        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = onEmailSignIn,
            enabled = !viewModel.busy,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text("Continue with email") }

        Spacer(Modifier.height(12.dp))
        TextButton(onClick = viewModel::signInAsGuest, enabled = !viewModel.busy) {
            Text("Browse as a guest")
        }

        viewModel.error?.let {
            Spacer(Modifier.height(16.dp))
            Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
        }
    }
}
