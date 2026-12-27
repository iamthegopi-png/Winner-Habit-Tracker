package com.vibrant.habittracker

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ============================================================================
// 1. FLAGSHIP AETHER HOLOGRAPHIC 3D NEURAL CORTEX (120fps Interactive Connectome)
// ============================================================================
@Composable
fun StudioBrainAnimatedCanvas(
    mood: BrainMoodState,
    modifier: Modifier = Modifier,
    animateMotion: Boolean = true,
    tapPulseSignal: Int = 0
) {
    val breathPhase: Float
    val pulseCycle: Float
    val orbitAngle: Float

    if (animateMotion) {
        val infinite = rememberInfiniteTransition(label = "aetherNeuralCortex")
        val breath by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (mood) {
                        BrainMoodState.RADIANT_HAPPY -> 2000
                        BrainMoodState.FOCUSED_GOOD -> 2500
                        BrainMoodState.TIRED_SLIPPING -> 3200
                        BrainMoodState.ROTTEN_SAD -> 1600
                    },
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "cortexBreath"
        )
        val pulse by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (mood) {
                        BrainMoodState.RADIANT_HAPPY -> 1900
                        BrainMoodState.FOCUSED_GOOD -> 2600
                        BrainMoodState.TIRED_SLIPPING -> 3800
                        BrainMoodState.ROTTEN_SAD -> 3000
                    },
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "synapsePulse"
        )
        val orbit by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(18000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "hudOrbit"
        )
        breathPhase = breath
        pulseCycle = pulse
        orbitAngle = orbit
    } else {
        breathPhase = 0.5f
        pulseCycle = 0.35f
        orbitAngle = 30f
    }

    // Event-driven interactive touch-to-fire synaptic shockwave
    val tapScale = remember { Animatable(1f) }
    val shockwave = remember { Animatable(1f) }

    LaunchedEffect(tapPulseSignal) {
        if (tapPulseSignal > 0) {
            tapScale.snapTo(1.09f)
            tapScale.animateTo(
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
            shockwave.snapTo(0f)
            shockwave.animateTo(1f, tween(760, easing = LinearOutSlowInEasing))
        }
    }

    val floatY = -(breathPhase - 0.5f) * 6.5f
    val dynamicScale = (1f + (breathPhase - 0.5f) * 0.028f) * tapScale.value

    val pal = remember(mood) {
        when (mood) {
            BrainMoodState.RADIANT_HAPPY -> CortexComposePalette(
                shellTop = Color(0xD8156F68),
                shellMid = Color(0xE80A3E48),
                shellDeep = Color(0xF2061E2A),
                shellEdge = Color(0xFF030D16),
                primaryNeon = Color(0xFF34D399),
                secondaryNeon = Color(0xFF38BDF8),
                accentGold = Color(0xFFFDE047)
            )
            BrainMoodState.FOCUSED_GOOD -> CortexComposePalette(
                shellTop = Color(0xD81D4ED8),
                shellMid = Color(0xE8162566),
                shellDeep = Color(0xF20B1238),
                shellEdge = Color(0xFF04081C),
                primaryNeon = Color(0xFF38BDF8),
                secondaryNeon = Color(0xFFA855F7),
                accentGold = Color(0xFF7DD3FC)
            )
            BrainMoodState.TIRED_SLIPPING -> CortexComposePalette(
                shellTop = Color(0xD878350F),
                shellMid = Color(0xE8451D0C),
                shellDeep = Color(0xF21F0D0A),
                shellEdge = Color(0xFF0C0506),
                primaryNeon = Color(0xFFFBBF24),
                secondaryNeon = Color(0xFFF97316),
                accentGold = Color(0xFFFDE68A)
            )
            BrainMoodState.ROTTEN_SAD -> CortexComposePalette(
                shellTop = Color(0xD85E1226),
                shellMid = Color(0xE8330A18),
                shellDeep = Color(0xF218050C),
                shellEdge = Color(0xFF0A0206),
                primaryNeon = Color(0xFFF43F5E),
                secondaryNeon = Color(0xFFFB7185),
                accentGold = Color(0xFFFDA4AF)
            )
        }
    }

    // 12 precision normalized connectome nodes per hemisphere (24 total)
    val halfNodes = remember {
        listOf(
            0.09f to -0.26f, 0.21f to -0.22f, 0.13f to -0.14f,
            0.28f to -0.10f, 0.08f to -0.04f, 0.22f to -0.01f,
            0.32f to 0.06f, 0.14f to 0.09f, 0.26f to 0.16f,
            0.09f to 0.19f, 0.19f to 0.26f, 0.07f to 0.27f
        )
    }
    val axonLinks = remember {
        listOf(
            0 to 1, 0 to 2, 1 to 3, 2 to 3, 2 to 4, 2 to 5,
            3 to 5, 3 to 6, 4 to 5, 4 to 7, 5 to 6, 5 to 7,
            6 to 8, 7 to 8, 7 to 9, 8 to 10, 9 to 10, 9 to 11, 10 to 11
        )
    }

    Canvas(
        modifier = modifier.graphicsLayer {
            translationY = floatY
            scaleX = dynamicScale
            scaleY = dynamicScale
        }
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.50f
        val cy = h * 0.48f

        // 1. Deep Volumetric Bioluminescent Chamber Glow
        val haloRadius = (w * (0.47f + breathPhase * 0.04f)).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    pal.primaryNeon.copy(alpha = if (mood == BrainMoodState.RADIANT_HAPPY) 0.45f else 0.30f),
                    pal.secondaryNeon.copy(alpha = 0.15f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = haloRadius
            ),
            radius = haloRadius,
            center = Offset(cx, cy),
            blendMode = BlendMode.Screen
        )

        // 2. Counter-Rotating Precision Spatial HUD Telemetry Rings
        val ringR = w * 0.445f
        drawCircle(
            color = pal.primaryNeon.copy(alpha = 0.22f),
            radius = ringR,
            center = Offset(cx, cy),
            style = Stroke(width = (w * 0.005f).coerceAtLeast(1f))
        )

        rotate(degrees = orbitAngle, pivot = Offset(cx, cy)) {
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(Color.Transparent, pal.primaryNeon.copy(alpha = 0.85f), Color.White.copy(alpha = 0.7f), Color.Transparent)
                ),
                startAngle = -35f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(cx - ringR, cy - ringR),
                size = Size(ringR * 2f, ringR * 2f),
                style = Stroke(width = (w * 0.011f).coerceAtLeast(1.4f), cap = StrokeCap.Round),
                blendMode = BlendMode.Screen
            )
            drawArc(
                color = pal.secondaryNeon.copy(alpha = 0.55f),
                startAngle = 145f,
                sweepAngle = 78f,
                useCenter = false,
                topLeft = Offset(cx - ringR, cy - ringR),
                size = Size(ringR * 2f, ringR * 2f),
                style = Stroke(width = (w * 0.008f).coerceAtLeast(1.1f), cap = StrokeCap.Round),
                blendMode = BlendMode.Screen
            )
        }

        // Precision degree ticks around perimeter
        for (i in 0 until 24) {
            val rad = (i * 15.0) * PI / 180.0
            val rIn = ringR - w * (if (i % 6 == 0) 0.022f else 0.010f)
            val rOut = ringR + w * 0.005f
            drawLine(
                color = pal.secondaryNeon.copy(alpha = if (i % 6 == 0) 0.55f else 0.26f),
                start = Offset(cx + (cos(rad) * rIn).toFloat(), cy + (sin(rad) * rIn).toFloat()),
                end = Offset(cx + (cos(rad) * rOut).toFloat(), cy + (sin(rad) * rOut).toFloat()),
                strokeWidth = (w * 0.004f).coerceAtLeast(0.8f)
            )
        }

        // Dual Expanding Interactive Touch-Fire Synaptic Shockwaves
        val sw = shockwave.value
        if (sw < 0.98f) {
            val fade = (1f - sw).coerceIn(0f, 1f)
            drawCircle(
                color = pal.primaryNeon.copy(alpha = fade * 0.85f),
                radius = w * (0.18f + 0.34f * sw),
                center = Offset(cx, cy),
                style = Stroke(width = (w * 0.022f * fade).coerceAtLeast(1f)),
                blendMode = BlendMode.Screen
            )
            drawCircle(
                color = pal.accentGold.copy(alpha = fade * 0.55f),
                radius = w * (0.12f + 0.28f * sw),
                center = Offset(cx, cy),
                style = Stroke(width = (w * 0.010f * fade).coerceAtLeast(0.8f)),
                blendMode = BlendMode.Screen
            )
        }

        // 3. Translucent Glowing Brainstem Conduit
        val stemPath = Path().apply {
            moveTo(cx - w * 0.055f, cy + h * 0.25f)
            cubicTo(cx - w * 0.048f, cy + h * 0.34f, cx - w * 0.070f, cy + h * 0.39f, cx - w * 0.045f, cy + h * 0.435f)
            lineTo(cx + w * 0.045f, cy + h * 0.435f)
            cubicTo(cx + w * 0.070f, cy + h * 0.39f, cx + w * 0.048f, cy + h * 0.34f, cx + w * 0.055f, cy + h * 0.25f)
            close()
        }
        drawPath(
            path = stemPath,
            brush = Brush.verticalGradient(
                colors = listOf(pal.primaryNeon.copy(alpha = 0.72f), pal.shellDeep, Color.Transparent),
                startY = cy + h * 0.24f,
                endY = cy + h * 0.44f
            )
        )

        // 4. Anatomical Dual-Hemisphere Translucent Glass Cerebrum
        val gap = w * 0.014f
        val leftHemi = Path().apply {
            moveTo(cx - gap, cy - h * 0.34f)
            cubicTo(cx - w * 0.13f, cy - h * 0.36f, cx - w * 0.27f, cy - h * 0.27f, cx - w * 0.31f, cy - h * 0.13f)
            cubicTo(cx - w * 0.39f, cy - h * 0.03f, cx - w * 0.39f, cy + h * 0.14f, cx - w * 0.29f, cy + h * 0.24f)
            cubicTo(cx - w * 0.22f, cy + h * 0.335f, cx - w * 0.07f, cy + h * 0.345f, cx - gap, cy + h * 0.27f)
            cubicTo(cx - w * 0.028f, cy + h * 0.10f, cx - w * 0.028f, cy - h * 0.14f, cx - gap, cy - h * 0.34f)
            close()
        }
        val rightHemi = Path().apply {
            moveTo(cx + gap, cy - h * 0.34f)
            cubicTo(cx + w * 0.13f, cy - h * 0.36f, cx + w * 0.27f, cy - h * 0.27f, cx + w * 0.31f, cy - h * 0.13f)
            cubicTo(cx + w * 0.39f, cy - h * 0.03f, cx + w * 0.39f, cy + h * 0.14f, cx + w * 0.29f, cy + h * 0.24f)
            cubicTo(cx + w * 0.22f, cy + h * 0.335f, cx + w * 0.07f, cy + h * 0.345f, cx + gap, cy + h * 0.27f)
            cubicTo(cx + w * 0.028f, cy + h * 0.10f, cx + w * 0.028f, cy - h * 0.14f, cx + gap, cy - h * 0.34f)
            close()
        }

        val glassFill = Brush.radialGradient(
            colors = listOf(pal.shellTop, pal.shellMid, pal.shellDeep, pal.shellEdge),
            center = Offset(cx - w * 0.12f, cy - h * 0.16f),
            radius = (w * 0.56f).coerceAtLeast(1f)
        )
        drawPath(leftHemi, brush = glassFill)
        drawPath(rightHemi, brush = glassFill)

        // Internal sculpted cortical sulci & dome refraction inside each hemisphere
        drawComposeHemisphereSulci(leftHemi, cx, cy, w, h, pal, isLeft = true, breath = breathPhase)
        drawComposeHemisphereSulci(rightHemi, cx, cy, w, h, pal, isLeft = false, breath = breathPhase)

        // Crisp translucent glass silhouette rim
        val rimBrush = Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.80f), pal.primaryNeon, pal.secondaryNeon.copy(alpha = 0.75f)),
            startY = cy - h * 0.36f,
            endY = cy + h * 0.34f
        )
        drawPath(leftHemi, color = pal.primaryNeon.copy(alpha = 0.35f), style = Stroke(width = w * 0.018f), blendMode = BlendMode.Screen)
        drawPath(rightHemi, color = pal.primaryNeon.copy(alpha = 0.35f), style = Stroke(width = w * 0.018f), blendMode = BlendMode.Screen)
        drawPath(leftHemi, brush = rimBrush, style = Stroke(width = (w * 0.0075f).coerceAtLeast(1.1f), join = StrokeJoin.Round))
        drawPath(rightHemi, brush = rimBrush, style = Stroke(width = (w * 0.0075f).coerceAtLeast(1.1f), join = StrokeJoin.Round))

        // 5. Live 24-Node Firing Neural Connectome & Traveling Action-Potential Photons
        val synBaseAlpha = when (mood) {
            BrainMoodState.RADIANT_HAPPY -> 0.55f
            BrainMoodState.FOCUSED_GOOD -> 0.45f
            BrainMoodState.TIRED_SLIPPING -> 0.30f
            BrainMoodState.ROTTEN_SAD -> 0.25f
        }

        // Cross-hemisphere Corpus Callosum bridges with traveling photon
        listOf(0, 4, 7, 9).forEachIndexed { bIdx, nodeIdx ->
            val (nx, ny) = halfNodes[nodeIdx]
            val y = cy + ny * h
            val startPt = Offset(cx - nx * w, y)
            val endPt = Offset(cx + nx * w, y)
            drawLine(pal.primaryNeon.copy(alpha = synBaseAlpha), startPt, endPt, (w * 0.0055f).coerceAtLeast(0.8f), StrokeCap.Round, blendMode = BlendMode.Screen)

            val t = (pulseCycle + bIdx * 0.27f) % 1f
            val px = startPt.x + (endPt.x - startPt.x) * t
            drawCircle(
                brush = Brush.radialGradient(listOf(Color.White, pal.accentGold, Color.Transparent), Offset(px, y), (w * 0.032f).coerceAtLeast(1f)),
                radius = w * 0.032f,
                center = Offset(px, y),
                blendMode = BlendMode.Screen
            )
        }

        // Intra-hemisphere axons + live firing pulses
        for (dir in listOf(-1f, 1f)) {
            axonLinks.forEachIndexed { linkIdx, (a, b) ->
                val (ax, ay) = halfNodes[a]
                val (bx, by) = halfNodes[b]
                val pA = Offset(cx + dir * ax * w, cy + ay * h)
                val pB = Offset(cx + dir * bx * w, cy + by * h)

                drawLine(
                    color = pal.primaryNeon.copy(alpha = synBaseAlpha * 0.85f),
                    start = pA,
                    end = pB,
                    strokeWidth = (w * 0.0042f).coerceAtLeast(0.7f),
                    cap = StrokeCap.Round,
                    blendMode = BlendMode.Screen
                )

                // Every 3rd axon fires a live traveling action potential photon
                if (linkIdx % 3 == 0) {
                    val phaseOffset = (linkIdx * 0.19f + if (dir > 0f) 0.35f else 0f) % 1f
                    val t = (pulseCycle + phaseOffset) % 1f
                    val px = pA.x + (pB.x - pA.x) * t
                    val py = pA.y + (pB.y - pA.y) * t
                    val flareColor = if (linkIdx % 6 == 0) pal.accentGold else pal.secondaryNeon
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, flareColor, Color.Transparent),
                            center = Offset(px, py),
                            radius = (w * 0.034f).coerceAtLeast(1f)
                        ),
                        radius = w * 0.034f,
                        center = Offset(px, py),
                        blendMode = BlendMode.Screen
                    )
                }
            }

            // Glowing synaptic nodes
            halfNodes.forEachIndexed { idx, (nx, ny) ->
                val pt = Offset(cx + dir * nx * w, cy + ny * h)
                val nodePulse = 0.65f + 0.35f * sin((pulseCycle * 2.0 * PI) + idx * 0.7).toFloat()
                val baseR = if (idx % 3 == 0) w * 0.015f else w * 0.010f
                val haloR = (baseR * (2.2f + nodePulse * 0.8f)).coerceAtLeast(1f)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(pal.primaryNeon.copy(alpha = 0.85f * nodePulse), Color.Transparent),
                        center = pt,
                        radius = haloR
                    ),
                    radius = haloR,
                    center = pt,
                    blendMode = BlendMode.Screen
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.72f + 0.28f * nodePulse),
                    radius = (baseR * 0.62f).coerceAtLeast(1f),
                    center = pt
                )
            }
        }
    }
}

