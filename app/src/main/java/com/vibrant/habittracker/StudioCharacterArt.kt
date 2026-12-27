package com.vibrant.habittracker

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ============================================================================
// 1. MASTERPIECE STUDIO-GRADE 3D NEURAL BRAIN (Synapses, Touch Shockwave & Bokeh)
// ============================================================================
@Composable
fun StudioBrainAnimatedCanvas(
    mood: BrainMoodState,
    modifier: Modifier = Modifier,
    animateMotion: Boolean = true,
    tapPulseSignal: Int = 0
) {
    val breathPhase: Float
    val blinkScaleY: Float
    val fxCycle: Float
    val orbitAngle: Float

    if (animateMotion) {
        val infinite = rememberInfiniteTransition(label = "studioBrainMasterpiece")
        val breath by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (mood == BrainMoodState.ROTTEN_SAD) 3200 else 2100,
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "brainBreath"
        )
        val blink by infinite.animateFloat(
            initialValue = 1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = 3900
                    1f at 0
                    1f at 3420
                    0.07f at 3560
                    1f at 3720
                    1f at 3900
                }
            ),
            label = "brainBlink"
        )
        val fx by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(2500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "brainFx"
        )
        val orbit by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "brainOrbit"
        )
        breathPhase = breath
        blinkScaleY = blink
        fxCycle = fx
        orbitAngle = orbit
    } else {
        breathPhase = 0.5f
        blinkScaleY = 1f
        fxCycle = 0.35f
        orbitAngle = 25f
    }

    val boopScale = remember { Animatable(1f) }
    val shockwaveProgress = remember { Animatable(1f) }

    LaunchedEffect(tapPulseSignal) {
        if (tapPulseSignal > 0) {
            boopScale.snapTo(1.14f)
            boopScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }
    LaunchedEffect(tapPulseSignal) {
        if (tapPulseSignal > 0) {
            shockwaveProgress.snapTo(0f)
            shockwaveProgress.animateTo(1f, tween(680, easing = LinearOutSlowInEasing))
        }
    }

    val squashX = (1f + (breathPhase - 0.5f) * 0.044f) * boopScale.value
    val stretchY = (1f - (breathPhase - 0.5f) * 0.044f) * (2f - boopScale.value)
    val floatY = if (mood == BrainMoodState.ROTTEN_SAD) {
        (breathPhase - 0.5f) * 3.5f
    } else {
        -(breathPhase - 0.5f) * 9.5f
    }
    val tiltZ = when (mood) {
        BrainMoodState.RADIANT_HAPPY -> (breathPhase - 0.5f) * 4.5f
        BrainMoodState.ROTTEN_SAD -> -2.5f + (breathPhase - 0.5f) * 2.2f
        else -> (breathPhase - 0.5f) * 1.5f
    }

    val pal = when (mood) {
        BrainMoodState.RADIANT_HAPPY -> BrainComposePalette(
            specTop = Color(0xFFFFE6F2), hi = Color(0xFFFFAFCB), mid = Color(0xFFFF6D9E),
            shadow = Color(0xFFC53266), deep = Color(0xFF6A1436), outline = Color(0xFF390A1E),
            neckLight = Color(0xFFFFD8E6), neckMid = Color(0xFFE07EA1),
            glowColor = Color(0xFFFDE047), synapseColor = Color(0xFF34D399)
        )
        BrainMoodState.FOCUSED_GOOD -> BrainComposePalette(
            specTop = Color(0xFFFCE7F3), hi = Color(0xFFF9A8D4), mid = Color(0xFFEC4899),
            shadow = Color(0xFF9D174D), deep = Color(0xFF500724), outline = Color(0xFF360B22),
            neckLight = Color(0xFFF5C7DB), neckMid = Color(0xFFB85C85),
            glowColor = Color(0xFF38BDF8), synapseColor = Color(0xFF7DD3FC)
        )
        BrainMoodState.TIRED_SLIPPING -> BrainComposePalette(
            specTop = Color(0xFFEFE6EA), hi = Color(0xFFD5C1C9), mid = Color(0xFFA68B96),
            shadow = Color(0xFF6B535D), deep = Color(0xFF3A2930), outline = Color(0xFF261A1F),
            neckLight = Color(0xFFD8C8CE), neckMid = Color(0xFF8B737D),
            glowColor = Color(0xFFF59E0B), synapseColor = Color(0xFFFCD34D)
        )
        BrainMoodState.ROTTEN_SAD -> BrainComposePalette(
            specTop = Color(0xFFE5DFD4), hi = Color(0xFFC5BDB0), mid = Color(0xFF968D7E),
            shadow = Color(0xFF5B5248), deep = Color(0xFF312B25), outline = Color(0xFF1E1916),
            neckLight = Color(0xFFCFC7BA), neckMid = Color(0xFF756C61),
            glowColor = Color(0xFFF43F5E), synapseColor = Color(0xFFFB7185)
        )
    }

    Canvas(
        modifier = modifier.graphicsLayer {
            translationY = floatY
            rotationZ = tiltZ
            scaleX = squashX
            scaleY = stretchY
        }
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.50f
        val cy = h * 0.49f

        // 1. Volumetric Neural Chamber Halo + Twin Tilted Orbital Rings
        val haloRadius = (w * (0.46f + breathPhase * 0.05f)).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    pal.glowColor.copy(alpha = if (mood == BrainMoodState.RADIANT_HAPPY) 0.48f else 0.28f),
                    pal.synapseColor.copy(alpha = 0.16f),
                    Color.Transparent
                ),
                center = Offset(cx, cy * 0.96f),
                radius = haloRadius
            ),
            radius = haloRadius,
            center = Offset(cx, cy * 0.96f),
            blendMode = BlendMode.Screen
        )

        if (mood == BrainMoodState.RADIANT_HAPPY || mood == BrainMoodState.FOCUSED_GOOD) {
            rotate(degrees = orbitAngle, pivot = Offset(cx, cy)) {
                drawOval(
                    brush = Brush.sweepGradient(
                        listOf(pal.synapseColor.copy(alpha = 0.65f), Color.Transparent, pal.glowColor.copy(alpha = 0.55f), Color.Transparent)
                    ),
                    topLeft = Offset(cx - w * 0.46f, cy - h * 0.20f),
                    size = Size(w * 0.92f, h * 0.40f),
                    style = Stroke(width = (w * 0.011f).coerceAtLeast(1f)),
                    blendMode = BlendMode.Screen
                )
            }
            for (k in 0..3) {
                val a = (orbitAngle * PI / 180.0) + k * (PI / 2.0)
                val px = cx + (cos(a) * w * 0.43f).toFloat()
                val py = cy + (sin(a) * h * 0.34f).toFloat()
                val pCol = if (k % 2 == 0) pal.glowColor else pal.synapseColor
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color.White, pCol, Color.Transparent), Offset(px, py), (w * 0.036f).coerceAtLeast(1f)),
                    radius = w * 0.036f,
                    center = Offset(px, py),
                    blendMode = BlendMode.Screen
                )
            }
        }

        val sw = shockwaveProgress.value
        if (sw < 0.98f) {
            val fade = (1f - sw).coerceIn(0f, 1f)
            drawCircle(
                color = pal.synapseColor.copy(alpha = fade * 0.8f),
                radius = w * (0.24f + 0.30f * sw),
                center = Offset(cx, cy),
                style = Stroke(width = (w * 0.024f * fade).coerceAtLeast(1f)),
                blendMode = BlendMode.Screen
            )
        }

        // 2. Sculpted Stem / Collar with Cast Shadow
        val neckPath = Path().apply {
            moveTo(cx - w * 0.132f, cy + h * 0.23f)
            cubicTo(cx - w * 0.128f, cy + h * 0.36f, cx - w * 0.19f, cy + h * 0.43f, cx - w * 0.25f, h * 0.99f)
            lineTo(cx + w * 0.25f, h * 0.99f)
            cubicTo(cx + w * 0.19f, cy + h * 0.43f, cx + w * 0.128f, cy + h * 0.36f, cx + w * 0.132f, cy + h * 0.23f)
            close()
        }
        drawPath(
            path = neckPath,
            brush = Brush.verticalGradient(listOf(pal.deep, pal.neckMid, pal.neckLight), cy + h * 0.24f, h)
        )
        drawPath(
            path = neckPath,
            color = pal.outline,
            style = Stroke(width = (w * 0.016f).coerceAtLeast(1.2f), join = StrokeJoin.Round)
        )

        // 3. Sculpted Dual-Hemisphere Silhouette
        val brainPath = Path().apply {
            moveTo(cx, cy - h * 0.26f)
            cubicTo(cx + w * 0.07f, cy - h * 0.385f, cx + w * 0.285f, cy - h * 0.375f, cx + w * 0.345f, cy - h * 0.20f)
            cubicTo(cx + w * 0.465f, cy - h * 0.14f, cx + w * 0.475f, cy + h * 0.08f, cx + w * 0.365f, cy + h * 0.165f)
            cubicTo(cx + w * 0.355f, cy + h * 0.285f, cx + w * 0.22f, cy + h * 0.335f, cx + w * 0.11f, cy + h * 0.295f)
            cubicTo(cx + w * 0.04f, cy + h * 0.335f, cx - w * 0.04f, cy + h * 0.335f, cx - w * 0.11f, cy + h * 0.295f)
            cubicTo(cx - w * 0.22f, cy + h * 0.335f, cx - w * 0.355f, cy + h * 0.285f, cx - w * 0.365f, cy + h * 0.165f)
            cubicTo(cx - w * 0.475f, cy + h * 0.08f, cx - w * 0.465f, cy - h * 0.14f, cx - w * 0.345f, cy - h * 0.20f)
            cubicTo(cx - w * 0.285f, cy - h * 0.375f, cx - w * 0.07f, cy - h * 0.385f, cx, cy - h * 0.26f)
            close()
        }

        drawPath(
            path = brainPath,
            brush = Brush.radialGradient(
                colors = listOf(pal.specTop, pal.hi, pal.mid, pal.shadow, pal.deep),
                center = Offset(cx - w * 0.13f, cy - h * 0.19f),
                radius = (w * 0.64f).coerceAtLeast(1f)
            )
        )

        // 4. Clipped Cortical Gyri, Subsurface Bounce, Traveling Electric Synapses & Specular Rim
        clipPath(brainPath) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(pal.glowColor.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(cx, cy + h * 0.27f),
                    radius = (w * 0.38f).coerceAtLeast(1f)
                ),
                radius = w * 0.38f,
                center = Offset(cx, cy + h * 0.27f)
            )

            val folds = listOf(
                Path().apply {
                    moveTo(cx, cy - h * 0.28f)
                    cubicTo(cx - w * 0.015f, cy - h * 0.20f, cx + w * 0.015f, cy - h * 0.15f, cx, cy - h * 0.09f)
                },
                Path().apply {
                    moveTo(cx - w * 0.28f, cy - h * 0.23f)
                    cubicTo(cx - w * 0.19f, cy - h * 0.29f, cx - w * 0.14f, cy - h * 0.14f, cx - w * 0.06f, cy - h * 0.19f)
                },
                Path().apply {
                    moveTo(cx + w * 0.28f, cy - h * 0.23f)
                    cubicTo(cx + w * 0.19f, cy - h * 0.29f, cx + w * 0.14f, cy - h * 0.14f, cx + w * 0.06f, cy - h * 0.19f)
                },
                Path().apply {
                    moveTo(cx - w * 0.41f, cy - h * 0.08f)
                    cubicTo(cx - w * 0.30f, cy - h * 0.12f, cx - w * 0.28f, cy + h * 0.02f, cx - w * 0.37f, cy + h * 0.09f)
                },
                Path().apply {
                    moveTo(cx + w * 0.41f, cy - h * 0.08f)
                    cubicTo(cx + w * 0.30f, cy - h * 0.12f, cx + w * 0.28f, cy + h * 0.02f, cx + w * 0.37f, cy + h * 0.09f)
                },
                Path().apply {
                    moveTo(cx - w * 0.31f, cy + h * 0.20f)
                    quadraticTo(cx - w * 0.22f, cy + h * 0.16f, cx - w * 0.17f, cy + h * 0.26f)
                },
                Path().apply {
                    moveTo(cx + w * 0.31f, cy + h * 0.20f)
                    quadraticTo(cx + w * 0.22f, cy + h * 0.16f, cx + w * 0.17f, cy + h * 0.26f)
                }
            )

            for (fold in folds) {
                drawPath(
                    path = fold,
                    color = pal.deep.copy(alpha = if (mood == BrainMoodState.ROTTEN_SAD) 0.65f else 0.45f),
                    style = Stroke(width = w * 0.038f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = fold,
                    color = pal.specTop.copy(alpha = if (mood == BrainMoodState.ROTTEN_SAD) 0.28f else 0.56f),
                    style = Stroke(width = w * 0.018f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = fold,
                    color = pal.outline.copy(alpha = if (mood == BrainMoodState.ROTTEN_SAD) 0.72f else 0.50f),
                    style = Stroke(width = w * 0.011f, cap = StrokeCap.Round)
                )
            }

            if (mood == BrainMoodState.FOCUSED_GOOD || mood == BrainMoodState.RADIANT_HAPPY) {
                val leftSynapse = Path().apply {
                    moveTo(cx - w * 0.31f, cy - h * 0.18f)
                    quadraticTo(cx - w * 0.18f, cy - h * 0.28f, cx - w * 0.06f, cy - h * 0.17f)
                }
                val rightSynapse = Path().apply {
                    moveTo(cx + w * 0.31f, cy - h * 0.18f)
                    quadraticTo(cx + w * 0.18f, cy - h * 0.28f, cx + w * 0.06f, cy - h * 0.17f)
                }
                val synAlpha = 0.35f + 0.35f * sin(fxCycle * PI * 2.0).toFloat()
                drawPath(leftSynapse, pal.synapseColor.copy(alpha = synAlpha), style = Stroke(w * 0.012f, cap = StrokeCap.Round), blendMode = BlendMode.Screen)
                drawPath(rightSynapse, pal.synapseColor.copy(alpha = synAlpha), style = Stroke(w * 0.012f, cap = StrokeCap.Round), blendMode = BlendMode.Screen)

                val sparkX1 = cx - w * 0.30f + w * 0.24f * fxCycle
                val sparkY1 = cy - h * 0.18f - sin(fxCycle * PI).toFloat() * h * 0.08f
                val sparkX2 = cx + w * 0.30f - w * 0.24f * ((fxCycle + 0.5f) % 1f)
                val sparkY2 = cy - h * 0.18f - sin(((fxCycle + 0.5f) % 1f) * PI).toFloat() * h * 0.08f

                drawCircle(
                    brush = Brush.radialGradient(listOf(Color.White, pal.synapseColor, Color.Transparent), Offset(sparkX1, sparkY1), (w * 0.075f).coerceAtLeast(1f)),
                    radius = w * 0.075f,
                    center = Offset(sparkX1, sparkY1),
                    blendMode = BlendMode.Screen
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color.White, pal.glowColor, Color.Transparent), Offset(sparkX2, sparkY2), (w * 0.070f).coerceAtLeast(1f)),
                    radius = w * 0.070f,
                    center = Offset(sparkX2, sparkY2),
                    blendMode = BlendMode.Screen
                )
            }

            if (mood == BrainMoodState.ROTTEN_SAD) {
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0x554E5438), Color.Transparent), Offset(cx - w * 0.24f, cy - h * 0.17f), (w * 0.11f).coerceAtLeast(1f)),
                    radius = w * 0.11f,
                    center = Offset(cx - w * 0.24f, cy - h * 0.17f)
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0x554E5438), Color.Transparent), Offset(cx + w * 0.26f, cy + h * 0.10f), (w * 0.12f).coerceAtLeast(1f)),
                    radius = w * 0.12f,
                    center = Offset(cx + w * 0.26f, cy + h * 0.10f)
                )
            }

            drawArc(
                color = Color.White.copy(alpha = if (mood == BrainMoodState.ROTTEN_SAD) 0.18f else 0.50f),
                startAngle = 192f,
                sweepAngle = 104f,
                useCenter = false,
                topLeft = Offset(cx - w * 0.35f, cy - h * 0.31f),
                size = Size(w * 0.32f, h * 0.28f),
                style = Stroke(width = w * 0.020f, cap = StrokeCap.Round)
            )
            drawArc(
                color = Color.White.copy(alpha = if (mood == BrainMoodState.ROTTEN_SAD) 0.14f else 0.40f),
                startAngle = 245f,
                sweepAngle = 98f,
                useCenter = false,
                topLeft = Offset(cx + w * 0.03f, cy - h * 0.31f),
                size = Size(w * 0.32f, h * 0.28f),
                style = Stroke(width = w * 0.020f, cap = StrokeCap.Round)
            )
        }

        drawPath(
            path = brainPath,
            color = pal.outline,
            style = Stroke(width = (w * 0.016f).coerceAtLeast(1.3f), join = StrokeJoin.Round)
        )

        // 5. Studio Expressive Face (Gemstone Irises + Natural Blinking + Mood FX)
        val leftX = cx - w * 0.145f
        val rightX = cx + w * 0.145f
        val eyeY = cy + h * 0.018f

        when (mood) {
            BrainMoodState.RADIANT_HAPPY -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0x66FF3E81), Color.Transparent), Offset(leftX - w * 0.04f, eyeY + h * 0.09f), (w * 0.09f).coerceAtLeast(1f)),
                    radius = w * 0.09f,
                    center = Offset(leftX - w * 0.04f, eyeY + h * 0.09f)
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0x66FF3E81), Color.Transparent), Offset(rightX + w * 0.04f, eyeY + h * 0.09f), (w * 0.09f).coerceAtLeast(1f)),
                    radius = w * 0.09f,
                    center = Offset(rightX + w * 0.04f, eyeY + h * 0.09f)
                )

                scale(scaleX = 1f, scaleY = blinkScaleY, pivot = Offset(cx, eyeY)) {
                    drawComposeGlossyEye(leftX, eyeY, w * 0.077f, pal.outline, Color(0xFF38BDF8), Color(0xFF0F172A), sparkling = true)
                    drawComposeGlossyEye(rightX, eyeY, w * 0.077f, pal.outline, Color(0xFF38BDF8), Color(0xFF0F172A), sparkling = true)
                }

                val smile = Path().apply {
                    moveTo(cx - w * 0.115f, cy + h * 0.135f)
                    cubicTo(cx - w * 0.06f, cy + h * 0.155f, cx + w * 0.06f, cy + h * 0.155f, cx + w * 0.115f, cy + h * 0.135f)
                    cubicTo(cx + w * 0.095f, cy + h * 0.255f, cx - w * 0.095f, cy + h * 0.255f, cx - w * 0.115f, cy + h * 0.135f)
                    close()
                }
                drawPath(smile, color = Color(0xFF5A0F2E))
                clipPath(smile) {
                    drawOval(Color(0xFFFF7AA8), Offset(cx - w * 0.07f, cy + h * 0.185f), Size(w * 0.14f, h * 0.075f))
                    drawRoundRect(Color.White, Offset(cx - w * 0.08f, cy + h * 0.125f), Size(w * 0.16f, h * 0.038f), CornerRadius(w * 0.02f, w * 0.02f))
                }
                drawPath(smile, color = pal.outline, style = Stroke(width = w * 0.015f))

                val starPulse = 0.72f + 0.35f * sin(fxCycle * PI * 2.0).toFloat()
                drawComposeSparkleStar(cx - w * 0.37f, cy - h * 0.27f, w * 0.062f * starPulse, Color(0xFFFDE047))
                drawComposeSparkleStar(cx + w * 0.38f, cy - h * 0.24f, w * 0.050f * (1.35f - starPulse * 0.4f), Color.White)
                drawComposeSparkleStar(cx + w * 0.39f, cy + h * 0.20f, w * 0.042f * starPulse, AppColors.MintGlow)
            }

            BrainMoodState.FOCUSED_GOOD -> {
                scale(scaleX = 1f, scaleY = blinkScaleY, pivot = Offset(cx, eyeY)) {
                    drawComposeGlossyEye(leftX, eyeY, w * 0.071f, pal.outline, Color(0xFF6366F1), Color(0xFF1E1B4B), sparkling = false)
                    drawComposeGlossyEye(rightX, eyeY, w * 0.071f, pal.outline, Color(0xFF6366F1), Color(0xFF1E1B4B), sparkling = false)
                }

                drawArc(pal.outline, 200f, 140f, false, Offset(leftX - w * 0.075f, eyeY - h * 0.125f), Size(w * 0.15f, h * 0.08f), style = Stroke(w * 0.020f, cap = StrokeCap.Round))
                drawArc(pal.outline, 200f, 140f, false, Offset(rightX - w * 0.075f, eyeY - h * 0.125f), Size(w * 0.15f, h * 0.08f), style = Stroke(w * 0.020f, cap = StrokeCap.Round))

                val grin = Path().apply {
                    moveTo(cx - w * 0.095f, cy + h * 0.155f)
                    quadraticTo(cx, cy + h * 0.235f, cx + w * 0.095f, cy + h * 0.155f)
                }
                drawPath(grin, color = pal.outline, style = Stroke(width = w * 0.020f, cap = StrokeCap.Round))

                val sPulse = 0.78f + 0.3f * sin(fxCycle * PI * 2.0).toFloat()
                drawComposeSparkleStar(cx + w * 0.36f, cy - h * 0.26f, w * 0.048f * sPulse, AppColors.CyberCyan)
            }

            BrainMoodState.TIRED_SLIPPING -> {
                drawOval(Color(0x554A2C3B), Offset(leftX - w * 0.095f, eyeY + h * 0.02f), Size(w * 0.19f, h * 0.095f))
                drawOval(Color(0x554A2C3B), Offset(rightX - w * 0.095f, eyeY + h * 0.02f), Size(w * 0.19f, h * 0.095f))

                scale(scaleX = 1f, scaleY = blinkScaleY.coerceAtLeast(0.18f), pivot = Offset(cx, eyeY)) {
                    drawComposeHeavyEye(leftX, eyeY, w * 0.084f, h * 0.056f, pal.mid, pal.shadow, pal.outline, isRotten = false)
                    drawComposeHeavyEye(rightX, eyeY, w * 0.084f, h * 0.056f, pal.mid, pal.shadow, pal.outline, isRotten = false)
                }

                drawLine(pal.outline, Offset(leftX - w * 0.085f, eyeY - h * 0.058f), Offset(leftX + w * 0.065f, eyeY - h * 0.098f), w * 0.019f, StrokeCap.Round)
                drawLine(pal.outline, Offset(rightX - w * 0.065f, eyeY - h * 0.098f), Offset(rightX + w * 0.085f, eyeY - h * 0.058f), w * 0.019f, StrokeCap.Round)

                val mouth = Path().apply {
                    moveTo(cx - w * 0.088f, cy + h * 0.185f)
                    quadraticTo(cx - w * 0.03f, cy + h * 0.158f, cx, cy + h * 0.182f)
                    quadraticTo(cx + w * 0.03f, cy + h * 0.205f, cx + w * 0.088f, cy + h * 0.178f)
                }
                drawPath(mouth, color = pal.outline, style = Stroke(width = w * 0.019f, cap = StrokeCap.Round))

                val dropY = cy - h * 0.21f + h * 0.09f * fxCycle
                val dropAlpha = (1f - fxCycle * 0.7f).coerceIn(0.15f, 1f)
                val r = w * 0.048f
                val dropPath = Path().apply {
                    moveTo(cx + w * 0.31f, dropY)
                    cubicTo(cx + w * 0.31f + r, dropY + r * 1.1f, cx + w * 0.31f + r, dropY + r * 1.9f, cx + w * 0.31f, dropY + r * 1.95f)
                    cubicTo(cx + w * 0.31f - r, dropY + r * 1.9f, cx + w * 0.31f - r, dropY + r * 1.1f, cx + w * 0.31f, dropY)
                    close()
                }
                drawPath(dropPath, color = AppColors.CyberCyan.copy(alpha = dropAlpha))
                drawCircle(Color.White.copy(alpha = dropAlpha), r * 0.22f, Offset(cx + w * 0.31f - r * 0.22f, dropY + r * 1.2f))
            }

            BrainMoodState.ROTTEN_SAD -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xB84D2936), Color.Transparent), Offset(leftX, eyeY + h * 0.055f), (w * 0.135f).coerceAtLeast(1f)),
                    radius = w * 0.135f,
                    center = Offset(leftX, eyeY + h * 0.055f)
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xB84D2936), Color.Transparent), Offset(rightX, eyeY + h * 0.055f), (w * 0.135f).coerceAtLeast(1f)),
                    radius = w * 0.135f,
                    center = Offset(rightX, eyeY + h * 0.055f)
                )

                drawArc(pal.outline.copy(alpha = 0.7f), 14f, 152f, false, Offset(leftX - w * 0.105f, eyeY + h * 0.02f), Size(w * 0.195f, h * 0.095f), style = Stroke(w * 0.012f, cap = StrokeCap.Round))
                drawArc(pal.outline.copy(alpha = 0.7f), 14f, 152f, false, Offset(rightX - w * 0.09f, eyeY + h * 0.02f), Size(w * 0.195f, h * 0.095f), style = Stroke(w * 0.012f, cap = StrokeCap.Round))

                scale(scaleX = 1f, scaleY = blinkScaleY.coerceAtLeast(0.20f), pivot = Offset(cx, eyeY + h * 0.01f)) {
                    drawComposeHeavyEye(leftX, eyeY + h * 0.012f, w * 0.096f, h * 0.062f, pal.mid, pal.shadow, pal.outline, isRotten = true)
                    drawComposeHeavyEye(rightX, eyeY + h * 0.012f, w * 0.096f, h * 0.062f, pal.mid, pal.shadow, pal.outline, isRotten = true)
                }

                val frown = Path().apply {
                    moveTo(cx - w * 0.115f, cy + h * 0.215f)
                    cubicTo(cx - w * 0.045f, cy + h * 0.145f, cx + w * 0.045f, cy + h * 0.145f, cx + w * 0.115f, cy + h * 0.215f)
                }
                drawPath(frown, color = pal.outline, style = Stroke(width = w * 0.022f, cap = StrokeCap.Round))

                val wispY = cy - h * 0.24f - h * 0.14f * fxCycle
                val wispAlpha = sin(fxCycle * PI).toFloat().coerceIn(0f, 1f) * 0.48f
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFF9F1239).copy(alpha = wispAlpha), Color.Transparent), Offset(cx - w * 0.20f, wispY), (w * 0.08f).coerceAtLeast(1f)),
                    radius = w * 0.08f,
                    center = Offset(cx - w * 0.20f, wispY)
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFF78716C).copy(alpha = wispAlpha), Color.Transparent), Offset(cx + w * 0.22f, wispY + h * 0.04f), (w * 0.07f).coerceAtLeast(1f)),
                    radius = w * 0.07f,
                    center = Offset(cx + w * 0.22f, wispY + h * 0.04f)
                )
            }
        }
    }
}

