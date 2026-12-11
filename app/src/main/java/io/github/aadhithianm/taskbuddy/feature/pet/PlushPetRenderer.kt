package io.github.aadhithianm.taskbuddy.feature.pet

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyMotion
import io.github.aadhithianm.taskbuddy.engine.PetEmotion

private object PlushPalette {
    val CatPrimary = Color(0xFFF6D5C7)
    val CatSecondary = Color(0xFFE5B4A1)
    val CatEarInner = Color(0xFFF5A9B8)

    val PenguinPrimary = Color(0xFFB7D3EB)
    val PenguinSecondary = Color(0xFF8FB5D9)
    val PenguinBeak = Color(0xFFF4A261)

    val BunnyPrimary = Color(0xFFE7DAF6)
    val BunnySecondary = Color(0xFFCBB6E8)
    val BunnyEarInner = Color(0xFFF6C6D4)

    val BellyCream = Color(0xFFFFF8F2)
    val HighlightWhite = Color(0x66FFFFFF)
    val ShadowTint = Color(0x1F2D2240)
    val BlushPink = Color(0x88F28B9E)
    val FeatureInk = Color(0xFF332D3D)
}

private object PlushGeometry {
    const val HALF_DIVISOR = 2f
    const val DOUBLE_MULTIPLIER = 2f
    const val SHADOW_WIDTH_RATIO = 0.62f
    const val SHADOW_HEIGHT_RATIO = 0.11f
    const val SHADOW_TOP_RATIO = 0.87f
    const val BODY_WIDTH_RATIO = 0.68f
    const val BODY_HEIGHT_RATIO = 0.64f
    const val BODY_TOP_RATIO = 0.26f
    const val HIGHLIGHT_RADIUS_RATIO = 0.22f
    const val HIGHLIGHT_X_RATIO = 0.41f
    const val HIGHLIGHT_Y_RATIO = 0.39f
    const val EYE_OFFSET_X_RATIO = 0.14f
    const val EYE_Y_RATIO = 0.52f
    const val EYE_RADIUS_RATIO = 0.042f
    const val EYE_HAPPY_START_ANGLE = 195f
    const val EYE_HAPPY_SWEEP_ANGLE = 150f
    const val EYE_SAD_SCALE = 0.9f
    const val EYE_SAD_DROP_RATIO = 0.25f
    const val EYE_SHINE_SCALE = 0.35f
    const val EYE_SHINE_OFFSET_RATIO = 0.3f
    const val CHEEK_OFFSET_X_RATIO = 0.21f
    const val CHEEK_Y_RATIO = 0.60f
    const val CHEEK_RADIUS_RATIO = 0.055f
    const val MOUTH_Y_RATIO = 0.61f
    const val MOUTH_HALF_WIDTH_RATIO = 0.06f
    const val STROKE_WIDTH_RATIO = 0.032f

    const val BUNNY_EAR_WIDTH_RATIO = 0.16f
    const val BUNNY_EAR_HEIGHT_RATIO = 0.36f
    const val BUNNY_EAR_OFFSET_RATIO = 0.15f
    const val BUNNY_EAR_TOP_RATIO = 0.04f
    const val BUNNY_EAR_INNER_INSET_RATIO = 0.25f
    const val BUNNY_EAR_INNER_TOP_RATIO = 0.09f
    const val BUNNY_EAR_INNER_WIDTH_SCALE = 0.5f
    const val BUNNY_EAR_INNER_HEIGHT_SCALE = 0.65f

    const val PENGUIN_WING_WIDTH_RATIO = 0.16f
    const val PENGUIN_WING_HEIGHT_RATIO = 0.30f
    const val PENGUIN_WING_EDGE_RATIO = 0.08f
    const val PENGUIN_WING_TOP_RATIO = 0.45f
    const val PENGUIN_BELLY_WIDTH_RATIO = 0.46f
    const val PENGUIN_BELLY_HEIGHT_RATIO = 0.40f
    const val PENGUIN_BELLY_TOP_RATIO = 0.47f
    const val PENGUIN_BEAK_TOP_SCALE = 0.35f
    const val PENGUIN_BEAK_TIP_SCALE = 0.85f

