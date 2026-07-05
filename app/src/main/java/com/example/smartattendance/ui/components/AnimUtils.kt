package com.example.smartattendance.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Wrap any composable to give it a staggered fade + slide-up entrance.
 * Pass the item's index; each subsequent item starts slightly later.
 */
@Composable
fun Modifier.staggeredEntrance(index: Int, baseDelayMs: Int = 40): Modifier {
    val alpha = remember { Animatable(0f) }
    val offsetY = remember { Animatable(24f) }

    LaunchedEffect(index) {
        delay((index * baseDelayMs).toLong().coerceAtMost(400))
        launch { alpha.animateTo(1f, tween(320, easing = EaseOutCubic)) }
        launch { offsetY.animateTo(0f, tween(380, easing = EaseOutCubic)) }
    }

    return this
        .graphicsLayer { translationY = offsetY.value }
        .alpha(alpha.value)
}
