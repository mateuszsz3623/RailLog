package pl.raillog.app.core.designsystem

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Easing

object RailLogMotion {
    val snappy: SpringSpec<Float> = spring(dampingRatio = 0.82f, stiffness = 700f)
    val gentle: SpringSpec<Float> = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow)
    val bouncy: SpringSpec<Float> = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)

    const val shortDurationMillis = 150
    const val mediumDurationMillis = 250
    const val longDurationMillis = 400

    val emphasized: Easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
}