    const val CAT_EAR_BASE_INNER_RATIO = 0.10f
    const val CAT_EAR_BASE_OUTER_RATIO = 0.30f
    const val CAT_EAR_TIP_X_RATIO = 0.26f
    const val CAT_EAR_BASE_INNER_Y = 0.31f
    const val CAT_EAR_TIP_Y = 0.12f
    const val CAT_EAR_BASE_OUTER_Y = 0.36f
    const val CAT_EAR_INNER_INSET_X = 0.03f
    const val CAT_EAR_INNER_TIP_INSET_X = 0.01f
    const val CAT_EAR_INNER_BASE_Y = 0.30f
    const val CAT_EAR_INNER_TIP_Y = 0.18f
    const val CAT_EAR_INNER_OUTER_Y = 0.33f

    const val MOUTH_SAD_START_ANGLE = 200f
    const val MOUTH_SAD_SWEEP_ANGLE = 140f
    const val MOUTH_SAD_HEIGHT_SCALE = 1.2f
    const val MOUTH_SLEEPY_RADIUS_SCALE = 0.45f
    const val MOUTH_SLEEPY_DROP_SCALE = 0.2f
    const val MOUTH_SMILE_START_ANGLE = 15f
    const val MOUTH_SMILE_SWEEP_ANGLE = 150f
    const val MOUTH_SMILE_OFFSET_SCALE = 0.5f
    const val MOUTH_SMILE_HEIGHT_SCALE = 1.4f
}

private const val BREATH_DURATION_MS = 2200
private const val BREATH_MIN_SCALE = 1f
private const val BREATH_MAX_SCALE = 1.035f
private const val REACTION_BOUNCE_SCALE = 1.1f

@Composable
internal fun PlushFallbackPet(
    state: PetHostState,
    shouldAnimate: Boolean,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val breathScale = if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "plushBreath")
        transition.animateFloat(
            initialValue = BREATH_MIN_SCALE,
            targetValue = BREATH_MAX_SCALE,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = BREATH_DURATION_MS, easing = TaskBuddyMotion.StandardEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "plushBreathScale",
        ).value
    } else {
        1f
    }

    val bounceScale = remember { Animatable(1f) }
    LaunchedEffect(state.reactionSignal?.id, reduceMotion) {
        if (state.reactionSignal != null && !reduceMotion) {
            bounceScale.snapTo(REACTION_BOUNCE_SCALE)
            bounceScale.animateTo(1f, animationSpec = TaskBuddyMotion.playfulSpring())
        } else {
            bounceScale.snapTo(1f)
        }
    }

    val totalScale = breathScale * bounceScale.value
    val normalizedSpecies = remember(state.species) { state.species.trim().lowercase() }

    Canvas(
        modifier = modifier.graphicsLayer {
            scaleX = totalScale
            scaleY = totalScale
        },
    ) {
        drawPlushPet(species = normalizedSpecies, emotion = state.emotion)
    }
}

