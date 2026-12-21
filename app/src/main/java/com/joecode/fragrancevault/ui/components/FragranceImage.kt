package com.joecode.fragrancevault.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.joecode.fragrancevault.R
import com.joecode.fragrancevault.ui.theme.VaultColors

/**
 * Bottle image with a fallback. The original app rewrote every Fragella
 * ".jpg" URL to ".webp", which is one suspect for the 403 errors; here the
 * stored URL is tried first and the other extension only if that fails.
 */
@Composable
fun FragranceImage(url: String?, modifier: Modifier = Modifier, contentDescription: String? = null) {
    val candidates = remember(url) { imageCandidates(url) }
    var attempt by remember(url) { mutableIntStateOf(0) }
    Box(modifier, contentAlignment = Alignment.Center) {
        if (attempt >= candidates.size) {
            Placeholder()
        } else {
            SubcomposeAsyncImage(
                model = candidates[attempt],
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
                loading = { Placeholder() },
                error = { Placeholder() },
                onError = { attempt++ },
            )
        }
    }
}

@Composable
private fun Placeholder() {
    Image(
        painter = painterResource(R.drawable.ic_bottle),
        contentDescription = null,
        colorFilter = ColorFilter.tint(VaultColors.Outline),
        modifier = Modifier.fillMaxSize().padding(12.dp),
    )
}

internal fun imageCandidates(url: String?): List<String> {
    if (url.isNullOrBlank()) return emptyList()
    return when {
        url.endsWith(".jpg") -> listOf(url, url.removeSuffix(".jpg") + ".webp")
        url.endsWith(".webp") -> listOf(url, url.removeSuffix(".webp") + ".jpg")
        else -> listOf(url)
    }
}
