package com.salihkartal.vakit.ui.today

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

internal object SwipePhysicsConstants {
    const val DEFAULT_SWIPE_THRESHOLD_DP = 104f
    const val FLING_VELOCITY_THRESHOLD_PX_PER_SEC = 760f
    const val FLING_MIN_DISTANCE_RATIO = 0.24f
    const val MAX_ROTATION_Z_DEG = 18f
    const val MAX_ROTATION_Y_DEG = 10.5f
    const val MAX_ROTATION_X_DEG = 5f
    const val VERTICAL_DRAG_DAMPING = 0.34f
    const val MAX_VERTICAL_OFFSET_PX = 82f
    const val SNAP_BACK_DAMPING_RATIO = 0.62f
    const val CAMERA_DISTANCE_FACTOR = 14f
    const val SPARKLE_DURATION_MS = 450
}

internal enum class SwipeDecision {
    NONE,
    COMMIT_PRAYED,
    COMMIT_MISSED,
}

internal data class CardDragTransform(
    val normalizedDragX: Float,
    val normalizedDragY: Float,
    val rotationZDeg: Float,
    val rotationYDeg: Float,
    val rotationXDeg: Float,
    val scale: Float,
    val sheenPosition: Float,
    val rightStrength: Float,
    val leftStrength: Float,
    val dragProgress: Float,
)

internal data class SwipeExitTrajectory(
    val targetX: Float,
    val targetY: Float,
    val extraRotationZDeg: Float,
    val durationMs: Int,
)

internal data class StackCardPose(
    val scale: Float,
    val translationYDp: Float,
    val translationXDp: Float,
    val rotationZDeg: Float,
    val alpha: Float,
)

internal data class SparkleParticle(
    val startXFraction: Float,
    val startYFraction: Float,
    val velocityXFraction: Float,
    val velocityYFraction: Float,
    val gravityFraction: Float,
    val radiusDp: Float,
    val isStarShape: Boolean,
    val phaseOffset: Float,
    val spinDeg: Float,
    val tintVariant: Int,
)

internal data class SparkleParticleFrame(
    val xFraction: Float,
    val yFraction: Float,
    val alpha: Float,
    val scale: Float,
    val rotationDeg: Float,
)

internal data class SparkleBurstEvent(
    val id: Long,
    val prayed: Boolean,
    val particles: List<SparkleParticle>,
)

internal fun Float.safeFinite(fallback: Float = 0f): Float =
    if (isFinite()) this else fallback

internal fun safeNormalize(
    value: Float,
    span: Float,
    clampAbs: Float = 1f,
): Float {
    if (!value.isFinite() || !span.isFinite() || span <= 0f) return 0f
    val bound = clampAbs.safeFinite(1f).coerceAtLeast(0f)
    return (value / span).coerceIn(-bound, bound)
}

/**
 * Normalizes a local vertical touch point into [-1f, 1f]:
 * -1f = top edge, 0f = vertical center, +1f = bottom edge.
 */
internal fun computeGrabAnchorY(
    touchY: Float,
    cardHeightPx: Float,
): Float {
    if (!touchY.isFinite() || !cardHeightPx.isFinite() || cardHeightPx <= 0f) return 0f
    val ratio = (touchY / cardHeightPx).coerceIn(0f, 1f)
    return (ratio * 2f) - 1f
}

/**
 * Softly rubber-bands vertical drag motion so cards feel buoyant without drifting off-axis.
 */
internal fun dampVerticalOffset(
    currentY: Float,
    deltaY: Float,
    maxVerticalPx: Float = SwipePhysicsConstants.MAX_VERTICAL_OFFSET_PX,
): Float {
    val safeCurrent = currentY.safeFinite(0f)
    val safeDelta = deltaY.safeFinite(0f)
    val safeMax = maxVerticalPx.safeFinite(SwipePhysicsConstants.MAX_VERTICAL_OFFSET_PX).coerceAtLeast(1f)
    val linearTarget = safeCurrent + safeDelta * SwipePhysicsConstants.VERTICAL_DRAG_DAMPING
    val normalized = (linearTarget / safeMax).toDouble()
    return (tanh(normalized) * safeMax).toFloat().coerceIn(-safeMax, safeMax)
}

/**
 * Computes physically grounded 3D tilt, touch-anchor pivot rotation, specular sheen sweep,
 * exit scale taper, and directional swipe strengths.
 *
 * Touch-anchor polarity:
 * - Dragging near the top (`grabAnchorY < 0`) tilts clearly in the drag direction.
 * - Dragging near the center (`grabAnchorY == 0`) yields a gentle natural tilt.
 * - Dragging near the bottom (`grabAnchorY > 0`) tilts subtly in the opposite direction,
 *   mimicking sliding a physical card across a tabletop.
 */