private fun DrawScope.drawPlushPet(
    species: String,
    emotion: PetEmotion,
) {
    val w = size.width
    val h = size.height
    val centerX = w / PlushGeometry.HALF_DIVISOR

    drawOval(
        color = PlushPalette.ShadowTint,
        topLeft = Offset(
            centerX - w * PlushGeometry.SHADOW_WIDTH_RATIO / PlushGeometry.HALF_DIVISOR,
            h * PlushGeometry.SHADOW_TOP_RATIO,
        ),
        size = Size(w * PlushGeometry.SHADOW_WIDTH_RATIO, h * PlushGeometry.SHADOW_HEIGHT_RATIO),
    )

    val (primary, secondary) = when (species) {
        "penguin" -> PlushPalette.PenguinPrimary to PlushPalette.PenguinSecondary
        "bunny" -> PlushPalette.BunnyPrimary to PlushPalette.BunnySecondary
        else -> PlushPalette.CatPrimary to PlushPalette.CatSecondary
    }

    when (species) {
        "bunny" -> drawBunnyEars(centerX = centerX, w = w, h = h, primary = primary)
        "penguin" -> drawPenguinWings(w = w, h = h, secondary = secondary)
        else -> drawCatEars(centerX = centerX, w = w, h = h, primary = primary)
    }

    drawOval(
        brush = Brush.verticalGradient(colors = listOf(primary, secondary)),
        topLeft = Offset(
            centerX - w * PlushGeometry.BODY_WIDTH_RATIO / PlushGeometry.HALF_DIVISOR,
            h * PlushGeometry.BODY_TOP_RATIO,
        ),
        size = Size(w * PlushGeometry.BODY_WIDTH_RATIO, h * PlushGeometry.BODY_HEIGHT_RATIO),
    )

    if (species == "penguin") {
        val bellyW = w * PlushGeometry.PENGUIN_BELLY_WIDTH_RATIO
        val bellyH = h * PlushGeometry.PENGUIN_BELLY_HEIGHT_RATIO
        drawOval(
            color = PlushPalette.BellyCream,
            topLeft = Offset(centerX - bellyW / PlushGeometry.HALF_DIVISOR, h * PlushGeometry.PENGUIN_BELLY_TOP_RATIO),
            size = Size(bellyW, bellyH),
        )
    }

    drawCircle(
        color = PlushPalette.HighlightWhite,
        radius = w * PlushGeometry.HIGHLIGHT_RADIUS_RATIO,
        center = Offset(w * PlushGeometry.HIGHLIGHT_X_RATIO, h * PlushGeometry.HIGHLIGHT_Y_RATIO),
    )

    drawBlushCheeks(centerX = centerX, w = w, h = h)
    drawEmotionEyes(centerX = centerX, w = w, h = h, emotion = emotion)
    drawSpeciesMouthOrBeak(species = species, centerX = centerX, w = w, h = h, emotion = emotion)
}

private fun DrawScope.drawBunnyEars(centerX: Float, w: Float, h: Float, primary: Color) {
    val earWidth = w * PlushGeometry.BUNNY_EAR_WIDTH_RATIO
    val earHeight = h * PlushGeometry.BUNNY_EAR_HEIGHT_RATIO
    val earOffset = w * PlushGeometry.BUNNY_EAR_OFFSET_RATIO
    val radius = CornerRadius(earWidth / PlushGeometry.HALF_DIVISOR, earWidth / PlushGeometry.HALF_DIVISOR)
    listOf(-1f, 1f).forEach { dir ->
        val left = centerX + dir * earOffset - earWidth / PlushGeometry.HALF_DIVISOR
        drawRoundRect(
            color = primary,
            topLeft = Offset(left, h * PlushGeometry.BUNNY_EAR_TOP_RATIO),
            size = Size(earWidth, earHeight),
            cornerRadius = radius,
        )
        drawRoundRect(
            color = PlushPalette.BunnyEarInner,
            topLeft = Offset(
                left + earWidth * PlushGeometry.BUNNY_EAR_INNER_INSET_RATIO,
                h * PlushGeometry.BUNNY_EAR_INNER_TOP_RATIO,
            ),
            size = Size(
                earWidth * PlushGeometry.BUNNY_EAR_INNER_WIDTH_SCALE,
                earHeight * PlushGeometry.BUNNY_EAR_INNER_HEIGHT_SCALE,
            ),
            cornerRadius = radius,
        )
    }
}