private fun DrawScope.drawComposeHemisphereSulci(
    clipHemi: Path,
    cx: Float,
    cy: Float,
    w: Float,
    h: Float,
    pal: CortexComposePalette,
    isLeft: Boolean,
    breath: Float
) {
    val dir = if (isLeft) -1f else 1f
    clipPath(clipHemi) {
        // Bioluminescent subsurface core
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(pal.primaryNeon.copy(alpha = 0.24f + breath * 0.10f), Color.Transparent),
                center = Offset(cx + dir * w * 0.15f, cy - h * 0.02f),
                radius = (w * 0.25f).coerceAtLeast(1f)
            ),
            radius = w * 0.25f,
            center = Offset(cx + dir * w * 0.15f, cy - h * 0.02f),
            blendMode = BlendMode.Screen
        )

        val sulci = listOf(
            Path().apply {
                moveTo(cx + dir * w * 0.04f, cy - h * 0.24f)
                cubicTo(cx + dir * w * 0.14f, cy - h * 0.27f, cx + dir * w * 0.24f, cy - h * 0.18f, cx + dir * w * 0.18f, cy - h * 0.10f)
            },
            Path().apply {
                moveTo(cx + dir * w * 0.29f, cy - h * 0.10f)
                cubicTo(cx + dir * w * 0.20f, cy - h * 0.06f, cx + dir * w * 0.10f, cy - h * 0.11f, cx + dir * w * 0.05f, cy - h * 0.02f)
            },
            Path().apply {
                moveTo(cx + dir * w * 0.34f, cy + h * 0.04f)
                cubicTo(cx + dir * w * 0.24f, cy + h * 0.01f, cx + dir * w * 0.17f, cy + h * 0.10f, cx + dir * w * 0.06f, cy + h * 0.08f)
            },
            Path().apply {
                moveTo(cx + dir * w * 0.28f, cy + h * 0.18f)
                cubicTo(cx + dir * w * 0.20f, cy + h * 0.15f, cx + dir * w * 0.13f, cy + h * 0.23f, cx + dir * w * 0.06f, cy + h * 0.20f)
            },
            Path().apply {
                moveTo(cx + dir * w * 0.21f, cy - h * 0.29f)
                quadraticTo(cx + dir * w * 0.17f, cy - h * 0.21f, cx + dir * w * 0.27f, cy - h * 0.17f)
            }
        )

        for (s in sulci) {
            drawPath(s, color = pal.shellEdge.copy(alpha = 0.72f), style = Stroke(width = w * 0.024f, cap = StrokeCap.Round))
            drawPath(s, color = pal.primaryNeon.copy(alpha = 0.55f), style = Stroke(width = w * 0.009f, cap = StrokeCap.Round), blendMode = BlendMode.Screen)
            drawPath(s, color = Color.White.copy(alpha = 0.38f), style = Stroke(width = (w * 0.0035f).coerceAtLeast(0.8f), cap = StrokeCap.Round))
        }

        // Specular upper glass rim reflection
        val topLeft = if (isLeft) Offset(cx - w * 0.34f, cy - h * 0.32f) else Offset(cx + w * 0.04f, cy - h * 0.32f)
        drawArc(
            color = Color.White.copy(alpha = 0.36f),
            startAngle = if (isLeft) 195f else 265f,
            sweepAngle = 82f,
            useCenter = false,
            topLeft = topLeft,
            size = Size(w * 0.30f, h * 0.34f),
            style = Stroke(width = w * 0.015f, cap = StrokeCap.Round)
        )
    }
}

private data class CortexComposePalette(
    val shellTop: Color,
    val shellMid: Color,
    val shellDeep: Color,
    val shellEdge: Color,
    val primaryNeon: Color,
    val secondaryNeon: Color,
    val accentGold: Color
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