private fun DrawScope.drawComposeGlossyEye(
    x: Float,
    y: Float,
    r: Float,
    outline: Color,
    irisLight: Color,
    irisDark: Color,
    sparkling: Boolean
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, Color(0xFFF1F5F9), Color(0xFFCBD5E1)),
            center = Offset(x - r * 0.2f, y - r * 0.2f),
            radius = (r * 1.1f).coerceAtLeast(1f)
        ),
        radius = r,
        center = Offset(x, y)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(irisLight, irisDark, Color(0xFF090B12)),
            center = Offset(x, y + r * 0.18f),
            radius = (r * 0.78f).coerceAtLeast(1f)
        ),
        radius = r * 0.74f,
        center = Offset(x, y)
    )
    drawCircle(Color(0xFF090B12), r * 0.44f, Offset(x, y))
    drawOval(Color.White, Offset(x - r * 0.50f, y - r * 0.52f), Size(r * 0.46f, r * 0.40f))
    if (sparkling) {
        drawCircle(Color.White, r * 0.16f, Offset(x + r * 0.26f, y + r * 0.26f))
    }
    drawCircle(outline, r, Offset(x, y), style = Stroke(width = r * 0.20f))
}

private fun DrawScope.drawComposeHeavyEye(
    x: Float,
    y: Float,
    rx: Float,
    ry: Float,
    lidMid: Color,
    lidShadow: Color,
    outline: Color,
    isRotten: Boolean
) {
    val topLeft = Offset(x - rx, y - ry)
    val ovalSize = Size(rx * 2f, ry * 2f)

    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                if (isRotten) Color(0xFFEDE2DA) else Color(0xFFFBF8FA),
                if (isRotten) Color(0xFFD9B8B4) else Color(0xFFE2D8DF)
            ),
            center = Offset(x, y),
            radius = (rx * 1.05f).coerceAtLeast(1f)
        ),
        topLeft = topLeft,
        size = ovalSize
    )
    drawCircle(if (isRotten) Color(0xFF453A36) else Color(0xFF3F3D56), ry * 0.60f, Offset(x, y + ry * 0.14f))
    drawCircle(Color(0xFF141012), ry * 0.35f, Offset(x, y + ry * 0.15f))
    drawCircle(Color.White.copy(alpha = 0.75f), ry * 0.15f, Offset(x - ry * 0.18f, y + ry * 0.04f))

    val lidCutY = if (isRotten) y + ry * 0.12f else y - ry * 0.10f
    val lidPath = Path().apply {
        moveTo(x - rx, y)
        cubicTo(x - rx, y - ry * 1.25f, x + rx, y - ry * 1.25f, x + rx, y)
        lineTo(x + rx, lidCutY)
        quadraticTo(x, lidCutY + ry * (if (isRotten) 0.30f else 0.12f), x - rx, lidCutY)
        close()
    }
    drawPath(lidPath, brush = Brush.verticalGradient(listOf(lidMid, lidShadow), y - ry, lidCutY + ry * 0.25f))
    drawOval(outline, topLeft, ovalSize, style = Stroke(width = rx * 0.16f))

    val lidEdge = Path().apply {
        moveTo(x - rx * 1.04f, lidCutY)
        quadraticTo(x, lidCutY + ry * (if (isRotten) 0.30f else 0.12f), x + rx * 1.04f, lidCutY)
    }
    drawPath(lidEdge, color = outline, style = Stroke(width = rx * 0.19f, cap = StrokeCap.Round))
}

