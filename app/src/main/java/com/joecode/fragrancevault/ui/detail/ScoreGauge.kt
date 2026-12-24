package com.joecode.fragrancevault.ui.detail

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.tween
import com.joecode.fragrancevault.data.Fragrance
import com.joecode.fragrancevault.data.scoreLabel
import com.joecode.fragrancevault.data.vaultScore
import com.joecode.fragrancevault.ui.components.FragranceImage
import com.joecode.fragrancevault.ui.theme.Motion
import java.util.Locale

/**
 * The fragrance hero: the bottle in the middle with a semicircle gauge arched
 * over it that fills with the Vault score out of 10.
 */
@Composable
fun ScoreHero(f: Fragrance, modifier: Modifier = Modifier, animate: Boolean = true) {
    val score = vaultScore(f)
    val target = ((score ?: 0.0) / 10.0).toFloat()
    val progress = remember(f.id) { Animatable(if (animate) 0f else target) }
    LaunchedEffect(f.id, target) { if (animate) progress.animateTo(target, tween(Motion.LONG * 2, easing = Motion.Emphasized)) }

    val track = MaterialTheme.colorScheme.surfaceVariant
    val fill = MaterialTheme.colorScheme.primary
    val description = score?.let { "Vault score ${fmt(it)} out of 10" } ?: "No score yet"

    BoxWithConstraints(modifier.fillMaxWidth().semantics { contentDescription = description }, contentAlignment = Alignment.TopCenter) {
        val diameter = minOf(maxWidth, 360.dp)
        Box(Modifier.size(width = diameter, height = diameter / 2 + 120.dp)) {
            Canvas(Modifier.size(diameter)) {
                val stroke = 10.dp.toPx()
                val inset = stroke / 2 + 4.dp.toPx()
                val arcSize = Size(size.width - inset * 2, size.width - inset * 2)
                val topLeft = Offset(inset, inset)
                drawArc(track, 180f, 180f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                if (progress.value > 0f) {
                    drawArc(fill, 180f, 180f * progress.value, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                }
                // Tick marks at every whole point.
                val r = arcSize.width / 2
                val c = Offset(size.width / 2, inset + r)
                for (i in 0..10) {
                    val a = Math.toRadians(180.0 + i * 18.0)
                    val outer = r - stroke
                    val inner = outer - if (i % 5 == 0) 10.dp.toPx() else 5.dp.toPx()
                    drawLine(
                        track,
                        Offset(c.x + (inner * Math.cos(a)).toFloat(), c.y + (inner * Math.sin(a)).toFloat()),
                        Offset(c.x + (outer * Math.cos(a)).toFloat(), c.y + (outer * Math.sin(a)).toFloat()),
                        strokeWidth = 2.dp.toPx(),
                    )
                }
            }
            Column(Modifier.fillMaxWidth().padding(top = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    score?.let { fmt(progress.value * 10.0) } ?: "-",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    score?.let { "${scoreLabel(it)} · out of 10" } ?: "Not enough data to score",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FragranceImage(
                f.imageUrl,
                Modifier.align(Alignment.BottomCenter).size(width = diameter * 0.5f, height = diameter / 2 + 20.dp),
                contentDescription = f.name,
            )
        }
    }
}

private fun fmt(v: Double) = String.format(Locale.US, "%.1f", v)
