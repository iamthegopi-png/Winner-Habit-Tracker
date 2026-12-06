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
// 1. LIVE STUDIO-ANIMATED 3D BRAIN CHARACTER (Blinking, Breathing & Mood FX)
// ============================================================================
@Composable
fun StudioBrainAnimatedCanvas(
    mood: BrainMoodState,
    modifier: Modifier = Modifier,
    animateMotion: Boolean = true
) {
    val breathPhase: Float
    val blinkScaleY: Float
    val fxCycle: Float

    if (animateMotion) {
        val infinite = rememberInfiniteTransition(label = "studioBrainAnim")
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
                    durationMillis = 3800
                    1f at 0
                    1f at 3320
                    0.08f at 3460
                    1f at 3620
                    1f at 3800
                }
            ),
            label = "brainBlink"
        )
        val fx by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(2600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "brainFx"
        )
        breathPhase = breath
        blinkScaleY = blink
        fxCycle = fx
    } else {
        breathPhase = 0.5f
        blinkScaleY = 1f
        fxCycle = 0.35f
    }

    val squashX = 1f + (breathPhase - 0.5f) * 0.042f
    val stretchY = 1f - (breathPhase - 0.5f) * 0.042f
    val floatY = if (mood == BrainMoodState.ROTTEN_SAD) {
        (breathPhase - 0.5f) * 4f
    } else {
        -(breathPhase - 0.5f) * 9f
    }
    val tiltZ = if (mood == BrainMoodState.RADIANT_HAPPY) {
        (breathPhase - 0.5f) * 4.5f
    } else if (mood == BrainMoodState.ROTTEN_SAD) {
        -2.5f + (breathPhase - 0.5f) * 2.2f
    } else {
        0f
    }

    val (specTop, hi, mid, shadow, deep, outline, neckLight, neckMid, glowColor) = when (mood) {
        BrainMoodState.RADIANT_HAPPY -> BrainComposePalette(
            Color(0xFFFFE5F0), Color(0xFFFFAFCB), Color(0xFFFF6D9E), Color(0xFFC53266),
            Color(0xFF6A1436), Color(0xFF390A1E), Color(0xFFFFD8E6), Color(0xFFE07EA1),
            Color(0xFFFDE047)
        )
        BrainMoodState.FOCUSED_GOOD -> BrainComposePalette(
            Color(0xFFFCE7F3), Color(0xFFF9A8D4), Color(0xFFEC4899), Color(0xFF9D174D),
            Color(0xFF500724), Color(0xFF360B22), Color(0xFFF5C7DB), Color(0xFFB85C85),
            Color(0xFF38BDF8)
        )
        BrainMoodState.TIRED_SLIPPING -> BrainComposePalette(
            Color(0xFFEFE6EA), Color(0xFFD5C1C9), Color(0xFFA68B96), Color(0xFF6B535D),
            Color(0xFF3A2930), Color(0xFF261A1F), Color(0xFFD8C8CE), Color(0xFF8B737D),
            Color(0xFFF59E0B)
        )
        BrainMoodState.ROTTEN_SAD -> BrainComposePalette(
            Color(0xFFE5DFD4), Color(0xFFC5BDB0), Color(0xFF968D7E), Color(0xFF5B5248),
            Color(0xFF312B25), Color(0xFF1E1916), Color(0xFFCFC7BA), Color(0xFF756C61),
            Color(0xFFF43F5E)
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

        // 1. Studio Volumetric Ambient Halo
        val haloRadius = (w * (0.45f + breathPhase * 0.05f)).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    glowColor.copy(alpha = if (mood == BrainMoodState.RADIANT_HAPPY) 0.44f else 0.25f),
                    mid.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = Offset(cx, cy * 0.96f),
                radius = haloRadius
            ),
            radius = haloRadius,
            center = Offset(cx, cy * 0.96f),
            blendMode = BlendMode.Screen
        )

        // 2. Sculpted Neck & Shoulders
        val neckPath = Path().apply {
            moveTo(cx - w * 0.135f, cy + h * 0.23f)
            cubicTo(cx - w * 0.13f, cy + h * 0.36f, cx - w * 0.19f, cy + h * 0.43f, cx - w * 0.25f, h * 0.99f)
            lineTo(cx + w * 0.25f, h * 0.99f)
            cubicTo(cx + w * 0.19f, cy + h * 0.43f, cx + w * 0.13f, cy + h * 0.36f, cx + w * 0.135f, cy + h * 0.23f)
            close()
        }
        drawPath(
            path = neckPath,
            brush = Brush.verticalGradient(
                colors = listOf(deep, neckMid, neckLight),
                startY = cy + h * 0.24f,
                endY = h
            )
        )
        drawPath(
            path = neckPath,
            color = outline,
            style = Stroke(width = (w * 0.017f).coerceAtLeast(1.2f), join = StrokeJoin.Round)
        )

        // 3. Sculpted Dual-Hemisphere Silhouette
        val brainPath = Path().apply {
            moveTo(cx, cy - h * 0.26f)
            cubicTo(cx + w * 0.07f, cy - h * 0.38f, cx + w * 0.28f, cy - h * 0.37f, cx + w * 0.34f, cy - h * 0.20f)
            cubicTo(cx + w * 0.46f, cy - h * 0.14f, cx + w * 0.47f, cy + h * 0.08f, cx + w * 0.36f, cy + h * 0.16f)
            cubicTo(cx + w * 0.35f, cy + h * 0.28f, cx + w * 0.22f, cy + h * 0.33f, cx + w * 0.11f, cy + h * 0.29f)
            cubicTo(cx + w * 0.04f, cy + h * 0.33f, cx - w * 0.04f, cy + h * 0.33f, cx - w * 0.11f, cy + h * 0.29f)
            cubicTo(cx - w * 0.22f, cy + h * 0.33f, cx - w * 0.35f, cy + h * 0.28f, cx - w * 0.36f, cy + h * 0.16f)
            cubicTo(cx - w * 0.47f, cy + h * 0.08f, cx - w * 0.46f, cy - h * 0.14f, cx - w * 0.34f, cy - h * 0.20f)
            cubicTo(cx - w * 0.28f, cy - h * 0.37f, cx - w * 0.07f, cy - h * 0.38f, cx, cy - h * 0.26f)
            close()
        }

        // Base 3D Subsurface Fill
        drawPath(
            path = brainPath,
            brush = Brush.radialGradient(
                colors = listOf(specTop, hi, mid, shadow, deep),
                center = Offset(cx - w * 0.12f, cy - h * 0.18f),
                radius = (w * 0.62f).coerceAtLeast(1f)
            )
        )

        // 4. Clipped Internal 3D Gyri Folds, Bounce Light & Rim Specular
        clipPath(brainPath) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(cx, cy + h * 0.26f),
                    radius = (w * 0.36f).coerceAtLeast(1f)
                ),
                radius = w * 0.36f,
                center = Offset(cx, cy + h * 0.26f)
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
                // Soft deep crevice AO
                drawPath(
                    path = fold,
                    color = deep.copy(alpha = if (mood == BrainMoodState.ROTTEN_SAD) 0.62f else 0.42f),
                    style = Stroke(width = w * 0.038f, cap = StrokeCap.Round)
                )
                // Glossy top-left fold highlight
                drawPath(
                    path = fold,
                    color = specTop.copy(alpha = if (mood == BrainMoodState.ROTTEN_SAD) 0.28f else 0.52f),
                    style = Stroke(width = w * 0.018f, cap = StrokeCap.Round)
                )
                // Crisp sulcus center line
                drawPath(
                    path = fold,
                    color = outline.copy(alpha = if (mood == BrainMoodState.ROTTEN_SAD) 0.72f else 0.50f),
                    style = Stroke(width = w * 0.012f, cap = StrokeCap.Round)
                )
            }

            // Animated electric neural synapse pulse when Focused or Happy
            if (mood == BrainMoodState.FOCUSED_GOOD || mood == BrainMoodState.RADIANT_HAPPY) {
                val sparkX = cx - w * 0.26f + w * 0.52f * fxCycle
                val sparkY = cy - h * 0.21f + sin(fxCycle * PI * 2.0).toFloat() * h * 0.04f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, glowColor, Color.Transparent),
                        center = Offset(sparkX, sparkY),
                        radius = (w * 0.085f).coerceAtLeast(1f)
                    ),
                    radius = w * 0.085f,
                    center = Offset(sparkX, sparkY),
                    blendMode = BlendMode.Screen
                )
            }

            if (mood == BrainMoodState.ROTTEN_SAD) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x554E5438), Color.Transparent),
                        center = Offset(cx - w * 0.24f, cy - h * 0.17f),
                        radius = (w * 0.11f).coerceAtLeast(1f)
                    ),
                    radius = w * 0.11f,
                    center = Offset(cx - w * 0.24f, cy - h * 0.17f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x554E5438), Color.Transparent),
                        center = Offset(cx + w * 0.26f, cy + h * 0.10f),
                        radius = (w * 0.12f).coerceAtLeast(1f)
                    ),
                    radius = w * 0.12f,
                    center = Offset(cx + w * 0.26f, cy + h * 0.10f)
                )
            }

            // Upper-left & upper-right studio rim sheen
            drawArc(
                color = Color.White.copy(alpha = if (mood == BrainMoodState.ROTTEN_SAD) 0.18f else 0.44f),
                startAngle = 192f,
                sweepAngle = 104f,
                useCenter = false,
                topLeft = Offset(cx - w * 0.35f, cy - h * 0.31f),
                size = Size(w * 0.32f, h * 0.28f),
                style = Stroke(width = w * 0.020f, cap = StrokeCap.Round)
            )
            drawArc(
                color = Color.White.copy(alpha = if (mood == BrainMoodState.ROTTEN_SAD) 0.14f else 0.36f),
                startAngle = 245f,
                sweepAngle = 98f,
                useCenter = false,
                topLeft = Offset(cx + w * 0.03f, cy - h * 0.31f),
                size = Size(w * 0.32f, h * 0.28f),
                style = Stroke(width = w * 0.020f, cap = StrokeCap.Round)
            )
        }

        // Outer Brain Silhouette Contour
        drawPath(
            path = brainPath,
            color = outline,
            style = Stroke(width = (w * 0.018f).coerceAtLeast(1.3f), join = StrokeJoin.Round)
        )

        // 5. Expressive Eyes (With Natural Blinking) & Mood FX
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
                    drawComposeGlossyEye(leftX, eyeY, w * 0.075f, outline, Color(0xFF38BDF8), Color(0xFF0F172A), sparkling = true)
                    drawComposeGlossyEye(rightX, eyeY, w * 0.075f, outline, Color(0xFF38BDF8), Color(0xFF0F172A), sparkling = true)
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
                drawPath(smile, color = outline, style = Stroke(width = w * 0.015f))

                // Orbiting Twinkling Studio Stars
                val starPulse = 0.72f + 0.35f * sin(fxCycle * PI * 2.0).toFloat()
                drawComposeSparkleStar(cx - w * 0.37f, cy - h * 0.27f, w * 0.060f * starPulse, Color(0xFFFDE047))
                drawComposeSparkleStar(cx + w * 0.38f, cy - h * 0.24f, w * 0.048f * (1.35f - starPulse * 0.4f), Color.White)
                drawComposeSparkleStar(cx + w * 0.39f, cy + h * 0.20f, w * 0.040f * starPulse, AppColors.MintGlow)
            }

            BrainMoodState.FOCUSED_GOOD -> {
                scale(scaleX = 1f, scaleY = blinkScaleY, pivot = Offset(cx, eyeY)) {
                    drawComposeGlossyEye(leftX, eyeY, w * 0.069f, outline, Color(0xFF6366F1), Color(0xFF1E1B4B), sparkling = false)
                    drawComposeGlossyEye(rightX, eyeY, w * 0.069f, outline, Color(0xFF6366F1), Color(0xFF1E1B4B), sparkling = false)
                }

                drawArc(outline, 200f, 140f, false, Offset(leftX - w * 0.075f, eyeY - h * 0.125f), Size(w * 0.15f, h * 0.08f), style = Stroke(w * 0.020f, cap = StrokeCap.Round))
                drawArc(outline, 200f, 140f, false, Offset(rightX - w * 0.075f, eyeY - h * 0.125f), Size(w * 0.15f, h * 0.08f), style = Stroke(w * 0.020f, cap = StrokeCap.Round))

                val grin = Path().apply {
                    moveTo(cx - w * 0.095f, cy + h * 0.155f)
                    quadraticTo(cx, cy + h * 0.235f, cx + w * 0.095f, cy + h * 0.155f)
                }
                drawPath(grin, color = outline, style = Stroke(width = w * 0.020f, cap = StrokeCap.Round))

                val sPulse = 0.78f + 0.3f * sin(fxCycle * PI * 2.0).toFloat()
                drawComposeSparkleStar(cx + w * 0.36f, cy - h * 0.26f, w * 0.046f * sPulse, AppColors.CyberCyan)
            }

            BrainMoodState.TIRED_SLIPPING -> {
                drawOval(Color(0x554A2C3B), Offset(leftX - w * 0.095f, eyeY + h * 0.02f), Size(w * 0.19f, h * 0.095f))
                drawOval(Color(0x554A2C3B), Offset(rightX - w * 0.095f, eyeY + h * 0.02f), Size(w * 0.19f, h * 0.095f))

                scale(scaleX = 1f, scaleY = blinkScaleY.coerceAtLeast(0.18f), pivot = Offset(cx, eyeY)) {
                    drawComposeHeavyEye(leftX, eyeY, w * 0.084f, h * 0.056f, mid, shadow, outline, isRotten = false)
                    drawComposeHeavyEye(rightX, eyeY, w * 0.084f, h * 0.056f, mid, shadow, outline, isRotten = false)
                }

                drawLine(outline, Offset(leftX - w * 0.085f, eyeY - h * 0.058f), Offset(leftX + w * 0.065f, eyeY - h * 0.098f), w * 0.019f, StrokeCap.Round)
                drawLine(outline, Offset(rightX - w * 0.065f, eyeY - h * 0.098f), Offset(rightX + w * 0.085f, eyeY - h * 0.058f), w * 0.019f, StrokeCap.Round)

                val mouth = Path().apply {
                    moveTo(cx - w * 0.088f, cy + h * 0.185f)
                    quadraticTo(cx - w * 0.03f, cy + h * 0.158f, cx, cy + h * 0.182f)
                    quadraticTo(cx + w * 0.03f, cy + h * 0.205f, cx + w * 0.088f, cy + h * 0.178f)
                }
                drawPath(mouth, color = outline, style = Stroke(width = w * 0.019f, cap = StrokeCap.Round))

                // Animated sliding glossy sweat droplet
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
                // Deep sunken exhausted under-eye shadows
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

                // Double under-eye crease folds
                drawArc(outline.copy(alpha = 0.7f), 14f, 152f, false, Offset(leftX - w * 0.105f, eyeY + h * 0.02f), Size(w * 0.195f, h * 0.095f), style = Stroke(w * 0.012f, cap = StrokeCap.Round))
                drawArc(outline.copy(alpha = 0.7f), 14f, 152f, false, Offset(rightX - w * 0.09f, eyeY + h * 0.02f), Size(w * 0.195f, h * 0.095f), style = Stroke(w * 0.012f, cap = StrokeCap.Round))

                scale(scaleX = 1f, scaleY = blinkScaleY.coerceAtLeast(0.20f), pivot = Offset(cx, eyeY + h * 0.01f)) {
                    drawComposeHeavyEye(leftX, eyeY + h * 0.012f, w * 0.096f, h * 0.062f, mid, shadow, outline, isRotten = true)
                    drawComposeHeavyEye(rightX, eyeY + h * 0.012f, w * 0.096f, h * 0.062f, mid, shadow, outline, isRotten = true)
                }

                val frown = Path().apply {
                    moveTo(cx - w * 0.115f, cy + h * 0.215f)
                    cubicTo(cx - w * 0.045f, cy + h * 0.145f, cx + w * 0.045f, cy + h * 0.145f, cx + w * 0.115f, cy + h * 0.215f)
                }
                drawPath(frown, color = outline, style = Stroke(width = w * 0.022f, cap = StrokeCap.Round))

                // Drifting gloomy exhaustion wisps rising upward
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
    val glowColor: Color
)