internal fun computeCardDragTransform(
    offsetX: Float,
    offsetY: Float,
    grabAnchorY: Float,
    cardWidthPx: Float,
    swipeThresholdPx: Float,
): CardDragTransform {
    val safeX = offsetX.safeFinite(0f)
    val safeY = offsetY.safeFinite(0f)
    val safeAnchor = grabAnchorY.safeFinite(0f).coerceIn(-1f, 1f)
    val safeWidth = if (cardWidthPx.isFinite() && cardWidthPx > 0f) cardWidthPx else 0f
    val safeThreshold = if (swipeThresholdPx.isFinite() && swipeThresholdPx > 0f) swipeThresholdPx else 0f

    val widthNorm = safeNormalize(safeX, safeWidth, clampAbs = 2.0f)
    val anchorMultiplier = 0.35f - (safeAnchor * 0.95f)
    val rotationZDeg = (widthNorm * 13.5f * anchorMultiplier)
        .coerceIn(-SwipePhysicsConstants.MAX_ROTATION_Z_DEG, SwipePhysicsConstants.MAX_ROTATION_Z_DEG)

    val rotationYDeg = (widthNorm * 9.5f)
        .coerceIn(-SwipePhysicsConstants.MAX_ROTATION_Y_DEG, SwipePhysicsConstants.MAX_ROTATION_Y_DEG)

    val normalizedDragY = safeNormalize(safeY, SwipePhysicsConstants.MAX_VERTICAL_OFFSET_PX, clampAbs = 1f)
    val rotationXDeg = (-normalizedDragY * 4.5f)
        .coerceIn(-SwipePhysicsConstants.MAX_ROTATION_X_DEG, SwipePhysicsConstants.MAX_ROTATION_X_DEG)

    val thresholdNorm = safeNormalize(safeX, safeThreshold, clampAbs = 3.0f)
    val rightStrength = thresholdNorm.coerceIn(0f, 1f)
    val leftStrength = (-thresholdNorm).coerceIn(0f, 1f)
    val dragProgress = abs(thresholdNorm).coerceIn(0f, 1f)

    val normalizedDragX = safeNormalize(safeX, safeThreshold * 1.25f, clampAbs = 1f)
    val sheenPosition = safeNormalize(safeX, safeThreshold * 1.35f, clampAbs = 1.2f)

    val scale = if (safeWidth > 0f && safeThreshold > 0f && abs(safeX) > safeThreshold) {
        val excess = ((abs(safeX) - safeThreshold) / safeWidth).coerceIn(0f, 1.8f)
        (1.01f - (excess * 0.095f)).coerceIn(0.84f, 1.01f)
    } else {
        1f + (0.01f * dragProgress)
    }

    return CardDragTransform(
        normalizedDragX = normalizedDragX,
        normalizedDragY = normalizedDragY,
        rotationZDeg = rotationZDeg,
        rotationYDeg = rotationYDeg,
        rotationXDeg = rotationXDeg,
        scale = scale,
        sheenPosition = sheenPosition,
        rightStrength = rightStrength,
        leftStrength = leftStrength,
        dragProgress = dragProgress,
    )
}

/**
 * Resolves whether a released swipe commits right (Kıldım), left (Kaza), or snaps back.
 * Supports both full distance threshold commits and brisk same-direction velocity flings.
 */
internal fun resolveSwipeCommit(
    offsetX: Float,
    velocityX: Float,
    swipeThresholdPx: Float,
    flingVelocityThresholdPxPerSec: Float = SwipePhysicsConstants.FLING_VELOCITY_THRESHOLD_PX_PER_SEC,
    flingMinDistanceRatio: Float = SwipePhysicsConstants.FLING_MIN_DISTANCE_RATIO,
): SwipeDecision {
    if (!offsetX.isFinite() || !swipeThresholdPx.isFinite() || swipeThresholdPx <= 0f) {
        return SwipeDecision.NONE
    }
    if (offsetX >= swipeThresholdPx) return SwipeDecision.COMMIT_PRAYED
    if (offsetX <= -swipeThresholdPx) return SwipeDecision.COMMIT_MISSED

    if (!velocityX.isFinite() || !flingVelocityThresholdPxPerSec.isFinite() || flingVelocityThresholdPxPerSec <= 0f) {
        return SwipeDecision.NONE
    }

    val clampedRatio = flingMinDistanceRatio.safeFinite(SwipePhysicsConstants.FLING_MIN_DISTANCE_RATIO)
        .coerceIn(0f, 1f)
    val minFlingDistance = swipeThresholdPx * clampedRatio

    return when {
        velocityX >= flingVelocityThresholdPxPerSec && offsetX >= minFlingDistance -> SwipeDecision.COMMIT_PRAYED
        velocityX <= -flingVelocityThresholdPxPerSec && offsetX <= -minFlingDistance -> SwipeDecision.COMMIT_MISSED
        else -> SwipeDecision.NONE
    }
}

