package be.niels.billen.whistscore.feature.roundinput

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.navigation3.scene.Scene

// Linear easing: the default fast-out easing slides the outgoing screen off-screen before the midpoint.
fun <T : Any> slideTransition(scale: Int): AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform =
    {
        slideInHorizontally(
            initialOffsetX = { it * scale },
            animationSpec = tween(durationMillis = ANIMATION_DURATION, easing = LinearEasing),
        ) togetherWith
            slideOutHorizontally(
                targetOffsetX = { -it * scale },
                animationSpec = tween(durationMillis = ANIMATION_DURATION, easing = LinearEasing),
            )
    }

internal const val ANIMATION_DURATION = 250
