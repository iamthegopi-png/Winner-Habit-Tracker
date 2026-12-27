package com.vibrant.habittracker

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// ============================================================================
// 1. LIVING STUDIO ENVIRONMENTS, LIQUID GLASS CARDS & SPRING MOTION
// ============================================================================
@Composable
fun LivingEnvironmentBackground(
    environment: StudioEnvironment,
    modifier: Modifier = Modifier
) {
    val hour = remember { LocalTime.now().hour }
    val (topCol, midCol, botCol, orb1Col, orb2Col) = remember(environment, hour) {
        if (environment == StudioEnvironment.AUTO_LIVING_SKY) {
            when (hour) {
                in 5..10 -> EnvPalette(
                    Color(0xFF0A1E32), Color(0xFF060D1A), Color(0xFF020408),
                    Color(0xFF38BDF8), Color(0xFFFBBF24)
                )
                in 11..16 -> EnvPalette(
                    Color(0xFF0B1830), Color(0xFF050A17), Color(0xFF020408),
                    Color(0xFF38BDF8), Color(0xFF34D399)
                )
                in 17..20 -> EnvPalette(
                    Color(0xFF1D102B), Color(0xFF0B0716), Color(0xFF030208),
                    Color(0xFFA855F7), Color(0xFFF97316)
                )
                else -> EnvPalette(
                    Color(0xFF090D1A), Color(0xFF04060D), Color(0xFF010205),
                    Color(0xFF6366F1), Color(0xFF38BDF8)
                )
            }
        } else {
            EnvPalette(
                Color(environment.topHex),
                Color(environment.midHex),
                Color(environment.bottomHex),
                Color(environment.orbPrimaryHex),
                Color(environment.orbSecondaryHex)
            )
        }
    }

    val animTop by animateColorAsState(topCol, tween(700), label = "envTop")
    val animMid by animateColorAsState(midCol, tween(700), label = "envMid")
    val animBot by animateColorAsState(botCol, tween(700), label = "envBot")
    val animOrb1 by animateColorAsState(orb1Col, tween(700), label = "envOrb1")
    val animOrb2 by animateColorAsState(orb2Col, tween(700), label = "envOrb2")

    val infinite = rememberInfiniteTransition(label = "livingEnvDrift")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(11000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auroraDrift"
    )

    val orbIntensity = if (environment == StudioEnvironment.OBSIDIAN_PRO) 0.11f else 0.24f

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(listOf(animTop, animMid, animBot))
        )

        val w = size.width
        val h = size.height

        val orb1Center = Offset(
            x = w * (0.18f + 0.16f * drift),
            y = h * (0.11f + 0.05f * drift)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(animOrb1.copy(alpha = orbIntensity), Color.Transparent),
                center = orb1Center,
                radius = (w * 0.68f).coerceAtLeast(1f)
            ),
            radius = w * 0.68f,
            center = orb1Center,
            blendMode = BlendMode.Screen
        )

        val orb2Center = Offset(
            x = w * (0.86f - 0.14f * drift),
            y = h * (0.42f - 0.06f * drift)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(animOrb2.copy(alpha = orbIntensity * 0.85f), Color.Transparent),
                center = orb2Center,
                radius = (w * 0.62f).coerceAtLeast(1f)
            ),
            radius = w * 0.62f,
            center = orb2Center,
            blendMode = BlendMode.Screen
        )
    }
}

private data class EnvPalette(
    val top: Color,
    val mid: Color,
    val bot: Color,
    val orb1: Color,
    val orb2: Color
)

fun Modifier.studioBounceClick(onClick: () -> Unit): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.962f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pressBounce"
    )
    val pressAlpha by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = tween(100),
        label = "pressAlpha"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            alpha = pressAlpha
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
}

@Composable
fun StudioGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    accentColor: Color = AppColors.BorderHighlight,
    accentAlpha: Float = 0.48f,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val clickMod = if (onClick != null) Modifier.studioBounceClick(onClick) else Modifier

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        AppColors.BgCardElevated.copy(alpha = 0.92f),
                        AppColors.BgCard.copy(alpha = 0.95f),
                        AppColors.BgSurface.copy(alpha = 0.98f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        AppColors.GlassTopHighlight,
                        accentColor.copy(alpha = accentAlpha),
                        AppColors.BorderSubtle.copy(alpha = 0.65f)
                    )
                ),
                shape = shape
            )
            .then(clickMod),
        content = content
    )
}

@Composable
fun StaggeredEntrance(
    index: Int,
    content: @Composable () -> Unit
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay((index.coerceAtMost(7) * 36L))
        anim.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }
    Box(
        modifier = Modifier.graphicsLayer {
            alpha = anim.value.coerceIn(0f, 1f)
            translationY = (1f - anim.value) * 24f
            scaleX = 0.975f + (0.025f * anim.value)
            scaleY = 0.975f + (0.025f * anim.value)
        }
    ) {
        content()
    }
}

@Composable
fun MicroSparkBurst(
    triggerCount: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(1f) }
    val angles = remember {
        List(12) { idx ->
            (idx * (2.0 * Math.PI / 12.0)) + (idx % 2) * 0.14
        }
    }

    LaunchedEffect(triggerCount) {
        if (triggerCount > 0) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 560, easing = LinearOutSlowInEasing)
            )
        }
    }

    if (progress.value < 0.99f) {
        Canvas(modifier = modifier) {
            val t = progress.value
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val maxRadius = size.minDimension * 0.72f
            val fade = (1f - t).coerceIn(0f, 1f)

            drawCircle(
                color = accentColor.copy(alpha = fade * 0.65f),
                radius = maxRadius * 0.85f * t,
                center = Offset(cx, cy),
                style = Stroke(width = 2.4.dp.toPx() * fade)
            )

            angles.forEachIndexed { idx, angle ->
                val speed = if (idx % 2 == 0) 1.0f else 0.72f
                val dist = maxRadius * speed * t
                val px = cx + (cos(angle) * dist).toFloat()
                val py = cy + (sin(angle) * dist).toFloat()
                val dotColor = if (idx % 3 == 0) Color.White else accentColor
                drawCircle(
                    color = dotColor.copy(alpha = fade),
                    radius = (3.2f * fade + 0.8f).dp.toPx(),
                    center = Offset(px, py)
                )
            }
        }
    }
}