/**
 * Computes a curved exit arc carrying vertical momentum and rotational follow-through.
 * Prayed swipes arc gently upward with light buoyancy; missed swipes settle gently downward.
 */
internal fun computeExitTrajectory(
    prayed: Boolean,
    currentOffsetX: Float,
    currentOffsetY: Float,
    velocityX: Float,
    velocityY: Float,
    containerWidthPx: Float,
    containerHeightPx: Float,
): SwipeExitTrajectory {
    val direction = if (prayed) 1f else -1f
    val safeX = currentOffsetX.safeFinite(0f)
    val safeY = currentOffsetY.safeFinite(0f)
    val safeVx = velocityX.safeFinite(0f)
    val safeVy = velocityY.safeFinite(0f)
    val safeWidth = containerWidthPx.safeFinite(400f).coerceAtLeast(1f)
    val safeHeight = containerHeightPx.safeFinite(400f).coerceAtLeast(1f)

    val exitDistance = maxOf(safeWidth * 1.42f, abs(safeX) + safeWidth * 0.72f)
    val targetX = direction * exitDistance

    val naturalArcBias = if (prayed) -safeHeight * 0.08f else safeHeight * 0.10f
    val carriedVertical = (safeVy * 0.14f).coerceIn(-safeHeight * 0.28f, safeHeight * 0.28f)
    val targetY = (safeY + naturalArcBias + carriedVertical)
        .coerceIn(-safeHeight * 0.42f, safeHeight * 0.42f)

    val speedBoost = (abs(safeVx) / 420f).coerceIn(0f, 8f)
    val extraRotationZDeg = direction * (9.5f + speedBoost)

    val speedNorm = (abs(safeVx) / 2200f).coerceIn(0f, 1f)
    val durationMs = (260f - (speedNorm * 85f)).toInt().coerceIn(170, 270)

    return SwipeExitTrajectory(
        targetX = targetX,
        targetY = targetY,
        extraRotationZDeg = extraRotationZDeg,
        durationMs = durationMs,
    )
}

/**
 * Computes hand-dealt fanned stack geometry for back cards (depth >= 1).
 * As [dragProgress] moves 0f -> 1f, each back card smoothly un-fans, scales up,
 * and glides directly into the pose of (depth - 1) so the deck advance has zero visual jump.
 */
internal fun computeStackCardPose(
    depth: Int,
    dragProgress: Float,
    isLandscape: Boolean,
): StackCardPose {
    if (depth <= 0) {
        return StackCardPose(
            scale = 1f,
            translationYDp = 0f,
            translationXDp = 0f,
            rotationZDeg = 0f,
            alpha = 1f,
        )
    }

    val progress = dragProgress.safeFinite(0f).coerceIn(0f, 1f)
    val eased = 1f - (1f - progress) * (1f - progress)

    val from = restingPoseForDepth(depth, isLandscape)
    val to = restingPoseForDepth(depth - 1, isLandscape)

    return StackCardPose(
        scale = lerpFloat(from.scale, to.scale, eased),
        translationYDp = lerpFloat(from.translationYDp, to.translationYDp, eased),
        translationXDp = lerpFloat(from.translationXDp, to.translationXDp, eased),
        rotationZDeg = lerpFloat(from.rotationZDeg, to.rotationZDeg, eased),
        alpha = lerpFloat(from.alpha, to.alpha, eased),
    )
}

private fun restingPoseForDepth(depth: Int, isLandscape: Boolean): StackCardPose {
    if (depth <= 0) {
        return StackCardPose(
            scale = 1f,
            translationYDp = 0f,
            translationXDp = 0f,
            rotationZDeg = 0f,
            alpha = 1f,
        )
    }

    val stepY = if (isLandscape) 10.5f else 15.5f
    val stepScale = if (isLandscape) 0.048f else 0.052f
    val angle = when (depth) {
        1 -> -2.4f
        2 -> 2.0f
        else -> if (depth % 2 == 1) -1.4f else 1.2f
    }
    val offsetX = when (depth) {
        1 -> if (isLandscape) -4.5f else -5.5f
        2 -> if (isLandscape) 5.5f else 6.5f
        else -> 0f
    }

    return StackCardPose(
        scale = (1f - depth * stepScale).coerceAtLeast(0.75f),
        translationYDp = depth * stepY,
        translationXDp = offsetX,
        rotationZDeg = angle,
        alpha = (1f - depth * 0.13f).coerceAtLeast(0.45f),
    )
}

