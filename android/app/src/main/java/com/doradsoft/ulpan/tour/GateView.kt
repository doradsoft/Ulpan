package com.doradsoft.ulpan.tour

import com.doradsoft.ulpan.gates.Gate
import kotlin.math.tan

// In the walking scene the vanishing point is slightly off centre: we look
// towards the wall on our right (clockwise) or left (counterclockwise).
private const val wallYaw = 7f
internal val wallPerspective = tan(Math.toRadians(wallYaw.toDouble())).toFloat()

// Approximate sight lines of the actual photographs in the aerial image's plane.
// Screen degrees run clockwise from right. The aerial foreshortens north/south.
// Dung Gate is seen from inside, looking out at the road. Zion looks northwest.
internal val Gate.photoAngle: Float
    get() = when (this) {
        Gate.JAFFA -> 12f
        Gate.NEW -> 78f
        Gate.DAMASCUS -> 35f
        Gate.FLOWERS -> 38f
        Gate.LIONS -> 175f
        Gate.MERCY -> -176f
        Gate.DUNG -> 60f
        Gate.ZION -> -110f
    }

internal fun photoOpacity(progress: Float) = ((progress - 0.54f) / 0.46f).coerceIn(0f, 1f)

/** Follow the first-person scene, using the same transition as the gate photograph. */
internal fun Tour.viewAngle(progress: Float, pathAngle: Float?): Float {
    val target = gate.photoAngle
    if (pathAngle == null || progress >= 1f) return target
    val walking = pathAngle + if (clockwise) wallYaw else -wallYaw
    val turn = (target - walking + 540f) % 360f - 180f
    return walking + turn * photoOpacity(progress)
}
