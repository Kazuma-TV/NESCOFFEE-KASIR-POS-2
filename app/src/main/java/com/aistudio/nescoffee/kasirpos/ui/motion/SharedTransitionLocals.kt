package com.aistudio.nescoffee.kasirpos.ui.motion

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import com.aistudio.nescoffee.kasirpos.data.settings.MotionLevel

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

val LocalNavAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * Container transform terhubung berbasis SharedTransitionLayout global.
 * Aktif hanya ketika scope tersedia dan mode gerak efektif adalah PENUH.
 * Dilarang memasang RenderEffect pada node yang memakai modifier ini agar teks & ikon tetap tajam.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedContainerBounds(
    key: String,
    animatedVisibilityScope: AnimatedVisibilityScope? = LocalNavAnimatedVisibilityScope.current,
    enabled: Boolean = true
): Modifier {
    val sharedScope = LocalSharedTransitionScope.current
    val motion = rememberEffectiveMotionLevel()
    if (!enabled || key.isBlank() || sharedScope == null || animatedVisibilityScope == null || motion != MotionLevel.PENUH) {
        return this
    }
    return with(sharedScope) {
        this@sharedContainerBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = { _, _ ->
                AppMotionEngine.spatialSpring(dampingRatio = 0.86f, stiffness = 360f)
            },
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds()
        )
    }
}