@Composable
fun RollingCounterText(
    text: String,
    color: Color,
    fontSize: TextUnit,
    fontWeight: FontWeight = FontWeight.ExtraBold,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (slideInVertically(tween(240, easing = FastOutSlowInEasing)) { -it / 2 } +
                fadeIn(tween(220))) togetherWith
                (slideOutVertically(tween(180)) { it / 2 } + fadeOut(tween(160)))
        },
        label = "rollingCounter",
        modifier = modifier
    ) { target ->
        Text(
            text = target,
            color = color,
            fontSize = fontSize,
            fontWeight = fontWeight,
            maxLines = 1
        )
    }
}

@Composable
fun rememberMidnightCountdownLabel(): String {
    var minuteTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            minuteTick += 1
        }
    }
    return remember(minuteTick) {
        val now = LocalTime.now()
        val minsLeft = ((23 - now.hour) * 60 + (60 - now.minute)).coerceAtLeast(1)
        val hrs = minsLeft / 60
        val mins = minsLeft % 60
        if (hrs > 0) "${hrs}h ${mins}m left today" else "${mins}m left today!"
    }
}

// ============================================================================
// 2. DAILY WIN RIBBON & ACTIVE ALARM BANNER
// ============================================================================
@Composable
fun DailyWinRibbonCard(
    winFraction: Float,
    completedCount: Int,
    totalCount: Int,
    onJumpToExecute: () -> Unit
) {
    val countdownText = rememberMidnightCountdownLabel()
    val animatedFrac by animateFloatAsState(
        targetValue = winFraction.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "winRibbon"
    )
    val percent = (winFraction * 100f).toInt().coerceIn(0, 100)
    val isCrownDay = percent >= 100 && totalCount > 0
    val accent = when {
        isCrownDay -> AppColors.SolarGold
        percent >= 75 -> AppColors.MintGlow
        percent >= 50 -> AppColors.CyberCyan
        else -> AppColors.ElectricViolet
    }

    StudioGlassCard(
        cornerRadius = 22.dp,
        accentColor = accent,
        accentAlpha = 0.65f,
        onClick = onJumpToExecute,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isCrownDay) "👑 CROWN DAY UNLOCKED" else "⚡ DAILY WIN MOMENTUM",
                        color = accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    )
                    Surface(
                        color = accent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "$percent%",
                            color = accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }

                Text(
                    text = "⏳ $countdownText",
                    color = if (percent < 50) AppColors.SunsetCoral else AppColors.TextSecondary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(9.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(AppColors.BgSurface)
                    .border(0.6.dp, AppColors.BorderSubtle, RoundedCornerShape(4.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedFrac)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(AppColors.CyberCyan, AppColors.MintGlow, AppColors.SolarGold)
                            )
                        )
                )
            }

            Spacer(Modifier.height(9.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val milestones = listOf(
                    25 to "⚡ 25%",
                    50 to "🔥 50%",
                    75 to "💎 75%",
                    100 to "👑 100%"
                )
                milestones.forEach { (threshold, label) ->
                    val reached = percent >= threshold && totalCount > 0
                    Surface(
                        color = if (reached) accent.copy(alpha = 0.22f) else AppColors.BgSurface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            width = 0.8.dp,
                            color = if (reached) accent else AppColors.BorderSubtle
                        )
                    ) {
                        Text(
                            text = label,
                            color = if (reached) Color.White else AppColors.TextMuted,
                            fontSize = 10.sp,
                            fontWeight = if (reached) FontWeight.ExtraBold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (!isCrownDay && totalCount > 0) {
                Spacer(Modifier.height(8.dp))
                val remaining = (totalCount - completedCount).coerceAtLeast(0)
                Text(
                    text = "$remaining left to claim your 👑 Crown Day • Tap to launch Autopilot →",
                    color = AppColors.Platinum,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun ActiveAlarmRingingBanner(
    snoozeMinutes: Int = 15,
    autoSnoozeEnabled: Boolean = true,
    onSilence: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "alarmBannerPulse")
    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulseA"
    )

    StudioGlassCard(
        cornerRadius = 16.dp,
        accentColor = AppColors.CrimsonRose,
        accentAlpha = pulseAlpha,
        onClick = onSilence,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppColors.CrimsonRose.copy(alpha = 0.20f))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.VolumeOff, contentDescription = null, tint = AppColors.SolarGold)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "🔊 Reminder Alarm Active",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = if (autoSnoozeEnabled) {
                            "Press Power/Volume to silence & auto-snooze ${snoozeMinutes}m, or tap Silence"
                        } else {
                            "Tap here, swipe notification, or press Volume/Power to silence"
                        },
                        color = AppColors.Platinum,
                        fontSize = 10.5.sp
                    )
                }
            }
            Surface(color = AppColors.SolarGold, shape = RoundedCornerShape(10.dp)) {
                Text(
                    text = "SILENCE",
                    color = Color.Black,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

// ============================================================================
// 3. 3D METALLIC ALPHA LOGO, TITANIUM TOP BAR & SPRING-GLIDING BOTTOM DOCK
// ============================================================================
@Composable
fun AlphaTitaniumLogo(
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Canvas(
        modifier = modifier
            .size(42.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF152038), Color(0xFF080C15), Color(0xFF0E1728))
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        AppColors.Platinum.copy(alpha = 0.6f),
                        AppColors.CyberCyan.copy(alpha = 0.6f),
                        AppColors.BorderSubtle
                    )
                ),
                shape = RoundedCornerShape(13.dp)
            )
            .studioBounceClick(onClick)
    ) {
        val w = size.width
        val h = size.height

        val plate = Path().apply {
            moveTo(w * 0.50f, h * 0.13f)
            lineTo(w * 0.80f, h * 0.27f)
            lineTo(w * 0.84f, h * 0.60f)
            lineTo(w * 0.50f, h * 0.87f)
            lineTo(w * 0.16f, h * 0.60f)
            lineTo(w * 0.20f, h * 0.27f)
            close()
        }
        drawPath(
            path = plate,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF23304B), Color(0xFF0A101B)),
                start = Offset.Zero,
                end = Offset(w, h)
            )
        )

        val leftFacet = Path().apply {
            moveTo(w * 0.50f, h * 0.13f)
            lineTo(w * 0.20f, h * 0.27f)
            lineTo(w * 0.16f, h * 0.60f)
            lineTo(w * 0.50f, h * 0.87f)
            close()
        }
        drawPath(leftFacet, color = Color.White.copy(alpha = 0.09f))
        drawPath(
            path = plate,
            brush = Brush.linearGradient(listOf(AppColors.CyberCyan, AppColors.MintGlow)),
            style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
        )

        val leftAlpha = Path().apply {
            moveTo(w * 0.50f, h * 0.24f)
            lineTo(w * 0.29f, h * 0.72f)
            lineTo(w * 0.39f, h * 0.72f)
            lineTo(w * 0.50f, h * 0.44f)
            close()
        }
        val rightAlpha = Path().apply {
            moveTo(w * 0.50f, h * 0.24f)
            lineTo(w * 0.71f, h * 0.72f)
            lineTo(w * 0.61f, h * 0.72f)
            lineTo(w * 0.50f, h * 0.44f)
            close()
        }
        drawPath(leftAlpha, color = Color(0xFFF8FAFC))
        drawPath(rightAlpha, color = Color(0xFF94A3B8))

        val strike = Path().apply {
            moveTo(w * 0.28f, h * 0.59f)
            lineTo(w * 0.50f, h * 0.49f)
            lineTo(w * 0.50f, h * 0.57f)
            lineTo(w * 0.72f, h * 0.47f)
        }
        drawPath(
            path = strike,
            color = AppColors.MintGlow,
            style = Stroke(
                width = 2.5.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        drawCircle(
            color = AppColors.SolarGold,
            radius = 2.dp.toPx(),
            center = Offset(w * 0.50f, h * 0.22f)
        )
    }
}