private fun DrawScope.drawPenguinWings(w: Float, h: Float, secondary: Color) {
    val wingWidth = w * PlushGeometry.PENGUIN_WING_WIDTH_RATIO
    val wingHeight = h * PlushGeometry.PENGUIN_WING_HEIGHT_RATIO
    drawOval(
        color = secondary,
        topLeft = Offset(w * PlushGeometry.PENGUIN_WING_EDGE_RATIO, h * PlushGeometry.PENGUIN_WING_TOP_RATIO),
        size = Size(wingWidth, wingHeight),
    )
    drawOval(
        color = secondary,
        topLeft = Offset(
            w - w * PlushGeometry.PENGUIN_WING_EDGE_RATIO - wingWidth,
            h * PlushGeometry.PENGUIN_WING_TOP_RATIO,
        ),
        size = Size(wingWidth, wingHeight),
    )
}

private fun DrawScope.drawCatEars(centerX: Float, w: Float, h: Float, primary: Color) {
    listOf(-1f, 1f).forEach { dir ->
        val baseInner = centerX + dir * w * PlushGeometry.CAT_EAR_BASE_INNER_RATIO
        val baseOuter = centerX + dir * w * PlushGeometry.CAT_EAR_BASE_OUTER_RATIO
        val tipX = centerX + dir * w * PlushGeometry.CAT_EAR_TIP_X_RATIO
        val earPath = Path().apply {
            moveTo(baseInner, h * PlushGeometry.CAT_EAR_BASE_INNER_Y)
            lineTo(tipX, h * PlushGeometry.CAT_EAR_TIP_Y)
            lineTo(baseOuter, h * PlushGeometry.CAT_EAR_BASE_OUTER_Y)
            close()
        }
        drawPath(path = earPath, color = primary)

        val innerPath = Path().apply {
            moveTo(baseInner + dir * w * PlushGeometry.CAT_EAR_INNER_INSET_X, h * PlushGeometry.CAT_EAR_INNER_BASE_Y)
            lineTo(tipX - dir * w * PlushGeometry.CAT_EAR_INNER_TIP_INSET_X, h * PlushGeometry.CAT_EAR_INNER_TIP_Y)
            lineTo(baseOuter - dir * w * PlushGeometry.CAT_EAR_INNER_INSET_X, h * PlushGeometry.CAT_EAR_INNER_OUTER_Y)
            close()
        }
        drawPath(path = innerPath, color = PlushPalette.CatEarInner)
    }
}

private fun DrawScope.drawBlushCheeks(centerX: Float, w: Float, h: Float) {
    val cheekY = h * PlushGeometry.CHEEK_Y_RATIO
    val cheekRadius = w * PlushGeometry.CHEEK_RADIUS_RATIO
    drawCircle(
        color = PlushPalette.BlushPink,
        radius = cheekRadius,
        center = Offset(centerX - w * PlushGeometry.CHEEK_OFFSET_X_RATIO, cheekY),
    )
    drawCircle(
        color = PlushPalette.BlushPink,
        radius = cheekRadius,
        center = Offset(centerX + w * PlushGeometry.CHEEK_OFFSET_X_RATIO, cheekY),
    )
}