// ============================================================================
// 2. AAA STUDIO-GRADE 3D DARK KNIGHT SENTINEL (3-Point Lighting + Cape Billow)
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

        // 1. Studio Volumetric Spotlight Backdrop & Floor Reflection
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

        // Studio Ground Reflection Glow
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.34f), Color.Transparent),
                center = Offset(cx, h * 0.92f),
                radius = (w * 0.42f).coerceAtLeast(1f)
            ),
            topLeft = Offset(cx - w * 0.42f, h * 0.84f),
            size = Size(w * 0.84f, h * 0.15f)
        )

        // Stage 6 Celestial Ascended Halo Ring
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

        // 2. Multi-Fold Billowing Dark Knight Cape (With 3D Fabric Creases)
        val capeSpread = (if (tier >= 4) 0.47f else 0.39f)
        val capeOuter = Path().apply {
            moveTo(cx - w * 0.24f, cy - h * 0.17f)
            lineTo(cx + w * 0.24f, cy - h * 0.17f)
            cubicTo(
                cx + w * 0.38f + billow, cy + h * 0.02f,
                cx + w * capeSpread + billow, cy + h * 0.24f,
                cx + w * (capeSpread - 0.01f) + billow, cy + h * 0.37f
            )
            // Bat-wing scalloped hemline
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
            brush = Brush.verticalGradient(
                colors = listOf(capeBase, Color(0xFF0A0F1A), Color(0xFF030509)),
                startY = cy - h * 0.18f,
                endY = cy + h * 0.40f
            )
        )
        // Fabric vertical crease highlights
        drawLine(
            color = primary.copy(alpha = 0.25f),
            start = Offset(cx - w * 0.23f, cy - h * 0.10f),
            end = Offset(cx - w * 0.34f - billow * 0.6f, cy + h * 0.31f),
            strokeWidth = 2.dp.toPx()
        )
        drawLine(
            color = secondary.copy(alpha = 0.22f),
            start = Offset(cx + w * 0.23f, cy - h * 0.10f),
            end = Offset(cx + w * 0.34f + billow * 0.6f, cy + h * 0.31f),
            strokeWidth = 2.dp.toPx()
        )
        // Fresnel Cape Rim Glow
        drawPath(
            path = capeOuter,
            brush = Brush.linearGradient(
                colors = listOf(primary.copy(alpha = 0.78f), Color.Transparent, secondary.copy(alpha = 0.68f)),
                start = Offset(0f, cy - h * 0.16f),
                end = Offset(w, cy + h * 0.36f)
            ),
            style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
        )

        // Stage 3+ High Armored Mantle Collar
        if (tier >= 3) {
            val collar = Path().apply {
                moveTo(cx - w * 0.25f, cy - h * 0.12f)
                lineTo(cx - w * 0.20f, cy - h * 0.28f)
                lineTo(cx, cy - h * 0.23f)
                lineTo(cx + w * 0.20f, cy - h * 0.28f)
                lineTo(cx + w * 0.25f, cy - h * 0.12f)
                close()
            }
            drawPath(
                path = collar,
                brush = Brush.verticalGradient(listOf(Color(0xFF28354D), Color(0xFF0A0F1A)))
            )
            drawPath(collar, color = primary.copy(alpha = 0.65f), style = Stroke(width = 1.3.dp.toPx()))
        }

        // 3. Ribbed Carbon-Fiber Tactical Neck Gorget
        val neckW = w * 0.09f
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFF0E1524), Color(0xFF26334A), Color(0xFF0B101C))),
            topLeft = Offset(cx - neckW, cy - h * 0.23f),
            size = Size(neckW * 2f, h * 0.09f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        for (rib in 0..2) {
            val ry = cy - h * (0.205f - rib * 0.022f)
            drawLine(
                color = Color.White.copy(alpha = 0.18f),
                start = Offset(cx - neckW * 0.8f, ry),
                end = Offset(cx + neckW * 0.8f, ry),
                strokeWidth = 1.dp.toPx()
            )
        }

        // 4. Sculpted Heroic Torso & Multi-Plate Ballistic Armor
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

        // Clipped Internal Armor Plate Bevels + Animated Metallic Specular Sweep
        clipPath(torsoBase) {
            // Sculpted Upper Pectoral Slabs (Key-lit left, rim-lit right)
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

            // Interlocking 6-Pack Tactical Ab Plates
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

            // Diagonal Metallic Specular Light Sweep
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

        // 5. Layered Multi-Plate Shoulder Pauldrons (Stage 2+)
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

        // 6. Recessed Winged Sentinel Chest Crest + Upward Energy Bloom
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

        // Detailed Tactical Utility Belt with Pouches & Illuminated Buckle
        val beltY = cy + h * 0.232f
        val beltCol = if (tier >= 2) AppColors.SolarGold else Color(0xFF64748B)
        drawLine(
            color = beltCol,
            start = Offset(cx - waistHalf * 1.06f, beltY),
            end = Offset(cx + waistHalf * 1.06f, beltY),
            strokeWidth = 3.6.dp.toPx(),
            cap = StrokeCap.Round
        )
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

        // 7. Sculpted 3D Dark Knight Cowl + Cheek Facets + Luminous Lens-Flare Eyes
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

        // Left Brow & Cheek Key-Light Facet
        val cowlKeyLight = Path().apply {
            moveTo(cx, headTop - h * 0.012f)
            lineTo(cx - w * 0.074f, headTop + h * 0.014f)
            lineTo(cx - w * 0.128f, headTop + h * 0.058f)
            lineTo(cx - w * 0.11f, headBot - h * 0.055f)
            lineTo(cx, headBot - h * 0.06f)
            close()
        }
        drawPath(cowlKeyLight, color = Color.White.copy(alpha = 0.10f))

        // Metallic Chin & Jaw Armor Guard
        val jawPlate = Path().apply {
            moveTo(cx - w * 0.068f, headBot - h * 0.044f)
            lineTo(cx + w * 0.068f, headBot - h * 0.044f)
            lineTo(cx + w * 0.046f, headBot + h * 0.012f)
            lineTo(cx, headBot + h * 0.025f)
            lineTo(cx - w * 0.046f, headBot + h * 0.012f)
            close()
        }
        drawPath(
            path = jawPlate,
            brush = Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF141C2B)), headBot - h * 0.045f, headBot + h * 0.025f)
        )
        // Subtle upward chest-core bounce light on chin
        if (tier >= 3) {
            drawPath(jawPlate, color = primary.copy(alpha = 0.20f))
        }
        drawPath(
            path = cowlPath,
            brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.65f), primary)),
            style = Stroke(width = 1.7.dp.toPx(), join = StrokeJoin.Round)
        )

        // Piercing Illuminated Visor Eyes + Additive Studio Bloom & Micro Lens Flare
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

        // 8. Armored Forearm Gauntlets, Plasma Blades & Rising Micro-Embers (Stage 4+)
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

        // Rising Ambient Studio Embers (When animated)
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
// 3. AAA STUDIO-GRADE 3D ARENA BOSS CANVAS (5 Unique Bosses + Combat FX)
// ============================================================================
@Composable
fun ShadowBoss3DCanvas(
    archetype: BossArchetype,
    bossLevel: Int,
    strikeSignal: Int,
    wasCrit: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = Color(archetype.primaryHex)
    val secondary = Color(archetype.secondaryHex)

    // Event-driven combat impact physics (Recoil, Squash, White Flash, Shockwave, Plasma Slash)
    val recoilX = remember { Animatable(0f) }
    val impactSquash = remember { Animatable(1f) }
    val slashProgress = remember { Animatable(1f) }
    val hitFlash = remember { Animatable(0f) }

    LaunchedEffect(strikeSignal) {
        if (strikeSignal > 0) {
            recoilX.snapTo(if (wasCrit) 24f else 14f)
            recoilX.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessHigh)
            )
        }
    }
    LaunchedEffect(strikeSignal) {
        if (strikeSignal > 0) {
            impactSquash.snapTo(if (wasCrit) 0.88f else 0.93f)
            impactSquash.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
            )
        }
    }
    LaunchedEffect(strikeSignal) {
        if (strikeSignal > 0) {
            slashProgress.snapTo(0f)
            slashProgress.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(strikeSignal) {
        if (strikeSignal > 0) {
            hitFlash.snapTo(1f)
            hitFlash.animateTo(0f, tween(320, easing = LinearOutSlowInEasing))
        }
    }

    val infinite = rememberInfiniteTransition(label = "raidBossIdle")
    val bossFloatY by infinite.animateFloat(
        initialValue = -5.5f,
        targetValue = 5.5f,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bossFloatY"
    )
    val runeSpin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart),
        label = "runeSpin"
    )
    val emberFlow by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "bossEmber"
    )

    Canvas(
        modifier = modifier.graphicsLayer {
            translationX = recoilX.value
            translationY = bossFloatY
            scaleX = impactSquash.value
            scaleY = 2f - impactSquash.value
        }
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.50f
        val cy = h * 0.50f

        // 1. Volumetric Arena Pedestal & Perspective Arcane Floor Ring
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.45f), secondary.copy(alpha = 0.14f), Color.Transparent),
                center = Offset(cx, h * 0.90f),
                radius = (w * 0.46f).coerceAtLeast(1f)
            ),
            topLeft = Offset(cx - w * 0.46f, h * 0.81f),
            size = Size(w * 0.92f, h * 0.17f),
            blendMode = BlendMode.Screen
        )
        drawOval(
            color = primary.copy(alpha = 0.50f),
            topLeft = Offset(cx - w * 0.36f, h * 0.845f),
            size = Size(w * 0.72f, h * 0.10f),
            style = Stroke(width = 1.4.dp.toPx())
        )

        // 2. Rotating Arcane Sigil Halo Behind Boss
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.42f + hitFlash.value * 0.35f), secondary.copy(alpha = 0.15f), Color.Transparent),
                center = Offset(cx, cy),
                radius = (w * 0.48f).coerceAtLeast(1f)
            ),
            radius = w * 0.48f,
            center = Offset(cx, cy),
            blendMode = BlendMode.Screen
        )
        rotate(degrees = runeSpin, pivot = Offset(cx, cy)) {
            drawCircle(
                brush = Brush.sweepGradient(listOf(primary, Color.Transparent, secondary, Color.Transparent, primary)),
                radius = w * 0.41f,
                center = Offset(cx, cy),
                style = Stroke(width = 2.2.dp.toPx())
            )
            // 4 orbiting energy diamond nodes
            for (k in 0..3) {
                val a = k * (PI / 2.0)
                val nx = cx + (cos(a) * w * 0.41f).toFloat()
                val ny = cy + (sin(a) * w * 0.41f).toFloat()
                drawCircle(secondary, 3.dp.toPx(), Offset(nx, ny), blendMode = BlendMode.Screen)
            }
        }

        // 3. Unique Sculpted Archetype Silhouette & Wings
        drawArchetypeBackGear(archetype, cx, cy, w, h, primary, secondary, runeSpin)

        // 4. Sculpted 3D Armored Boss Chassis (Shared High-Detail Base with Unique Crown/Face)
        val chassis = Path().apply {
            moveTo(cx, cy - h * 0.33f)
            lineTo(cx + w * 0.25f, cy - h * 0.16f)
            lineTo(cx + w * 0.22f, cy + h * 0.16f)
            lineTo(cx, cy + h * 0.35f)
            lineTo(cx - w * 0.22f, cy + h * 0.16f)
            lineTo(cx - w * 0.25f, cy - h * 0.16f)
            close()
        }
        drawPath(
            path = chassis,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF392D4E), Color(0xFF171124), Color(0xFF06040B)),
                start = Offset(cx - w * 0.25f, cy - h * 0.33f),
                end = Offset(cx + w * 0.25f, cy + h * 0.35f)
            )
        )

        // Beveled Inner Shoulder & Chest Plates + Energy Fissures
        clipPath(chassis) {
            // Left key-lit bevel plate
            val leftPlate = Path().apply {
                moveTo(cx - w * 0.015f, cy - h * 0.22f)
                lineTo(cx - w * 0.24f, cy - h * 0.13f)
                lineTo(cx - w * 0.20f, cy + h * 0.08f)
                lineTo(cx - w * 0.015f, cy + h * 0.04f)
                close()
            }
            val rightPlate = Path().apply {
                moveTo(cx + w * 0.015f, cy - h * 0.22f)
                lineTo(cx + w * 0.24f, cy - h * 0.13f)
                lineTo(cx + w * 0.20f, cy + h * 0.08f)
                lineTo(cx + w * 0.015f, cy + h * 0.04f)
                close()
            }
            drawPath(leftPlate, brush = Brush.linearGradient(listOf(Color(0xFF53436E), Color(0xFF1F1730))))
            drawPath(rightPlate, brush = Brush.linearGradient(listOf(Color(0xFF2F2442), Color(0xFF0E0A17))))

            // Glowing magma/plasma fissures radiating from the core
            drawLine(primary.copy(alpha = 0.7f), Offset(cx, cy + h * 0.09f), Offset(cx - w * 0.19f, cy - h * 0.04f), 2.dp.toPx(), StrokeCap.Round)
            drawLine(primary.copy(alpha = 0.7f), Offset(cx, cy + h * 0.09f), Offset(cx + w * 0.19f, cy - h * 0.04f), 2.dp.toPx(), StrokeCap.Round)
            drawLine(secondary.copy(alpha = 0.65f), Offset(cx, cy + h * 0.09f), Offset(cx - w * 0.14f, cy + h * 0.22f), 1.8.dp.toPx(), StrokeCap.Round)
            drawLine(secondary.copy(alpha = 0.65f), Offset(cx, cy + h * 0.09f), Offset(cx + w * 0.14f, cy + h * 0.22f), 1.8.dp.toPx(), StrokeCap.Round)
        }

        drawPath(
            path = chassis,
            brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.5f), primary, secondary)),
            style = Stroke(width = 2.2.dp.toPx(), join = StrokeJoin.Round)
        )

        // 5. Archetype-Specific Horns / Crown / Visor Eyes
        drawArchetypeCrownAndEyes(archetype, bossLevel, cx, cy, w, h, primary, secondary, hitFlash.value)

        // 6. Radiant Multi-Layer Boss Core Reactor
        val coreCenter = Offset(cx, cy + h * 0.09f)
        drawCircle(
            brush = Brush.radialGradient(listOf(Color.White, secondary, primary, Color.Transparent), coreCenter, (w * 0.15f).coerceAtLeast(1f)),
            radius = w * 0.15f,
            center = coreCenter,
            blendMode = BlendMode.Screen
        )
        val coreDiamond = Path().apply {
            moveTo(cx, cy - h * 0.02f)
            lineTo(cx + w * 0.095f, cy + h * 0.09f)
            lineTo(cx, cy + h * 0.205f)
            lineTo(cx - w * 0.095f, cy + h * 0.09f)
            close()
        }
        drawPath(
            path = coreDiamond,
            brush = Brush.radialGradient(listOf(Color.White, secondary, primary), coreCenter, (w * 0.12f).coerceAtLeast(1f))
        )
        drawPath(coreDiamond, color = Color.White.copy(alpha = 0.85f), style = Stroke(width = 1.4.dp.toPx()))

        // 7. Rising Ambient Arena Embers
        for (i in 0..5) {
            val ph = (emberFlow + i * 0.17f) % 1f
            val ex = cx + cos(i * 1.9 + ph * 4.0).toFloat() * w * 0.36f
            val ey = h * 0.86f - h * 0.72f * ph
            val ea = sin(ph * PI).toFloat().coerceIn(0f, 1f) * 0.8f
            drawCircle(
                color = (if (i % 2 == 0) secondary else primary).copy(alpha = ea),
                radius = (2.4f + (i % 2)).dp.toPx(),
                center = Offset(ex, ey),
                blendMode = BlendMode.Screen
            )
        }

        // 8. White-Hot Hit Impact Flash + Shockwave Ripple + Curved Plasma Slash Beam
        if (hitFlash.value > 0.02f) {
            drawPath(chassis, color = Color.White.copy(alpha = hitFlash.value * 0.65f))
        }

        val s = slashProgress.value
        if (s < 0.98f) {
            val slashCol = if (wasCrit) AppColors.SolarGold else AppColors.CyberCyan
            val fade = (1f - s).coerceIn(0f, 1f)

            // Expanding Shockwave Ring
            drawCircle(
                color = slashCol.copy(alpha = fade * 0.75f),
                radius = w * 0.50f * s,
                center = Offset(cx, cy),
                style = Stroke(width = (if (wasCrit) 5.5f else 3.5f).dp.toPx() * fade),
                blendMode = BlendMode.Screen
            )

            // Curved Studio Sword-Slash Arc
            val startX = w * 0.10f
            val startY = h * 0.82f
            val endX = startX + w * 0.80f * s
            val endY = startY - h * 0.68f * s
            val ctrlX = cx - w * 0.08f
            val ctrlY = cy - h * 0.12f

            val slashArc = Path().apply {
                moveTo(startX, startY)
                quadraticTo(ctrlX, ctrlY, endX, endY)
            }
            drawPath(
                path = slashArc,
                color = slashCol.copy(alpha = fade * 0.78f),
                style = Stroke(width = (if (wasCrit) 18f else 11f).dp.toPx() * fade, cap = StrokeCap.Round),
                blendMode = BlendMode.Screen
            )
            drawPath(
                path = slashArc,
                color = Color.White.copy(alpha = fade),
                style = Stroke(width = (if (wasCrit) 6f else 3.5f).dp.toPx() * fade, cap = StrokeCap.Round)
            )

            // Flying Impact Sparks from Boss Center
            for (sp in 0..7) {
                val ang = sp * (PI / 4.0) + 0.35
                val dist = w * 0.44f * s
                val sx = cx + (cos(ang) * dist).toFloat()
                val sy = cy + (sin(ang) * dist).toFloat()
                drawCircle(
                    color = (if (sp % 2 == 0) Color.White else slashCol).copy(alpha = fade),
                    radius = (3.5f * fade + 1f).dp.toPx(),
                    center = Offset(sx, sy),
                    blendMode = BlendMode.Screen
                )
            }
        }
    }
}