@Composable
fun AlphaTitaniumTopBar(
    vm: HabitTrackerViewModel,
    onOpenSentinelSheet: () -> Unit,
    onOpenEnvironmentStudio: () -> Unit,
    onOpenNotifShield: () -> Unit,
    onOpenTimer: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenCloud: () -> Unit
) {
    val xpProg by animateFloatAsState(
        targetValue = vm.xpProgressInLevel,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "xpBar"
    )
    val stats = vm.cachedCharacterStats.value
    val notifHealth = vm.notificationHealth.value
    val shields = vm.streakShields.intValue
    val hasLinkedAutoSync = !vm.linkedAutoBackupUri.value.isNullOrBlank()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .studioBounceClick(onOpenSentinelSheet)
                .padding(end = 6.dp)
        ) {
            AlphaTitaniumLogo(onClick = onOpenSentinelSheet)

            Spacer(Modifier.width(9.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = stats.stage.title,
                        color = AppColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        color = AppColors.MintGlow.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(0.8.dp, AppColors.MintGlow.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "Lv.${vm.userLevel}",
                            color = AppColors.MintGlow,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }

                Spacer(Modifier.height(5.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    LinearProgressIndicator(
                        progress = { xpProg },
                        color = Color(stats.stage.primaryColorHex),
                        trackColor = AppColors.BgCardElevated,
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${vm.userXp.intValue} XP • 🛡️$shields",
                        color = AppColors.TextSecondary,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            HeaderActionButton(
                icon = Icons.Default.Palette,
                tint = Color(vm.studioEnvironment.value.orbPrimaryHex),
                onClick = onOpenEnvironmentStudio
            )

            Box {
                HeaderActionButton(
                    icon = Icons.Default.NotificationsActive,
                    tint = if (notifHealth.allHealthy) AppColors.MintGlow else AppColors.SolarGold,
                    onClick = onOpenNotifShield
                )
                if (!notifHealth.allHealthy) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(3.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(AppColors.CrimsonRose)
                    )
                }
            }

            HeaderActionButton(
                icon = Icons.Default.Timer,
                tint = AppColors.CyberCyan,
                onClick = onOpenTimer
            )
            HeaderActionButton(
                icon = Icons.Default.ShowChart,
                tint = AppColors.Platinum,
                onClick = onOpenAnalytics
            )
            HeaderActionButton(
                icon = if (hasLinkedAutoSync || vm.connectedGoogleEmail.value != null) {
                    Icons.Default.CloudDone
                } else {
                    Icons.Default.CloudUpload
                },
                tint = if (hasLinkedAutoSync) {
                    AppColors.MintGlow
                } else {
                    AppColors.ElectricViolet
                },
                onClick = onOpenCloud
            )
        }
    }
}

@Composable
fun HeaderActionButton(
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(
                Brush.verticalGradient(
                    listOf(AppColors.BgCardElevated, AppColors.BgCard)
                )
            )
            .border(
                width = 0.8.dp,
                brush = Brush.verticalGradient(
                    listOf(AppColors.GlassTopHighlight, AppColors.BorderSubtle)
                ),
                shape = RoundedCornerShape(11.dp)
            )
            .studioBounceClick(onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp))
    }
}