private fun DrawScope.drawComposeSparkleStar(cx: Float, cy: Float, r: Float, color: Color) {
    drawCircle(
        brush = Brush.radialGradient(listOf(color.copy(alpha = 0.55f), Color.Transparent), Offset(cx, cy), (r * 1.3f).coerceAtLeast(1f)),
        radius = r * 1.3f,
        center = Offset(cx, cy),
        blendMode = BlendMode.Screen
    )
    val star = Path().apply {
        moveTo(cx, cy - r)
        quadraticTo(cx, cy, cx + r, cy)
        quadraticTo(cx, cy, cx, cy + r)
        quadraticTo(cx, cy, cx - r, cy)
        quadraticTo(cx, cy, cx, cy - r)
        close()
    }
    drawPath(star, color = color)
}

private data class BrainComposePalette(
    val specTop: Color,
    val hi: Color,
    val mid: Color,
    val shadow: Color,
    val deep: Color,
    val outline: Color,
    val neckLight: Color,
    val neckMid: Color,
    val glowColor: Color,
    val synapseColor: Color
)

// ============================================================================
// 2. AAA STUDIO-GRADE 3D DARK KNIGHT SENTINEL (Kept Intact)
// ============================================================================
@Composable
fun DarkKnight3DCanvas(
    stage: CharacterStage,
    modifier: Modifier = Modifier,
    animateStudioLight: Boolean = false
) {
    val primary = Color(stage.primaryColorHex)
    val secondary = Color(stage.secondaryColorHex)
    val capeBase = Color(stage.capeColorHex)

    val hoverY: Float
    val pulsePhase: Float
    val sheenCycle: Float
    if (animateStudioLight) {
        val infinite = rememberInfiniteTransition(label = "knightStudio3D")
        val y by infinite.animateFloat(
            initialValue = -4.5f,
            targetValue = 4.5f,
            animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "knightFloat"
        )
        val p by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "knightPulse"
        )
        val sheen by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
            label = "knightSheen"
        )
        hoverY = y
        pulsePhase = p
        sheenCycle = sheen
    } else {
        hoverY = 0f
        pulsePhase = 0.6f
        sheenCycle = 0.25f
    }

    Canvas(modifier = modifier.graphicsLayer { translationY = hoverY }) {
        val w = size.width
        val h = size.height
        val cx = w * 0.50f
        val cy = h * 0.56f
        val tier = stage.stageNumber
        val billow = (pulsePhase - 0.5f) * w * 0.032f

        val auraRadius = (w * (0.48f + pulsePhase * 0.04f)).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primary.copy(alpha = (0.34f + tier * 0.04f).coerceAtMost(0.62f)),
                    secondary.copy(alpha = 0.16f),
                    Color.Transparent
                ),
                center = Offset(cx, cy - h * 0.10f),
                radius = auraRadius
            ),
            radius = auraRadius,
            center = Offset(cx, cy - h * 0.10f),
            blendMode = BlendMode.Screen
        )

        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.34f), Color.Transparent),
                center = Offset(cx, h * 0.92f),
                radius = (w * 0.42f).coerceAtLeast(1f)
            ),
            topLeft = Offset(cx - w * 0.42f, h * 0.84f),
            size = Size(w * 0.84f, h * 0.15f)
        )

        if (tier >= 6) {
            rotate(degrees = sheenCycle * 360f, pivot = Offset(cx, cy - h * 0.06f)) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(AppColors.SolarGold, primary, Color.Transparent, AppColors.MintGlow, AppColors.SolarGold)
                    ),
                    radius = w * 0.44f,
                    center = Offset(cx, cy - h * 0.06f),
                    style = Stroke(width = 2.4.dp.toPx())
                )
            }
        }

        val capeSpread = if (tier >= 4) 0.47f else 0.39f
        val capeOuter = Path().apply {
            moveTo(cx - w * 0.24f, cy - h * 0.17f)
            lineTo(cx + w * 0.24f, cy - h * 0.17f)
            cubicTo(
                cx + w * 0.38f + billow, cy + h * 0.02f,
                cx + w * capeSpread + billow, cy + h * 0.24f,
                cx + w * (capeSpread - 0.01f) + billow, cy + h * 0.37f
            )
            quadraticTo(cx + w * 0.28f, cy + h * 0.29f, cx + w * 0.18f, cy + h * 0.39f)
            quadraticTo(cx + w * 0.08f, cy + h * 0.31f, cx, cy + h * 0.36f)
            quadraticTo(cx - w * 0.08f, cy + h * 0.31f, cx - w * 0.18f, cy + h * 0.39f)
            quadraticTo(cx - w * 0.28f, cy + h * 0.29f, cx - w * (capeSpread - 0.01f) - billow, cy + h * 0.37f)
            cubicTo(
                cx - w * capeSpread - billow, cy + h * 0.24f,
                cx - w * 0.38f - billow, cy + h * 0.02f,
                cx - w * 0.24f, cy - h * 0.17f
            )
            close()
        }
        drawPath(
            path = capeOuter,
            brush = Brush.verticalGradient(listOf(capeBase, Color(0xFF0A0F1A), Color(0xFF030509)), cy - h * 0.18f, cy + h * 0.40f)
        )
        drawLine(primary.copy(alpha = 0.25f), Offset(cx - w * 0.23f, cy - h * 0.10f), Offset(cx - w * 0.34f - billow * 0.6f, cy + h * 0.31f), 2.dp.toPx())
        drawLine(secondary.copy(alpha = 0.22f), Offset(cx + w * 0.23f, cy - h * 0.10f), Offset(cx + w * 0.34f + billow * 0.6f, cy + h * 0.31f), 2.dp.toPx())
        drawPath(
            path = capeOuter,
            brush = Brush.linearGradient(listOf(primary.copy(alpha = 0.78f), Color.Transparent, secondary.copy(alpha = 0.68f)), Offset(0f, cy - h * 0.16f), Offset(w, cy + h * 0.36f)),
            style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
        )

        if (tier >= 3) {
            val collar = Path().apply {
                moveTo(cx - w * 0.25f, cy - h * 0.12f)
                lineTo(cx - w * 0.20f, cy - h * 0.28f)
                lineTo(cx, cy - h * 0.23f)
                lineTo(cx + w * 0.20f, cy - h * 0.28f)
                lineTo(cx + w * 0.25f, cy - h * 0.12f)
                close()
            }
            drawPath(collar, brush = Brush.verticalGradient(listOf(Color(0xFF28354D), Color(0xFF0A0F1A))))
            drawPath(collar, color = primary.copy(alpha = 0.65f), style = Stroke(width = 1.3.dp.toPx()))
        }

        val neckW = w * 0.09f
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFF0E1524), Color(0xFF26334A), Color(0xFF0B101C))),
            topLeft = Offset(cx - neckW, cy - h * 0.23f),
            size = Size(neckW * 2f, h * 0.09f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        for (rib in 0..2) {
            val ry = cy - h * (0.205f - rib * 0.022f)
            drawLine(Color.White.copy(alpha = 0.18f), Offset(cx - neckW * 0.8f, ry), Offset(cx + neckW * 0.8f, ry), 1.dp.toPx())
        }

        val shoulderHalf = w * (0.26f + tier * 0.010f)
        val waistHalf = w * 0.145f
        val torsoBase = Path().apply {
            moveTo(cx - shoulderHalf, cy - h * 0.14f)
            lineTo(cx - w * 0.12f, cy - h * 0.20f)
            lineTo(cx + w * 0.12f, cy - h * 0.20f)
            lineTo(cx + shoulderHalf, cy - h * 0.14f)
            lineTo(cx + waistHalf, cy + h * 0.24f)
            lineTo(cx, cy + h * 0.31f)
            lineTo(cx - waistHalf, cy + h * 0.24f)
            close()
        }
        drawPath(
            path = torsoBase,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF3E506E), Color(0xFF1A2438), Color(0xFF090D16)),
                start = Offset(cx - shoulderHalf, cy - h * 0.20f),
                end = Offset(cx + shoulderHalf, cy + h * 0.30f)
            )
        )

        clipPath(torsoBase) {
            val leftPec = Path().apply {
                moveTo(cx - w * 0.014f, cy - h * 0.145f)
                lineTo(cx - shoulderHalf * 0.78f, cy - h * 0.12f)
                lineTo(cx - shoulderHalf * 0.66f, cy + h * 0.025f)
                lineTo(cx - w * 0.014f, cy + h * 0.048f)
                close()
            }
            val rightPec = Path().apply {
                moveTo(cx + w * 0.014f, cy - h * 0.145f)
                lineTo(cx + shoulderHalf * 0.78f, cy - h * 0.12f)
                lineTo(cx + shoulderHalf * 0.66f, cy + h * 0.025f)
                lineTo(cx + w * 0.014f, cy + h * 0.048f)
                close()
            }
            drawPath(leftPec, brush = Brush.linearGradient(listOf(Color(0xFF5D7291), Color(0xFF233047))))
            drawPath(rightPec, brush = Brush.linearGradient(listOf(Color(0xFF354663), Color(0xFF101829))))
            drawPath(leftPec, color = Color.White.copy(alpha = 0.28f), style = Stroke(width = 1.dp.toPx()))
            drawPath(rightPec, color = primary.copy(alpha = 0.35f), style = Stroke(width = 1.dp.toPx()))

            for (seg in 0..2) {
                val topY = cy + h * (0.068f + seg * 0.052f)
                val segW = waistHalf * (0.82f - seg * 0.09f)
                val halfSegW = segW * 0.45f
                drawRoundRect(
                    brush = Brush.linearGradient(listOf(Color(0xFF475A78), Color(0xFF172033))),
                    topLeft = Offset(cx - segW, topY),
                    size = Size(halfSegW * 1.9f, h * 0.038f),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                drawRoundRect(
                    brush = Brush.linearGradient(listOf(Color(0xFF2E3C54), Color(0xFF0E1422))),
                    topLeft = Offset(cx + segW * 0.06f, topY),
                    size = Size(halfSegW * 1.9f, h * 0.038f),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
            }

            if (animateStudioLight) {
                val sweepX = cx - shoulderHalf * 1.6f + (shoulderHalf * 3.2f) * sheenCycle
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.22f), Color.Transparent),
                        start = Offset(sweepX - w * 0.08f, cy - h * 0.22f),
                        end = Offset(sweepX + w * 0.08f, cy + h * 0.32f)
                    ),
                    start = Offset(sweepX - w * 0.14f, cy - h * 0.24f),
                    end = Offset(sweepX + w * 0.14f, cy + h * 0.34f),
                    strokeWidth = w * 0.14f,
                    blendMode = BlendMode.Screen
                )
            }
        }

        drawPath(
            path = torsoBase,
            brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.62f), primary.copy(alpha = 0.90f))),
            style = Stroke(width = 1.7.dp.toPx(), join = StrokeJoin.Round)
        )

        if (tier >= 2) {
            val leftPauldron = Path().apply {
                moveTo(cx - shoulderHalf * 1.15f, cy - h * 0.08f)
                lineTo(cx - shoulderHalf * 0.56f, cy - h * 0.22f)
                lineTo(cx - shoulderHalf * 0.42f, cy - h * 0.02f)
                lineTo(cx - shoulderHalf * 0.96f, cy + h * 0.04f)
                close()
            }
            val rightPauldron = Path().apply {
                moveTo(cx + shoulderHalf * 1.15f, cy - h * 0.08f)
                lineTo(cx + shoulderHalf * 0.56f, cy - h * 0.22f)
                lineTo(cx + shoulderHalf * 0.42f, cy - h * 0.02f)
                lineTo(cx + shoulderHalf * 0.96f, cy + h * 0.04f)
                close()
            }
            val pBrushLeft = Brush.linearGradient(
                if (tier >= 5) listOf(AppColors.SolarGold, primary) else listOf(Color(0xFF647999), Color(0xFF172033))
            )
            val pBrushRight = Brush.linearGradient(
                if (tier >= 5) listOf(primary, AppColors.SolarGold) else listOf(Color(0xFF3E4F6B), Color(0xFF0D1422))
            )
            drawPath(leftPauldron, brush = pBrushLeft)
            drawPath(rightPauldron, brush = pBrushRight)
            drawPath(leftPauldron, color = primary.copy(alpha = 0.92f), style = Stroke(width = 1.3.dp.toPx()))
            drawPath(rightPauldron, color = primary.copy(alpha = 0.92f), style = Stroke(width = 1.3.dp.toPx()))
        }

        val crestCy = cy - h * 0.032f
        if (tier >= 3) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = 0.48f + pulsePhase * 0.2f), Color.Transparent),
                    center = Offset(cx, crestCy),
                    radius = (w * 0.17f).coerceAtLeast(1f)
                ),
                radius = w * 0.17f,
                center = Offset(cx, crestCy),
                blendMode = BlendMode.Screen
            )
        }
        val wingedEmblem = Path().apply {
            moveTo(cx, crestCy - h * 0.046f)
            lineTo(cx + w * 0.042f, crestCy - h * 0.015f)
            lineTo(cx + w * 0.155f, crestCy - h * 0.044f)
            lineTo(cx + w * 0.112f, crestCy + h * 0.022f)
            lineTo(cx + w * 0.048f, crestCy + h * 0.015f)
            lineTo(cx, crestCy + h * 0.058f)
            lineTo(cx - w * 0.048f, crestCy + h * 0.015f)
            lineTo(cx - w * 0.112f, crestCy + h * 0.022f)
            lineTo(cx - w * 0.155f, crestCy - h * 0.044f)
            lineTo(cx - w * 0.042f, crestCy - h * 0.015f)
            close()
        }
        drawPath(
            path = wingedEmblem,
            brush = if (tier >= 3) {
                Brush.radialGradient(listOf(Color.White, primary, secondary), Offset(cx, crestCy), (w * 0.16f).coerceAtLeast(1f))
            } else {
                Brush.linearGradient(listOf(Color(0xFF1E293B), Color(0xFF070A12)))
            }
        )
        drawPath(
            path = wingedEmblem,
            color = if (tier >= 5) AppColors.SolarGold else Color.White.copy(alpha = 0.85f),
            style = Stroke(width = 1.2.dp.toPx(), join = StrokeJoin.Round)
        )

        val beltY = cy + h * 0.232f
        val beltCol = if (tier >= 2) AppColors.SolarGold else Color(0xFF64748B)
        drawLine(beltCol, Offset(cx - waistHalf * 1.06f, beltY), Offset(cx + waistHalf * 1.06f, beltY), 3.6.dp.toPx(), StrokeCap.Round)
        listOf(-0.72f, -0.38f, 0.38f, 0.72f).forEach { factor ->
            drawRoundRect(
                color = Color(0xFF1E293B),
                topLeft = Offset(cx + waistHalf * factor - w * 0.022f, beltY - h * 0.018f),
                size = Size(w * 0.044f, h * 0.036f),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
            drawRoundRect(
                color = beltCol,
                topLeft = Offset(cx + waistHalf * factor - w * 0.022f, beltY - h * 0.018f),
                size = Size(w * 0.044f, h * 0.036f),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                style = Stroke(width = 0.9.dp.toPx())
            )
        }
        drawRoundRect(
            color = if (tier >= 5) Color.White else AppColors.SolarGold,
            topLeft = Offset(cx - w * 0.036f, beltY - h * 0.022f),
            size = Size(w * 0.072f, h * 0.044f),
            cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
        )

        val headTop = cy - h * 0.41f
        val headBot = cy - h * 0.175f
        val cowlPath = Path().apply {
            moveTo(cx - w * 0.128f, headTop + h * 0.058f)
            lineTo(cx - w * 0.152f, headTop - h * 0.095f)
            lineTo(cx - w * 0.074f, headTop + h * 0.014f)
            lineTo(cx, headTop - h * 0.012f)
            lineTo(cx + w * 0.074f, headTop + h * 0.014f)
            lineTo(cx + w * 0.152f, headTop - h * 0.095f)
            lineTo(cx + w * 0.128f, headTop + h * 0.058f)
            lineTo(cx + w * 0.122f, headBot - h * 0.042f)
            lineTo(cx + w * 0.062f, headBot + h * 0.016f)
            lineTo(cx, headBot + h * 0.032f)
            lineTo(cx - w * 0.062f, headBot + h * 0.016f)
            lineTo(cx - w * 0.122f, headBot - h * 0.042f)
            close()
        }
        drawPath(
            path = cowlPath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF4B5E7D), Color(0xFF151E30), Color(0xFF05070C)),
                start = Offset(cx - w * 0.14f, headTop),
                end = Offset(cx + w * 0.14f, headBot)
            )
        )

        val cowlKeyLight = Path().apply {
            moveTo(cx, headTop - h * 0.012f)
            lineTo(cx - w * 0.074f, headTop + h * 0.014f)
            lineTo(cx - w * 0.128f, headTop + h * 0.058f)
            lineTo(cx - w * 0.11f, headBot - h * 0.055f)
            lineTo(cx, headBot - h * 0.06f)
            close()
        }
        drawPath(cowlKeyLight, color = Color.White.copy(alpha = 0.10f))

        val jawPlate = Path().apply {
            moveTo(cx - w * 0.068f, headBot - h * 0.044f)
            lineTo(cx + w * 0.068f, headBot - h * 0.044f)
            lineTo(cx + w * 0.046f, headBot + h * 0.012f)
            lineTo(cx, headBot + h * 0.025f)
            lineTo(cx - w * 0.046f, headBot + h * 0.012f)
            close()
        }
        drawPath(jawPlate, brush = Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF141C2B)), headBot - h * 0.045f, headBot + h * 0.025f))
        if (tier >= 3) {
            drawPath(jawPlate, color = primary.copy(alpha = 0.20f))
        }
        drawPath(
            path = cowlPath,
            brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.65f), primary)),
            style = Stroke(width = 1.7.dp.toPx(), join = StrokeJoin.Round)
        )

        val eyeY = (headTop + headBot) * 0.50f
        val eyeGlowColor = if (tier >= 2) primary else AppColors.CyberCyan
        drawCircle(
            brush = Brush.radialGradient(listOf(eyeGlowColor.copy(alpha = 0.65f), Color.Transparent), Offset(cx - w * 0.055f, eyeY), (w * 0.065f).coerceAtLeast(1f)),
            radius = w * 0.065f,
            center = Offset(cx - w * 0.055f, eyeY),
            blendMode = BlendMode.Screen
        )
        drawCircle(
            brush = Brush.radialGradient(listOf(eyeGlowColor.copy(alpha = 0.65f), Color.Transparent), Offset(cx + w * 0.055f, eyeY), (w * 0.065f).coerceAtLeast(1f)),
            radius = w * 0.065f,
            center = Offset(cx + w * 0.055f, eyeY),
            blendMode = BlendMode.Screen
        )
        drawLine(Color.White, Offset(cx - w * 0.088f, eyeY - h * 0.012f), Offset(cx - w * 0.024f, eyeY + h * 0.008f), 3.0.dp.toPx(), StrokeCap.Round)
        drawLine(Color.White, Offset(cx + w * 0.088f, eyeY - h * 0.012f), Offset(cx + w * 0.024f, eyeY + h * 0.008f), 3.0.dp.toPx(), StrokeCap.Round)

        if (tier >= 4) {
            val leftG = Offset(cx - shoulderHalf * 1.04f, cy + h * 0.14f)
            val rightG = Offset(cx + shoulderHalf * 1.04f, cy + h * 0.14f)
            drawCircle(
                brush = Brush.radialGradient(listOf(Color.White, primary, Color.Transparent), leftG, (w * 0.105f).coerceAtLeast(1f)),
                radius = w * 0.105f,
                center = leftG,
                blendMode = BlendMode.Screen
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(Color.White, secondary, Color.Transparent), rightG, (w * 0.105f).coerceAtLeast(1f)),
                radius = w * 0.105f,
                center = rightG,
                blendMode = BlendMode.Screen
            )
            for (f in 0..2) {
                val dy = f * h * 0.036f
                drawLine(primary, Offset(leftG.x - w * 0.015f, leftG.y - dy), Offset(leftG.x - w * 0.078f, leftG.y - dy - h * 0.028f), 2.2.dp.toPx(), StrokeCap.Round)
                drawLine(secondary, Offset(rightG.x + w * 0.015f, rightG.y - dy), Offset(rightG.x + w * 0.078f, rightG.y - dy - h * 0.028f), 2.2.dp.toPx(), StrokeCap.Round)
            }
        }

        if (animateStudioLight) {
            for (i in 0..4) {
                val phase = (sheenCycle + i * 0.2f) % 1f
                val ex = cx + sin(i * 2.1 + phase * 3.0).toFloat() * w * 0.34f
                val ey = h * 0.88f - h * 0.72f * phase
                val ea = sin(phase * PI).toFloat().coerceIn(0f, 1f) * 0.75f
                drawCircle(
                    color = (if (i % 2 == 0) primary else AppColors.SolarGold).copy(alpha = ea),
                    radius = (2.2f + (i % 2)).dp.toPx(),
                    center = Offset(ex, ey),
                    blendMode = BlendMode.Screen
                )
            }
        }
    }
}

