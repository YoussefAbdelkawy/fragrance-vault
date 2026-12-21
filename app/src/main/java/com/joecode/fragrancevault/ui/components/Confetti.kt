package com.joecode.fragrancevault.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import com.joecode.fragrancevault.ui.theme.VaultColors
import kotlin.random.Random

private data class Piece(val x: Float, val speed: Float, val drift: Float, val spin: Float, val color: Color, val size: Float)

/** A short burst of falling confetti, shown when a wishlist item reaches the shelf. */
@Composable
fun ConfettiBurst(key: Any, onFinished: () -> Unit) {
    val progress = remember(key) { Animatable(0f) }
    val pieces = remember(key) {
        val colors = listOf(VaultColors.Gold, Color.White, VaultColors.OnGoldContainer, VaultColors.GoldContainer)
        List(80) {
            Piece(
                x = Random.nextFloat(),
                speed = 0.6f + Random.nextFloat() * 0.8f,
                drift = (Random.nextFloat() - 0.5f) * 0.3f,
                spin = Random.nextFloat() * 720f,
                color = colors.random(),
                size = 8f + Random.nextFloat() * 10f,
            )
        }
    }
    LaunchedEffect(key) {
        progress.animateTo(1f, tween(durationMillis = 2200, easing = LinearEasing))
        onFinished()
    }
    Canvas(Modifier.fillMaxSize()) {
        val t = progress.value
        pieces.forEach { p ->
            val y = (t * p.speed * 1.4f - 0.1f) * size.height
            val x = (p.x + p.drift * t) * size.width
            rotate(p.spin * t, pivot = Offset(x, y)) {
                drawRect(
                    color = p.color.copy(alpha = 1f - t * 0.6f),
                    topLeft = Offset(x, y),
                    size = Size(p.size, p.size * 0.5f),
                )
            }
        }
    }
}