private fun DrawScope.drawArchetypeBackGear(
    archetype: BossArchetype,
    cx: Float,
    cy: Float,
    w: Float,
    h: Float,
    primary: Color,
    secondary: Color,
    spin: Float
) {
    when (archetype) {
        BossArchetype.PROCRASTINATION_TITAN -> {
            // Massive jagged obsidian shoulder monoliths
            val leftMono = Path().apply {
                moveTo(cx - w * 0.18f, cy - h * 0.14f)
                lineTo(cx - w * 0.44f, cy - h * 0.28f)
                lineTo(cx - w * 0.40f, cy + h * 0.06f)
                lineTo(cx - w * 0.19f, cy + h * 0.04f)
                close()
            }
            val rightMono = Path().apply {
                moveTo(cx + w * 0.18f, cy - h * 0.14f)
                lineTo(cx + w * 0.44f, cy - h * 0.28f)
                lineTo(cx + w * 0.40f, cy + h * 0.06f)
                lineTo(cx + w * 0.19f, cy + h * 0.04f)
                close()
            }
            drawPath(leftMono, brush = Brush.linearGradient(listOf(Color(0xFF2D1924), primary.copy(alpha = 0.7f))))
            drawPath(rightMono, brush = Brush.linearGradient(listOf(Color(0xFF2D1924), primary.copy(alpha = 0.7f))))
            drawPath(leftMono, color = secondary.copy(alpha = 0.75f), style = Stroke(1.5.dp.toPx()))
            drawPath(rightMono, color = secondary.copy(alpha = 0.75f), style = Stroke(1.5.dp.toPx()))
        }

        BossArchetype.DISTRACTION_HYDRA -> {
            // Twin flanking cyber-serpent phantom heads
            val leftSerpent = Path().apply {
                moveTo(cx - w * 0.18f, cy + h * 0.05f)
                cubicTo(cx - w * 0.36f, cy - h * 0.02f, cx - w * 0.46f, cy - h * 0.22f, cx - w * 0.34f, cy - h * 0.34f)
                lineTo(cx - w * 0.26f, cy - h * 0.22f)
                cubicTo(cx - w * 0.34f, cy - h * 0.12f, cx - w * 0.28f, cy + h * 0.02f, cx - w * 0.16f, cy + h * 0.12f)
                close()
            }
            val rightSerpent = Path().apply {
                moveTo(cx + w * 0.18f, cy + h * 0.05f)
                cubicTo(cx + w * 0.36f, cy - h * 0.02f, cx + w * 0.46f, cy - h * 0.22f, cx + w * 0.34f, cy - h * 0.34f)
                lineTo(cx + w * 0.26f, cy - h * 0.22f)
                cubicTo(cx + w * 0.34f, cy - h * 0.12f, cx + w * 0.28f, cy + h * 0.02f, cx + w * 0.16f, cy + h * 0.12f)
                close()
            }
            drawPath(leftSerpent, brush = Brush.verticalGradient(listOf(secondary, primary)))
            drawPath(rightSerpent, brush = Brush.verticalGradient(listOf(secondary, primary)))
            drawCircle(Color.White, 3.dp.toPx(), Offset(cx - w * 0.33f, cy - h * 0.28f))
            drawCircle(Color.White, 3.dp.toPx(), Offset(cx + w * 0.33f, cy - h * 0.28f))
        }

        BossArchetype.INERTIA_PHANTOM -> {
            // Ethereal tattered spectral shroud wings + fractured chains
            val shroud = Path().apply {
                moveTo(cx - w * 0.20f, cy - h * 0.24f)
                lineTo(cx - w * 0.45f, cy + h * 0.14f)
                lineTo(cx - w * 0.26f, cy + h * 0.28f)
                lineTo(cx, cy + h * 0.18f)
                lineTo(cx + w * 0.26f, cy + h * 0.28f)
                lineTo(cx + w * 0.45f, cy + h * 0.14f)
                lineTo(cx + w * 0.20f, cy - h * 0.24f)
                close()
            }
            drawPath(shroud, brush = Brush.verticalGradient(listOf(primary.copy(alpha = 0.42f), Color(0xFF0A1128))))
            drawPath(shroud, color = primary.copy(alpha = 0.72f), style = Stroke(1.4.dp.toPx()))
        }

        BossArchetype.CHAOS_SOVEREIGN -> {
            // Blazing swept molten blade wings
            for (side in listOf(-1f, 1f)) {
                val wing = Path().apply {
                    moveTo(cx + side * w * 0.18f, cy - h * 0.10f)
                    lineTo(cx + side * w * 0.47f, cy - h * 0.34f)
                    lineTo(cx + side * w * 0.36f, cy - h * 0.04f)
                    lineTo(cx + side * w * 0.44f, cy + h * 0.14f)
                    lineTo(cx + side * w * 0.18f, cy + h * 0.08f)
                    close()
                }
                drawPath(wing, brush = Brush.linearGradient(listOf(secondary, primary, Color(0xFF2B0B08))))
                drawPath(wing, color = AppColors.SolarGold.copy(alpha = 0.8f), style = Stroke(1.4.dp.toPx()))
            }
        }

        BossArchetype.ENTROPY_OVERLORD -> {
            // Interlocking tilted celestial astrolabe rings + crystalline wings
            rotate(degrees = -spin * 0.6f + 28f, pivot = Offset(cx, cy)) {
                drawOval(
                    brush = Brush.sweepGradient(listOf(AppColors.SolarGold, primary, Color.Transparent, AppColors.SolarGold)),
                    topLeft = Offset(cx - w * 0.44f, cy - h * 0.17f),
                    size = Size(w * 0.88f, h * 0.34f),
                    style = Stroke(width = 2.4.dp.toPx())
                )
            }
            rotate(degrees = spin * 0.6f - 28f, pivot = Offset(cx, cy)) {
                drawOval(
                    brush = Brush.sweepGradient(listOf(primary, AppColors.SolarGold, Color.Transparent, primary)),
                    topLeft = Offset(cx - w * 0.44f, cy - h * 0.17f),
                    size = Size(w * 0.88f, h * 0.34f),
                    style = Stroke(width = 2.0.dp.toPx())
                )
            }
        }
    }
}