@Composable
fun StudioTitaniumBottomDock(
    currentTab: Int,
    executeBadgeCount: Int = 0,
    onSelectTab: (Int) -> Unit
) {
    val items = remember {
        listOf(
            Triple(0, "Habits", Icons.Default.GridOn),
            Triple(1, "Goals", Icons.Default.Flag),
            Triple(2, "Tasks", Icons.Default.CheckCircle),
            Triple(3, "Execute", Icons.Default.RocketLaunch),
            Triple(4, "Sanctuary", Icons.Default.AutoAwesome)
        )
    }

    Surface(
        color = AppColors.BgSurface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        border = BorderStroke(
            width = 0.9.dp,
            brush = Brush.verticalGradient(
                listOf(AppColors.GlassTopHighlight, AppColors.BorderSubtle)
            )
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp)
                .height(50.dp)
        ) {
            val slotWidth = maxWidth / items.size
            val capsuleOffset by animateDpAsState(
                targetValue = slotWidth * currentTab.coerceIn(0, items.lastIndex),
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "dockCapsule"
            )

            Box(
                modifier = Modifier
                    .offset(x = capsuleOffset)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .padding(horizontal = 3.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                AppColors.MintGlow.copy(alpha = 0.22f),
                                AppColors.CyberCyan.copy(alpha = 0.10f)
                            )
                        )
                    )
                    .border(
                        width = 0.9.dp,
                        color = AppColors.MintGlow.copy(alpha = 0.48f),
                        shape = RoundedCornerShape(16.dp)
                    )
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { (index, title, icon) ->
                    val selected = currentTab == index
                    val tint by animateColorAsState(
                        targetValue = when {
                            selected && index == 3 -> AppColors.CyberCyan
                            selected -> AppColors.MintGlow
                            else -> AppColors.TextSecondary
                        },
                        animationSpec = tween(200),
                        label = "dockTint"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.12f else 1.0f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "dockIconScale"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .studioBounceClick { onSelectTab(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = title,
                                    tint = tint,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        }
                                )
                                if (index == 3 && executeBadgeCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 4.dp, y = (-2).dp)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(AppColors.SolarGold)
                                    )
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = title,
                                color = tint,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ActiveFocusTimerBanner(
    vm: HabitTrackerViewModel,
    onExpand: () -> Unit
) {
    val context = LocalContext.current
    val rem = vm.focusRemainingSeconds.longValue
    val timeFormatted = String.format(Locale.US, "%02d:%02d", rem / 60, rem % 60)

    StudioGlassCard(
        cornerRadius = 16.dp,
        accentColor = AppColors.CyberCyan,
        accentAlpha = 0.7f,
        onClick = onExpand,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Timer, contentDescription = null, tint = AppColors.CyberCyan)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = vm.activeFocusTitle.value,
                        color = AppColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val sub = if (vm.ambientSoundMode.value != AmbientSoundMode.OFF) {
                        "${vm.ambientSoundMode.value.icon} ${vm.ambientSoundMode.value.label} playing"
                    } else {
                        "Focus session active • Tap to expand"
                    }
                    Text(text = sub, color = AppColors.TextSecondary, fontSize = 11.sp)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = timeFormatted,
                    color = AppColors.CyberCyan,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = { vm.togglePauseFocusTimer(context) },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = if (vm.isFocusTimerRunning.value) {
                            Icons.Default.Pause
                        } else {
                            Icons.Default.PlayArrow
                        },
                        contentDescription = "Pause or Resume",
                        tint = AppColors.TextPrimary
                    )
                }
            }
        }
    }
}