private fun DrawScope.drawEmotionEyes(centerX: Float, w: Float, h: Float, emotion: PetEmotion) {
    val eyeY = h * PlushGeometry.EYE_Y_RATIO
    val eyeRadius = w * PlushGeometry.EYE_RADIUS_RATIO
    val strokeWidth = w * PlushGeometry.STROKE_WIDTH_RATIO
    val eyeXs = listOf(centerX - w * PlushGeometry.EYE_OFFSET_X_RATIO, centerX + w * PlushGeometry.EYE_OFFSET_X_RATIO)

    eyeXs.forEach { eyeX ->
        when (emotion) {
            PetEmotion.HAPPY, PetEmotion.EXCITED, PetEmotion.PROUD, PetEmotion.CHEERING_ON -> drawArc(
                color = PlushPalette.FeatureInk,
                startAngle = PlushGeometry.EYE_HAPPY_START_ANGLE,
                sweepAngle = PlushGeometry.EYE_HAPPY_SWEEP_ANGLE,
                useCenter = false,
                topLeft = Offset(eyeX - eyeRadius, eyeY - eyeRadius),
                size = Size(eyeRadius * PlushGeometry.DOUBLE_MULTIPLIER, eyeRadius * PlushGeometry.DOUBLE_MULTIPLIER),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
            PetEmotion.SLEEPY -> drawLine(
                color = PlushPalette.FeatureInk,
                start = Offset(eyeX - eyeRadius, eyeY),
                end = Offset(eyeX + eyeRadius, eyeY),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
            )
            PetEmotion.WORRIED, PetEmotion.SAD -> drawCircle(
                color = PlushPalette.FeatureInk,
                radius = eyeRadius * PlushGeometry.EYE_SAD_SCALE,
                center = Offset(eyeX, eyeY + eyeRadius * PlushGeometry.EYE_SAD_DROP_RATIO),
            )
            PetEmotion.IDLE -> {
                drawCircle(color = PlushPalette.FeatureInk, radius = eyeRadius, center = Offset(eyeX, eyeY))
                drawCircle(
                    color = Color.White,
                    radius = eyeRadius * PlushGeometry.EYE_SHINE_SCALE,
                    center = Offset(
                        eyeX - eyeRadius * PlushGeometry.EYE_SHINE_OFFSET_RATIO,
                        eyeY - eyeRadius * PlushGeometry.EYE_SHINE_OFFSET_RATIO,
                    ),
                )
            }
        }
    }
}

private fun DrawScope.drawSpeciesMouthOrBeak(
    species: String,
    centerX: Float,
    w: Float,
    h: Float,
    emotion: PetEmotion,
) {
    val mouthY = h * PlushGeometry.MOUTH_Y_RATIO
    val halfW = w * PlushGeometry.MOUTH_HALF_WIDTH_RATIO
    val strokeWidth = w * PlushGeometry.STROKE_WIDTH_RATIO

    if (species == "penguin") {
        val beakPath = Path().apply {
            moveTo(centerX - halfW, mouthY - halfW * PlushGeometry.PENGUIN_BEAK_TOP_SCALE)
            lineTo(centerX + halfW, mouthY - halfW * PlushGeometry.PENGUIN_BEAK_TOP_SCALE)
            lineTo(centerX, mouthY + halfW * PlushGeometry.PENGUIN_BEAK_TIP_SCALE)
            close()
        }
        drawPath(path = beakPath, color = PlushPalette.PenguinBeak)
        return
    }

    when (emotion) {
        PetEmotion.SAD, PetEmotion.WORRIED -> drawArc(
            color = PlushPalette.FeatureInk,
            startAngle = PlushGeometry.MOUTH_SAD_START_ANGLE,
            sweepAngle = PlushGeometry.MOUTH_SAD_SWEEP_ANGLE,
            useCenter = false,
            topLeft = Offset(centerX - halfW, mouthY),
            size = Size(halfW * PlushGeometry.DOUBLE_MULTIPLIER, halfW * PlushGeometry.MOUTH_SAD_HEIGHT_SCALE),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
        PetEmotion.SLEEPY -> drawCircle(
            color = PlushPalette.FeatureInk,
            radius = halfW * PlushGeometry.MOUTH_SLEEPY_RADIUS_SCALE,
            center = Offset(centerX, mouthY + halfW * PlushGeometry.MOUTH_SLEEPY_DROP_SCALE),
        )
        else -> drawArc(
            color = PlushPalette.FeatureInk,
            startAngle = PlushGeometry.MOUTH_SMILE_START_ANGLE,
            sweepAngle = PlushGeometry.MOUTH_SMILE_SWEEP_ANGLE,
            useCenter = false,
            topLeft = Offset(centerX - halfW, mouthY - halfW * PlushGeometry.MOUTH_SMILE_OFFSET_SCALE),
            size = Size(halfW * PlushGeometry.DOUBLE_MULTIPLIER, halfW * PlushGeometry.MOUTH_SMILE_HEIGHT_SCALE),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
    }
}