private fun DrawScope.drawArchetypeCrownAndEyes(
    archetype: BossArchetype,
    bossLevel: Int,
    cx: Float,
    cy: Float,
    w: Float,
    h: Float,
    primary: Color,
    secondary: Color,
    hitFlash: Float
) {
    // Sweeping Curved Horns
    val leftHorn = Path().apply {
        moveTo(cx - w * 0.10f, cy - h * 0.25f)
        quadraticTo(cx - w * 0.26f, cy - h * 0.32f, cx - w * 0.22f, cy - h * 0.44f)
        quadraticTo(cx - w * 0.13f, cy - h * 0.35f, cx - w * 0.05f, cy - h * 0.31f)
        close()
    }
    val rightHorn = Path().apply {
        moveTo(cx + w * 0.10f, cy - h * 0.25f)
        quadraticTo(cx + w * 0.26f, cy - h * 0.32f, cx + w * 0.22f, cy - h * 0.44f)
        quadraticTo(cx + w * 0.13f, cy - h * 0.35f, cx + w * 0.05f, cy - h * 0.31f)
        close()
    }
    drawPath(leftHorn, brush = Brush.verticalGradient(listOf(secondary, primary)))
    drawPath(rightHorn, brush = Brush.verticalGradient(listOf(secondary, primary)))

    if (bossLevel >= 2 || archetype == BossArchetype.CHAOS_SOVEREIGN || archetype == BossArchetype.ENTROPY_OVERLORD) {
        val centerCrown = Path().apply {
            moveTo(cx - w * 0.045f, cy - h * 0.31f)
            lineTo(cx, cy - h * 0.46f)
            lineTo(cx + w * 0.045f, cy - h * 0.31f)
            close()
        }
        drawPath(centerCrown, brush = Brush.verticalGradient(listOf(Color.White, AppColors.SolarGold)))
    }

    // Fierce Glowing Eyes + Additive Eye Bloom
    val eyeY = cy - h * 0.15f
    val eyeColor = if (hitFlash > 0.25f) Color.White else secondary

    drawCircle(
        brush = Brush.radialGradient(listOf(eyeColor.copy(alpha = 0.72f), Color.Transparent), Offset(cx - w * 0.075f, eyeY), (w * 0.075f).coerceAtLeast(1f)),
        radius = w * 0.075f,
        center = Offset(cx - w * 0.075f, eyeY),
        blendMode = BlendMode.Screen
    )
    drawCircle(
        brush = Brush.radialGradient(listOf(eyeColor.copy(alpha = 0.72f), Color.Transparent), Offset(cx + w * 0.075f, eyeY), (w * 0.075f).coerceAtLeast(1f)),
        radius = w * 0.075f,
        center = Offset(cx + w * 0.075f, eyeY),
        blendMode = BlendMode.Screen
    )

    drawLine(Color.White, Offset(cx - w * 0.125f, eyeY - h * 0.022f), Offset(cx - w * 0.028f, eyeY + h * 0.014f), 3.6.dp.toPx(), StrokeCap.Round)
    drawLine(Color.White, Offset(cx + w * 0.125f, eyeY - h * 0.022f), Offset(cx + w * 0.028f, eyeY + h * 0.014f), 3.6.dp.toPx(), StrokeCap.Round)

    if (archetype == BossArchetype.DISTRACTION_HYDRA || archetype == BossArchetype.ENTROPY_OVERLORD) {
        // Third Mystic Forehead Eye
        drawCircle(Color.White, 3.2.dp.toPx(), Offset(cx, eyeY - h * 0.055f))
    }
}