/**
 * Generates deterministic micro-sparkle particles along the card's exit edge.
 * - Right swipe (Kıldım): 18 luminous emerald/gold starlight sparks rising buoyantly.
 * - Left swipe (Kaza): 12 calm amber-terracotta drifting motes settling softly.
 */
internal fun generateSparkleBurst(
    seed: Long,
    prayed: Boolean,
): List<SparkleParticle> {
    val count = if (prayed) 18 else 12
    var state = seed xor (if (prayed) 0x517CC1B727220A95L else 0x2545F4914F6CDD1DL)

    fun nextUnit(): Float {
        state = state * 6364136223846793005L + 1442695040888963407L
        val bits = ((state ushr 40) and 0xFFFFFFL).toInt()
        return bits / 16777215f
    }

    return List(count) { index ->
        val u1 = nextUnit()
        val u2 = nextUnit()
        val u3 = nextUnit()
        val u4 = nextUnit()
        val spreadT = (index.toFloat() + 0.5f) / count.toFloat()

        if (prayed) {
            val angle = (-58f + u1 * 116f) * (PI.toFloat() / 180f)
            val speed = 0.12f + u2 * 0.24f
            SparkleParticle(
                startXFraction = 0.78f + u3 * 0.17f,
                startYFraction = (0.16f + spreadT * 0.68f + (u4 - 0.5f) * 0.08f).coerceIn(0.10f, 0.90f),
                velocityXFraction = -cos(angle) * speed * 0.85f + 0.04f,
                velocityYFraction = sin(angle) * speed - 0.11f,
                gravityFraction = 0.07f,
                radiusDp = 2.6f + u2 * 3.8f,
                isStarShape = index % 3 != 0,
                phaseOffset = u3 * 0.16f,
                spinDeg = (u4 - 0.5f) * 140f,
                tintVariant = index % 3,
            )
        } else {
            val angle = (-48f + u1 * 96f) * (PI.toFloat() / 180f)
            val speed = 0.09f + u2 * 0.16f
            SparkleParticle(
                startXFraction = 0.05f + u3 * 0.16f,
                startYFraction = (0.22f + spreadT * 0.56f + (u4 - 0.5f) * 0.08f).coerceIn(0.14f, 0.86f),
                velocityXFraction = cos(angle) * speed * 0.75f - 0.03f,
                velocityYFraction = sin(angle) * speed * 0.65f + 0.03f,
                gravityFraction = 0.14f,
                radiusDp = 2.4f + u2 * 3.0f,
                isStarShape = index % 4 == 0,
                phaseOffset = u3 * 0.14f,
                spinDeg = (u4 - 0.5f) * 90f,
                tintVariant = index % 3,
            )
        }
    }
}

internal fun evaluateSparkleParticle(
    particle: SparkleParticle,
    rawProgress: Float,
): SparkleParticleFrame {
    val safeProgress = rawProgress.safeFinite(0f).coerceIn(0f, 1f)
    val denom = (1f - particle.phaseOffset).coerceAtLeast(0.15f)
    val t = ((safeProgress - particle.phaseOffset) / denom).coerceIn(0f, 1f)
    val eased = 1f - (1f - t) * (1f - t)

    val x = particle.startXFraction + particle.velocityXFraction * eased
    val y = particle.startYFraction + particle.velocityYFraction * eased + particle.gravityFraction * t * t

    val fadeIn = (t / 0.18f).coerceIn(0f, 1f)
    val fadeOut = (1f - ((t - 0.35f) / 0.65f).coerceIn(0f, 1f))
    val alpha = (fadeIn * fadeOut * fadeOut).coerceIn(0f, 1f)
    val scale = (0.45f + 0.75f * fadeIn) * (1f - 0.35f * t)

    return SparkleParticleFrame(
        xFraction = x,
        yFraction = y,
        alpha = alpha,
        scale = scale.coerceAtLeast(0f),
        rotationDeg = particle.spinDeg * eased,
    )
}

private fun lerpFloat(start: Float, end: Float, fraction: Float): Float =
    start + (end - start) * fraction
