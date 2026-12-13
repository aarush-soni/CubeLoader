package com.cubeloader.app

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.math.sin
import kotlin.random.Random

private class Flake(
    val x: Float,
    val y: Float,
    val radius: Float,
    val speed: Float,
    val phase: Float
)

/** Slowly falling snow-like particles. Drawn behind the whole app. */
@Composable
fun Snowfield(modifier: Modifier = Modifier, count: Int = 55) {
    val flakes = remember {
        List(count) {
            Flake(
                x = Random.nextFloat(),
                y = Random.nextFloat(),
                radius = 0.8f + Random.nextFloat() * 1.8f,
                speed = 0.015f + Random.nextFloat() * 0.035f,
                phase = Random.nextFloat() * 6.28f
            )
        }
    }
    var time by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            time += (now - last) / 1_000_000_000f
            last = now
        }
    }

    Canvas(modifier) {
        val t = time
        for (f in flakes) {
            val y = ((f.y + t * f.speed) % 1f) * size.height
            val drift = sin(t * 0.5f + f.phase) * 0.012f
            val x = (((f.x + drift) % 1f) + 1f) % 1f * size.width
            drawCircle(
                color = Color.White.copy(alpha = 0.35f + f.radius * 0.12f),
                radius = f.radius * density,
                center = Offset(x, y)
            )
        }
    }
}