// ============================================================================
// 4. AETHER SPATIAL NEURAL CORTEX CHAMBER & KINETIC WIDGET COMMAND CENTER
// ============================================================================
@Composable
private fun SpatialVitalityRingBadge(
    percent: Int,
    primaryColor: Color,
    secondaryColor: Color,
    size: Dp = 46.dp
) {
    val animFrac by animateFloatAsState(
        targetValue = (percent.coerceIn(0, 100) / 100f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "vitalityRingBadge"
    )

    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 4.2.dp.toPx()
            drawCircle(color = Color.Black.copy(alpha = 0.34f))
            drawCircle(
                color = Color.White.copy(alpha = 0.16f),
                style = Stroke(width = stroke)
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(primaryColor, secondaryColor, primaryColor)),
                startAngle = -90f,
                sweepAngle = 360f * animFrac,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Text(
            text = "${percent.coerceIn(0, 100)}%",
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
fun BrainMoodDashboardCard(
    snapshot: BrainMoodSnapshot,
    onOpenWidgetStudio: () -> Unit
) {
    val bgStart by animateColorAsState(Color(snapshot.bgStartHex), tween(550), label = "brainBg1")
    val bgEnd by animateColorAsState(Color(snapshot.bgEndHex), tween(550), label = "brainBg2")
    val accentNeon by animateColorAsState(Color(snapshot.borderHex), tween(550), label = "brainBorder")
    val secondaryNeon = when (snapshot.mood) {
        BrainMoodState.RADIANT_HAPPY -> AppColors.CyberCyan
        BrainMoodState.FOCUSED_GOOD -> AppColors.ElectricViolet
        BrainMoodState.TIRED_SLIPPING -> AppColors.SunsetCoral
        BrainMoodState.ROTTEN_SAD -> AppColors.CrimsonRose
    }
    var tapPulseSignal by remember { mutableIntStateOf(0) }

    val infinite = rememberInfiniteTransition(label = "aetherChamberDrift")
    val chamberDrift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "chamberDrift"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .background(Brush.linearGradient(listOf(bgStart, bgEnd)))
            .border(
                width = 1.2.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.36f), accentNeon.copy(alpha = 0.78f), Color.White.copy(alpha = 0.08f))
                ),
                shape = RoundedCornerShape(30.dp)
            )
            .studioBounceClick(onOpenWidgetStudio)
    ) {
        // Spatial Volumetric Chamber Lighting & Precision HUD Arcs
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val glowCenter = Offset(w * (0.78f - 0.06f * chamberDrift), h * 0.48f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentNeon.copy(alpha = 0.24f), Color.Transparent),
                    center = glowCenter,
                    radius = (h * 0.95f).coerceAtLeast(1f)
                ),
                radius = h * 0.95f,
                center = glowCenter,
                blendMode = BlendMode.Screen
            )
            drawArc(
                color = accentNeon.copy(alpha = 0.14f),
                startAngle = -65f,
                sweepAngle = 155f,
                useCenter = false,
                topLeft = Offset(w * 0.48f, -h * 0.22f),
                size = Size(h * 1.42f, h * 1.42f),
                style = Stroke(width = 1.2.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 17.dp, vertical = 15.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = accentNeon.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(0.7.dp, accentNeon.copy(alpha = 0.50f))
                        ) {
                            Text(
                                text = "AETHER • ${snapshot.mood.badgeText}",
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.7.sp,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                        Surface(
                            color = Color.White.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = snapshot.mood.frequencyLabel,
                                color = accentNeon,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(9.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SpatialVitalityRingBadge(
                            percent = snapshot.vitalityPercent,
                            primaryColor = accentNeon,
                            secondaryColor = secondaryNeon,
                            size = 46.dp
                        )
                        Column {
                            RollingCounterText(
                                text = snapshot.ratioText,
                                color = Color.White,
                                fontSize = 27.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = snapshot.subtitleText,
                                color = Color.White.copy(alpha = 0.80f),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.height(7.dp))

                    Text(
                        text = snapshot.urgencyText,
                        color = when (snapshot.mood) {
                            BrainMoodState.RADIANT_HAPPY -> AppColors.MintGlow
                            BrainMoodState.ROTTEN_SAD -> Color(0xFFFDA4AF)
                            else -> AppColors.SolarGold
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(2.dp))

                    Text(
                        text = snapshot.mood.neuralStateDesc,
                        color = Color.White.copy(alpha = 0.82f),
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(8.dp))

                // Interactive Tap-to-Fire Holographic 3D Neural Cortex Viewport
                Box(
                    modifier = Modifier
                        .size(112.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(accentNeon.copy(alpha = 0.16f), Color.Black.copy(alpha = 0.34f))
                            )
                        )
                        .border(1.dp, accentNeon.copy(alpha = 0.42f), CircleShape)
                        .clickable { tapPulseSignal += 1 },
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = snapshot.mood,
                        transitionSpec = {
                            (scaleIn(
                                initialScale = 0.84f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                            ) + fadeIn(tween(260))) togetherWith fadeOut(tween(150))
                        },
                        label = "aetherCortexMorph"
                    ) { mood ->
                        StudioBrainAnimatedCanvas(
                            mood = mood,
                            animateMotion = true,
                            tapPulseSignal = tapPulseSignal,
                            modifier = Modifier.size(104.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = snapshot.breakdownText,
                    color = Color.White.copy(alpha = 0.82f),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Aether Cortex & Widgets →",
                    color = accentNeon,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
fun BrainMoodWidgetStudioModal(
    vm: HabitTrackerViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val liveSnapshot = vm.cachedBrainSnapshot.value
    val selectedColorPref = vm.brainWidgetColorPref.value
    val selectedSurface = vm.widgetSurfaceStyle.value
    var previewMoodOverride by remember { mutableStateOf<BrainMoodState?>(null) }
    var tapPulseSignal by remember { mutableIntStateOf(0) }

    val displayedSnapshot = remember(liveSnapshot, previewMoodOverride, selectedColorPref, selectedSurface) {
        previewMoodOverride?.let {
            BrainMoodCalculator.buildPreviewSnapshot(it, selectedColorPref, selectedSurface)
        } ?: liveSnapshot
    }

    val bgStart by animateColorAsState(Color(displayedSnapshot.bgStartHex), tween(450), label = "studioBg1")
    val bgEnd by animateColorAsState(Color(displayedSnapshot.bgEndHex), tween(450), label = "studioBg2")
    val borderCol by animateColorAsState(
        Color(displayedSnapshot.borderHex).copy(alpha = 0.78f),
        tween(450),
        label = "studioBorder"
    )
    val secondaryCol = when (displayedSnapshot.mood) {
        BrainMoodState.RADIANT_HAPPY -> AppColors.CyberCyan
        BrainMoodState.FOCUSED_GOOD -> AppColors.ElectricViolet
        BrainMoodState.TIRED_SLIPPING -> AppColors.SunsetCoral
        BrainMoodState.ROTTEN_SAD -> AppColors.CrimsonRose
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = AppColors.BgDeep,
            shape = RoundedCornerShape(30.dp),
            border = BorderStroke(1.2.dp, borderCol),
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "🧠 AETHER CORTEX & WIDGET STUDIO",
                            color = AppColors.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = "Tap the 3D Cortex to fire synapses • Pin Kinetic HUDs in 1 tap",
                            color = AppColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = AppColors.TextSecondary)
                    }
                }

                Spacer(Modifier.height(14.dp))

                // True-to-Life Interactive Preview of the v12.0 Aether Neural Cortex Pro Widget
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(228.dp)
                        .clip(RoundedCornerShape(30.dp))
                        .background(Brush.linearGradient(listOf(bgStart, bgEnd)))
                        .border(
                            width = 1.4.dp,
                            brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.42f), borderCol)),
                            shape = RoundedCornerShape(30.dp)
                        )
                        .clickable { tapPulseSignal += 1 }
                        .padding(16.dp)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "AETHER CORTEX • ${displayedSnapshot.mood.badgeText} • ${displayedSnapshot.mood.frequencyLabel}",
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Surface(color = Color.White.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                                    Text("🔇", fontSize = 10.sp, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                                }
                                Surface(color = Color.White.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                                    Text("↻", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp))
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SpatialVitalityRingBadge(
                                        percent = displayedSnapshot.vitalityPercent,
                                        primaryColor = Color(displayedSnapshot.borderHex),
                                        secondaryColor = secondaryCol,
                                        size = 44.dp
                                    )
                                    Column {
                                        RollingCounterText(
                                            text = displayedSnapshot.ratioText,
                                            color = Color.White,
                                            fontSize = 23.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = displayedSnapshot.subtitleText,
                                            color = Color.White.copy(alpha = 0.78f),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Spacer(Modifier.height(7.dp))

                                Text(
                                    text = displayedSnapshot.headlineText,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 18.sp
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = displayedSnapshot.urgencyText,
                                    color = if (displayedSnapshot.mood == BrainMoodState.ROTTEN_SAD) {
                                        Color(0xFFFDA4AF)
                                    } else {
                                        AppColors.SolarGold
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(Modifier.height(7.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Brush.horizontalGradient(listOf(AppColors.CyberCyan, AppColors.MintGlow)))
                                        .padding(horizontal = 11.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "🚀 2m Ignite",
                                        color = Color(0xFF020617),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            AnimatedContent(
                                targetState = displayedSnapshot.mood,
                                transitionSpec = {
                                    (scaleIn(
                                        initialScale = 0.80f,
                                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                                    ) + fadeIn(tween(260))) togetherWith fadeOut(tween(150))
                                },
                                label = "aetherStudioCortex"
                            ) { mood ->
                                StudioBrainAnimatedCanvas(
                                    mood = mood,
                                    animateMotion = true,
                                    tapPulseSignal = tapPulseSignal,
                                    modifier = Modifier.size(144.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                StudioGlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "SIMULATE NEURAL CORTEX STATES",
                            color = AppColors.TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = previewMoodOverride == null,
                                    onClick = { previewMoodOverride = null },
                                    label = { Text("Live Now", fontSize = 11.sp) }
                                )
                            }
                            items(BrainMoodState.entries) { mood ->
                                FilterChip(
                                    selected = previewMoodOverride == mood,
                                    onClick = {
                                        previewMoodOverride = mood
                                        tapPulseSignal += 1
                                    },
                                    label = { Text(mood.label, fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                StudioGlassCard(cornerRadius = 20.dp, accentColor = AppColors.CyberCyan, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "SPATIAL GLASS MATERIAL (ALL 3 WIDGETS)",
                            color = AppColors.CyberCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WidgetSurfaceStyle.entries.forEach { style ->
                                val active = selectedSurface == style
                                Surface(
                                    color = if (active) AppColors.CyberCyan.copy(alpha = 0.20f) else AppColors.BgSurface,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        width = if (active) 1.2.dp else 0.8.dp,
                                        color = if (active) AppColors.CyberCyan else AppColors.BorderSubtle
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { vm.setWidgetSurfaceStyle(context, style) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = style.label,
                                            color = if (active) Color.White else AppColors.TextSecondary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                StudioGlassCard(cornerRadius = 20.dp, accentColor = AppColors.MintGlow, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Text(
                            text = "🚀 PIN KINETIC HUD WIDGETS (1-TAP)",
                            color = AppColors.MintGlow,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )

                        ProWidgetPinCardRow(
                            emoji = "🧠",
                            title = "Aether Neural Cortex Pro",
                            subtitle = "512px Holographic Cortex • Vitality Ring • Urgency • 🚀 Ignite",
                            accent = AppColors.CyberCyan,
                            onPin = {
                                ProWidgetPinHelper.requestPinWidget(
                                    context,
                                    BrainMoodWidgetProvider::class.java,
                                    "Aether Neural Cortex Pro"
                                )
                            }
                        )

                        ProWidgetPinCardRow(
                            emoji = "⚡",
                            title = "Alpha Habits Kinetic HUD",
                            subtitle = "5 Habits • ⚡ Mini-Win • ✓ Full Complete/Stop • Urgent Rim",
                            accent = AppColors.MintGlow,
                            onPin = {
                                ProWidgetPinHelper.requestPinWidget(
                                    context,
                                    HabitWidgetProvider::class.java,
                                    "Alpha Habits Kinetic HUD"
                                )
                            }
                        )

                        ProWidgetPinCardRow(
                            emoji = "🎯",
                            title = "Alpha Missions Kinetic HUD",
                            subtitle = "5 Priority Missions • + Quick Add • Urgent P1 Alerts",
                            accent = AppColors.SolarGold,
                            onPin = {
                                ProWidgetPinHelper.requestPinWidget(
                                    context,
                                    TaskWidgetProvider::class.java,
                                    "Alpha Missions Kinetic HUD"
                                )
                            }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                StudioGlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "CORTEX CHAMBER COLOR SPECTRUM",
                            color = AppColors.TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = "Automatically enters crimson decay-risk mode if habits remain unfinished late at night.",
                            color = AppColors.TextMuted,
                            fontSize = 11.sp
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            BrainWidgetColorPref.entries.forEach { pref ->
                                val active = selectedColorPref == pref
                                val accentDot = when (pref) {
                                    BrainWidgetColorPref.AUTO_DYNAMIC -> AppColors.CyberCyan
                                    BrainWidgetColorPref.EMERALD_GREEN -> AppColors.MintGlow
                                    BrainWidgetColorPref.SAPPHIRE_BLUE -> Color(0xFF3B82F6)
                                    BrainWidgetColorPref.COSMIC_PURPLE -> AppColors.ElectricViolet
                                    BrainWidgetColorPref.OBSIDIAN_TITANIUM -> AppColors.Platinum
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) accentDot.copy(alpha = 0.16f) else AppColors.BgSurface)
                                        .border(
                                            width = 0.9.dp,
                                            color = if (active) accentDot else AppColors.BorderSubtle,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { vm.setBrainWidgetColorPref(context, pref) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(accentDot)
                                        )
                                        Text(
                                            text = pref.label,
                                            color = if (active) Color.White else AppColors.TextSecondary,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 13.sp
                                        )
                                    }
                                    if (active) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = accentDot,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Button(
                    onClick = {
                        ProWidgetPinHelper.updateAllAppWidgets(context)
                        Toast.makeText(context, "✨ All 3 Kinetic HUD Widgets synced!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.MintGlow),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sync All Home Screen Widgets Now", color = Color.Black, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun ProWidgetPinCardRow(
    emoji: String,
    title: String,
    subtitle: String,
    accent: Color,
    onPin: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(AppColors.BgSurface)
            .border(0.8.dp, accent.copy(alpha = 0.40f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            Text(emoji, fontSize = 22.sp)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(title, color = AppColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(subtitle, color = AppColors.TextSecondary, fontSize = 10.5.sp, lineHeight = 14.sp)
            }
        }
        Surface(
            color = accent,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.studioBounceClick(onPin)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.PushPin, contentDescription = null, tint = Color.Black, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(3.dp))
                Text("Pin", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
            }
        }
    }
}

// ============================================================================
// 5. DARK KNIGHT SENTINEL HERO CARD & ARMORY MODAL (Kept Intact)
// ============================================================================
@Composable
fun SentinelHeroCard(
    vm: HabitTrackerViewModel,
    onOpenSentinelSheet: () -> Unit
) {
    val context = LocalContext.current
    val stats = vm.cachedCharacterStats.value
    val stageColor = Color(stats.stage.primaryColorHex)
    val stageProg by animateFloatAsState(
        targetValue = stats.stageProgressFraction,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "armorProg"
    )

    StudioGlassCard(
        cornerRadius = 26.dp,
        accentColor = stageColor,
        accentAlpha = 0.65f,
        onClick = onOpenSentinelSheet,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DarkKnight3DCanvas(
                    stage = stats.stage,
                    animateStudioLight = true,
                    modifier = Modifier
                        .size(94.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.radialGradient(listOf(stageColor.copy(alpha = 0.18f), AppColors.BgDeep))
                        )
                        .border(1.dp, stageColor.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                )

                Spacer(Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = stageColor.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(7.dp)
                        ) {
                            Text(
                                text = "${stats.stage.formName.uppercase()} • ${stats.stage.title.uppercase()}",
                                color = stageColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = if (stats.comboMultiplier > 1f) "${stats.comboMultiplier}x" else "${stats.combatPower} CP",
                            color = AppColors.SolarGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Spacer(Modifier.height(5.dp))

                    Text(
                        text = stats.stage.suitName,
                        color = AppColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(4.dp))

                    LinearProgressIndicator(
                        progress = { stageProg },
                        color = stageColor,
                        trackColor = AppColors.BgCardElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )

                    Spacer(Modifier.height(3.dp))

                    Text(
                        text = stats.nextUpgradeRequirementText,
                        color = AppColors.TextSecondary,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CharacterMiniStatPill("STR", stats.strength, AppColors.CrimsonRose)
                        CharacterMiniStatPill("INT", stats.intellect, AppColors.CyberCyan)
                        CharacterMiniStatPill("WIL", stats.willpower, AppColors.SolarGold)
                        CharacterMiniStatPill("VIT", stats.vitality, AppColors.MintGlow)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Surface(
                color = AppColors.BgSurface.copy(alpha = 0.88f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.8.dp, AppColors.BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stats.heroSpeechBubble,
                        color = AppColors.Platinum,
                        fontSize = 11.sp,
                        fontStyle = FontStyle.Italic,
                        lineHeight = 16.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = { vm.triggerNewHeroMotivation(context) },
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(stageColor.copy(alpha = 0.18f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "New Coach Tip",
                            tint = stageColor,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CharacterMiniStatPill(label: String, value: Int, color: Color) {
    Surface(
        color = AppColors.BgCardElevated,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.8.dp, color.copy(alpha = 0.3f))
    ) {
        Text(
            text = "$label $value",
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun DarkKnightArmoryModal(
    vm: HabitTrackerViewModel,
    onDismiss: () -> Unit
) {
    val stats = vm.cachedCharacterStats.value
    var previewStage by remember { mutableStateOf(stats.stage) }
    val previewColor = Color(previewStage.primaryColorHex)
    val isPreviewUnlocked = stats.stage.stageNumber >= previewStage.stageNumber

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = AppColors.BgDeep,
            shape = RoundedCornerShape(30.dp),
            border = BorderStroke(1.2.dp, previewColor.copy(alpha = 0.75f)),
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "SENTINEL ARMORY",
                            color = AppColors.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Earned strictly through daily execution • Zero shortcuts",
                            color = AppColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = AppColors.TextSecondary)
                    }
                }

                Spacer(Modifier.height(12.dp))

                Box(contentAlignment = Alignment.TopEnd) {
                    DarkKnight3DCanvas(
                        stage = previewStage,
                        animateStudioLight = true,
                        modifier = Modifier
                            .size(216.dp)
                            .clip(RoundedCornerShape(30.dp))
                            .background(
                                Brush.radialGradient(
                                    listOf(previewColor.copy(alpha = 0.22f), AppColors.BgCard, AppColors.BgDeep)
                                )
                            )
                            .border(1.5.dp, previewColor.copy(alpha = 0.7f), RoundedCornerShape(30.dp))
                    )
                    Surface(
                        color = if (isPreviewUnlocked) AppColors.MintGlow else AppColors.BgCardElevated,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.padding(10.dp)
                    ) {
                        Text(
                            text = if (isPreviewUnlocked) "UNLOCKED" else "PREVIEW 🔒",
                            color = if (isPreviewUnlocked) Color.Black else AppColors.TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    text = "${previewStage.title} (${previewStage.formName})",
                    color = previewColor,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "${previewStage.suitName} • ${previewStage.armorUpgradeDetail}",
                    color = AppColors.Platinum,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stats.nextUpgradeRequirementText,
                    color = AppColors.SolarGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(16.dp))

                StudioGlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "EARNED DISCIPLINE PROFILE",
                                color = AppColors.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "CP ${stats.combatPower}",
                                color = AppColors.SolarGold,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp
                            )
                        }
                        EarnedStatProgressBar("💪 Strength (Fitness & Health Habits)", stats.strength, AppColors.CrimsonRose)
                        EarnedStatProgressBar("🧠 Intellect (Goals, Focus & Vault)", stats.intellect, AppColors.CyberCyan)
                        EarnedStatProgressBar("🔥 Willpower (Top-3, Ignitions & Streaks)", stats.willpower, AppColors.SolarGold)
                        EarnedStatProgressBar("🌿 Vitality (Journal & Consistency)", stats.vitality, AppColors.MintGlow)
                    }
                }

                Spacer(Modifier.height(16.dp))

                StudioGlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "STEP-BY-STEP ARMOR EVOLUTION (TAP TO PREVIEW)",
                            color = AppColors.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                        CharacterStage.entries.forEach { st ->
                            val unlocked = stats.stage.stageNumber >= st.stageNumber
                            val isSelected = previewStage == st
                            val stColor = Color(st.primaryColorHex)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        when {
                                            isSelected -> stColor.copy(alpha = 0.22f)
                                            unlocked -> stColor.copy(alpha = 0.08f)
                                            else -> AppColors.BgSurface
                                        }
                                    )
                                    .border(
                                        width = if (isSelected) 1.2.dp else 0.8.dp,
                                        color = if (isSelected) stColor else AppColors.BorderSubtle,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { previewStage = st }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${st.formName}: ${st.title}",
                                        color = if (unlocked || isSelected) stColor else AppColors.TextSecondary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = "${st.armorUpgradeDetail} • Req: ${st.minXpRequired} XP & ${st.minStreakRequired}d streak",
                                        color = AppColors.TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                                Icon(
                                    imageVector = if (unlocked) Icons.Default.Verified else Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = if (unlocked) AppColors.MintGlow else AppColors.TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EarnedStatProgressBar(label: String, statValue: Int, color: Color) {
    val ratio by animateFloatAsState(
        targetValue = (statValue / 240f).coerceIn(0.08f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "statBar"
    )
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = AppColors.TextSecondary, fontSize = 12.sp)
            Text("$statValue", color = color, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { ratio },
            color = color,
            trackColor = AppColors.BgCardElevated,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        )
    }
}

// ============================================================================
// 6. DAILY QUESTS, GPU 16-WEEK HEATMAP, SHARED BUTTONS & CELEBRATION OVERLAY
// ============================================================================
@Composable
fun DailyBonusQuestsRow(
    quests: List<DailyQuestStatus>,
    onClaimQuest: (DailyQuestStatus) -> Unit
) {
    if (quests.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "DAILY EXECUTION QUESTS",
            color = AppColors.TextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(quests, key = { it.id }) { q ->
                val readyToClaim = !q.isClaimed && q.isCompleted
                StudioGlassCard(
                    cornerRadius = 18.dp,
                    accentColor = if (readyToClaim) AppColors.MintGlow else AppColors.BorderSubtle,
                    accentAlpha = if (readyToClaim) 0.75f else 0.35f,
                    modifier = Modifier.width(178.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${q.emoji} ${q.title}",
                                color = AppColors.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${q.current.coerceAtMost(q.target)}/${q.target}",
                                color = AppColors.MintGlow,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = q.description,
                            color = AppColors.TextSecondary,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { (q.current.toFloat() / q.target.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            color = if (q.isCompleted) AppColors.MintGlow else AppColors.CyberCyan,
                            trackColor = AppColors.BgCardElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                        Spacer(Modifier.height(8.dp))
                        when {
                            q.isClaimed -> {
                                Text(
                                    text = "✓ Claimed",
                                    color = AppColors.TextMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            q.isCompleted -> {
                                Surface(
                                    color = AppColors.MintGlow,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .studioBounceClick { onClaimQuest(q) }
                                ) {
                                    Text(
                                        text = "Claim +${q.rewardXp} XP${if (q.grantsShield) " +🛡️" else ""}",
                                        color = Color.Black,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 4.dp, horizontal = 8.dp)
                                    )
                                }
                            }
                            else -> {
                                Text(
                                    text = "Reward: +${q.rewardXp} XP${if (q.grantsShield) " • +1 🛡️" else ""}",
                                    color = AppColors.SolarGold,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GpuSixteenWeekHeatmapCanvas(habit: Habit) {
    val today = remember { LocalDate.now() }
    val accent = habit.accentColor
    val partialAccent = accent.copy(alpha = 0.50f)
    val emptyCol = AppColors.BgCardElevated

    val cellStates = remember(habit.logs, habit.miniWinDates, today) {
        IntArray(16 * 7) { index ->
            val w = 15 - (index / 7)
            val d = 6 - (index % 7)
            val cellDate = today.minusDays((w * 7 + d).toLong())
            when {
                habit.isFullCompletedOn(cellDate) -> 2
                habit.isMiniWinOn(cellDate) || habit.valueOn(cellDate) > 0f -> 1
                else -> 0
            }
        }
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(98.dp)
    ) {
        val cols = 16
        val rows = 7
        val gap = 3.5.dp.toPx()
        val cellW = (size.width - gap * (cols - 1)) / cols
        val cellH = (size.height - gap * (rows - 1)) / rows
        val radius = CornerRadius(3.dp.toPx(), 3.dp.toPx())

        for (c in 0 until cols) {
            for (r in 0 until rows) {
                val color = when (cellStates[c * rows + r]) {
                    2 -> accent
                    1 -> partialAccent
                    else -> emptyCol
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(c * (cellW + gap), r * (cellH + gap)),
                    size = Size(cellW, cellH),
                    cornerRadius = radius
                )
            }
        }
    }
}

@Composable
fun SmallToolPillButton(
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(AppColors.BgCardElevated)
            .border(0.6.dp, AppColors.GlassTopHighlight, RoundedCornerShape(9.dp))
            .studioBounceClick(onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
    }
}

private data class StudioParticle(
    val vx: Float,
    val vy: Float,
    val color: Color,
    val size: Float
)

@Composable
fun StudioFullScreenCelebrationOverlay(
    stage: CharacterStage,
    title: String,
    subtitle: String,
    xpEarned: Int,
    level: Int,
    rank: String,
    onDismiss: () -> Unit
) {
    val particles = remember {
        List(56) {
            val angle = Random.nextDouble(0.0, 2.0 * Math.PI)
            val speed = Random.nextFloat() * 900f + 220f
            StudioParticle(
                vx = (cos(angle) * speed).toFloat(),
                vy = (sin(angle) * speed - 300f).toFloat(),
                color = AppColors.StudioPalette.random(),
                size = Random.nextFloat() * 8f + 4f
            )
        }
    }

    val anim = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        anim.animateTo(1f, tween(2000, easing = LinearOutSlowInEasing))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.80f))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = anim.value
            val cx = size.width * 0.5f
            val cy = size.height * 0.42f

            drawCircle(
                color = Color(stage.primaryColorHex).copy(alpha = (1f - t).coerceIn(0f, 1f)),
                radius = size.minDimension * 0.72f * t,
                center = Offset(cx, cy),
                style = Stroke(width = 4.dp.toPx())
            )

            particles.forEach { p ->
                val x = cx + p.vx * t
                val y = cy + p.vy * t + 0.5f * 1150f * t * t
                drawCircle(
                    color = p.color.copy(alpha = (1f - t * 0.85f).coerceIn(0f, 1f)),
                    radius = p.size,
                    center = Offset(x, y)
                )
            }
        }

        StudioGlassCard(
            cornerRadius = 30.dp,
            accentColor = Color(stage.primaryColorHex),
            accentAlpha = 0.85f,
            modifier = Modifier
                .padding(28.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                DarkKnight3DCanvas(
                    stage = stage,
                    animateStudioLight = true,
                    modifier = Modifier.size(106.dp)
                )
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = AppColors.MintGlow.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "+$xpEarned XP  •  Lv.$level $rank",
                        color = AppColors.MintGlow,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = title,
                    color = AppColors.TextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    color = AppColors.TextSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.MintGlow),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Continue", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