// ============================================================================
// 3. STUDIO 3D EXECUTION IGNITION REACTOR ORB (Kept Intact)
// ============================================================================
@Composable
fun ExecutionIgnitionOrbCanvas(
    progress: Float,
    accentColor: Color,
    isRunning: Boolean,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "ignitionOrb")
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isRunning) 4200 else 11000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gyroSpin"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isRunning) 1100 else 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "corePulse"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val baseR = size.minDimension * 0.43f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.45f),
                    AppColors.ElectricViolet.copy(alpha = 0.16f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = (baseR * 1.15f * pulse).coerceAtLeast(1f)
            ),
            radius = baseR * 1.15f * pulse,
            center = Offset(cx, cy),
            blendMode = BlendMode.Screen
        )

        rotate(degrees = spin, pivot = Offset(cx, cy)) {
            drawOval(
                brush = Brush.sweepGradient(listOf(accentColor, Color.Transparent, AppColors.MintGlow, Color.Transparent, accentColor)),
                topLeft = Offset(cx - baseR * 0.96f, cy - baseR * 0.36f),
                size = Size(baseR * 1.92f, baseR * 0.72f),
                style = Stroke(width = 2.dp.toPx())
            )
        }
        rotate(degrees = -spin * 0.75f + 60f, pivot = Offset(cx, cy)) {
            drawOval(
                brush = Brush.sweepGradient(listOf(AppColors.SolarGold, Color.Transparent, accentColor, Color.Transparent, AppColors.SolarGold)),
                topLeft = Offset(cx - baseR * 0.92f, cy - baseR * 0.34f),
                size = Size(baseR * 1.84f, baseR * 0.68f),
                style = Stroke(width = 1.6.dp.toPx())
            )
        }

        val strokeW = 7.dp.toPx()
        drawCircle(
            color = AppColors.BgCardElevated,
            radius = baseR * 0.86f,
            center = Offset(cx, cy),
            style = Stroke(width = strokeW)
        )
        drawArc(
            brush = Brush.sweepGradient(listOf(AppColors.MintGlow, accentColor, AppColors.SolarGold, AppColors.MintGlow)),
            startAngle = -90f,
            sweepAngle = 360f * progress.coerceIn(0f, 1f),
            useCenter = false,
            topLeft = Offset(cx - baseR * 0.86f, cy - baseR * 0.86f),
            size = Size(baseR * 1.72f, baseR * 1.72f),
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.25f), accentColor.copy(alpha = 0.28f), Color(0xFF0A101D)),
                center = Offset(cx - baseR * 0.16f, cy - baseR * 0.18f),
                radius = (baseR * 0.68f).coerceAtLeast(1f)
            ),
            radius = baseR * 0.68f,
            center = Offset(cx, cy)
        )

        val tipAngle = (-90.0 + 360.0 * progress.coerceIn(0f, 1f)) * (PI / 180.0)
        val tipX = cx + (cos(tipAngle) * baseR * 0.86f).toFloat()
        val tipY = cy + (sin(tipAngle) * baseR * 0.86f).toFloat()
        drawCircle(
            brush = Brush.radialGradient(listOf(Color.White, accentColor, Color.Transparent), Offset(tipX, tipY), 12.dp.toPx()),
            radius = 12.dp.toPx(),
            center = Offset(tipX, tipY),
            blendMode = BlendMode.Screen
        )
    }
}
