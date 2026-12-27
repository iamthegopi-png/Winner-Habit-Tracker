package com.vibrant.habittracker

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.view.View
import android.widget.RemoteViews
import android.widget.Toast
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import android.graphics.Color as AColor

// Type-safe ARGB converter (prevents Kotlin Long-vs-Int hex mismatches)
private fun argb(hex: Long): Int = hex.toInt()

// ============================================================================
// 1. AETHER NEURAL TELEMETRY & PSYCHOLOGICAL URGENCY CALCULATOR
// ============================================================================
object BrainMoodCalculator {

    fun formatMidnightUrgency(
        remaining: Int,
        peakStreak: Int,
        nowTime: LocalTime = LocalTime.now()
    ): String {
        if (remaining <= 0) return "👑 Crown Day Locked In"
        val minsLeft = ((23 - nowTime.hour) * 60 + (60 - nowTime.minute)).coerceAtLeast(1)
        val hrs = minsLeft / 60
        val mins = minsLeft % 60
        val timeStr = if (hrs > 0) "${hrs}h${mins}m left" else "${mins}m left!"
        return when {
            peakStreak >= 3 && nowTime.hour >= 18 -> "⏳ $timeStr • Protect 🔥${peakStreak}d!"
            nowTime.hour >= 20 -> "⚠️ $timeStr • Finish $remaining now"
            else -> "⏳ $timeStr • $remaining to Crown Day"
        }
    }

    fun evaluate(
        habits: List<Habit>,
        tasks: List<TodoTask>,
        colorPref: BrainWidgetColorPref = BrainWidgetColorPref.AUTO_DYNAMIC,
        surfaceStyle: WidgetSurfaceStyle = WidgetSurfaceStyle.VIVID_STUDIO,
        nowTime: LocalTime = LocalTime.now(),
        today: LocalDate = LocalDate.now()
    ): BrainMoodSnapshot {
        val habitsTotal = habits.size
        val habitsDone = habits.count { it.isCompletedOn(today) }
        val peakStreak = habits.maxOfOrNull { it.currentStreak(today) } ?: 0

        val todayStr = today.toString()
        val relevantTasks = tasks.filter { task ->
            !task.isCompleted ||
                task.isRecurring ||
                task.lastCompletedDate == todayStr ||
                task.date == todayStr
        }
        val tasksTotal = relevantTasks.size
        val tasksDone = relevantTasks.count { it.isCompleted }

        val total = habitsTotal + tasksTotal
        val completed = habitsDone + tasksDone
        val remaining = (total - completed).coerceAtLeast(0)
        val ratio = if (total == 0) 1f else completed.toFloat() / total.toFloat()
        val hour = nowTime.hour

        val mood = when {
            total == 0 || ratio >= 0.85f -> BrainMoodState.RADIANT_HAPPY
            hour >= 20 && ratio < 0.75f -> BrainMoodState.ROTTEN_SAD
            hour >= 18 && ratio < 0.40f -> BrainMoodState.ROTTEN_SAD
            ratio >= 0.50f -> BrainMoodState.FOCUSED_GOOD
            hour < 14 && ratio >= 0.20f -> BrainMoodState.FOCUSED_GOOD
            else -> BrainMoodState.TIRED_SLIPPING
        }

        return buildSnapshot(
            mood = mood,
            completed = completed,
            total = total,
            remaining = remaining,
            habitsDone = habitsDone,
            habitsTotal = habitsTotal,
            tasksDone = tasksDone,
            tasksTotal = tasksTotal,
            peakStreak = peakStreak,
            nowTime = nowTime,
            colorPref = colorPref,
            surfaceStyle = surfaceStyle
        )
    }

    fun buildPreviewSnapshot(
        mood: BrainMoodState,
        colorPref: BrainWidgetColorPref,
        surfaceStyle: WidgetSurfaceStyle = WidgetSurfaceStyle.VIVID_STUDIO
    ): BrainMoodSnapshot {
        return when (mood) {
            BrainMoodState.RADIANT_HAPPY ->
                buildSnapshot(mood, 8, 8, 0, 4, 4, 4, 4, 14, LocalTime.of(19, 30), colorPref, surfaceStyle)
            BrainMoodState.FOCUSED_GOOD ->
                buildSnapshot(mood, 6, 8, 2, 3, 4, 3, 4, 9, LocalTime.of(14, 15), colorPref, surfaceStyle)
            BrainMoodState.TIRED_SLIPPING ->
                buildSnapshot(mood, 3, 8, 5, 2, 4, 1, 4, 5, LocalTime.of(17, 45), colorPref, surfaceStyle)
            BrainMoodState.ROTTEN_SAD ->
                buildSnapshot(mood, 1, 8, 7, 1, 4, 0, 4, 7, LocalTime.of(21, 40), colorPref, surfaceStyle)
        }
    }

    private fun buildSnapshot(
        mood: BrainMoodState,
        completed: Int,
        total: Int,
        remaining: Int,
        habitsDone: Int,
        habitsTotal: Int,
        tasksDone: Int,
        tasksTotal: Int,
        peakStreak: Int,
        nowTime: LocalTime,
        colorPref: BrainWidgetColorPref,
        surfaceStyle: WidgetSurfaceStyle
    ): BrainMoodSnapshot {
        val ratio = if (total == 0) 1f else completed.toFloat() / total.toFloat()
        val vitalityPct = (ratio * 100f).toInt().coerceIn(0, 100)
        val hour = nowTime.hour

        val subtitle = when {
            total == 0 -> "Add habits or missions"
            remaining == 0 -> "100% Crown Day"
            mood == BrainMoodState.ROTTEN_SAD -> "$remaining at risk • 🔥${peakStreak}d"
            else -> "$remaining left • 🔥${peakStreak}d"
        }

        val headline = when (mood) {
            BrainMoodState.RADIANT_HAPPY ->
                if (remaining == 0) "Peak flow\nunlocked" else "Gamma flow\nactive"
            BrainMoodState.FOCUSED_GOOD ->
                if (ratio >= 0.70f) "Final push\nto 100%" else "Locked in\non target"
            BrainMoodState.TIRED_SLIPPING ->
                if (hour < 12) "Ignite your\nfirst win" else "Break drift\nright now"
            BrainMoodState.ROTTEN_SAD ->
                if (hour >= 21 || ratio < 0.25f) "Rescue now\n1 Mini-Win" else "Save your\nstreak now"
        }

        val urgency = formatMidnightUrgency(remaining, peakStreak, nowTime)
        val themeColors = resolveThemeColors(mood, ratio, hour, colorPref, surfaceStyle)

        return BrainMoodSnapshot(
            mood = mood,
            completedCount = completed,
            totalCount = total,
            habitsDone = habitsDone,
            habitsTotal = habitsTotal,
            tasksDone = tasksDone,
            tasksTotal = tasksTotal,
            vitalityPercent = vitalityPct,
            peakStreakDays = peakStreak,
            ratioText = "$completed / $total",
            subtitleText = subtitle,
            headlineText = headline,
            breakdownText = "$habitsDone/$habitsTotal Habits • $tasksDone/$tasksTotal Tasks",
            urgencyText = urgency,
            bgStartHex = themeColors.startHex,
            bgEndHex = themeColors.endHex,
            borderHex = themeColors.borderHex,
            drawableResId = themeColors.drawableRes
        )
    }

    private fun resolveThemeColors(
        mood: BrainMoodState,
        ratio: Float,
        hour: Int,
        colorPref: BrainWidgetColorPref,
        surfaceStyle: WidgetSurfaceStyle
    ): WidgetThemeStyle {
        val emerald = WidgetThemeStyle(0xFF052E24L, 0xFF02070BL, 0xFF34D399L, R.drawable.widget_brain_bg_emerald)
        val blue = WidgetThemeStyle(0xFF0B1F47L, 0xFF020612L, 0xFF38BDF8L, R.drawable.widget_brain_bg_blue)
        val purple = WidgetThemeStyle(0xFF200E47L, 0xFF04030EL, 0xFFA855F7L, R.drawable.widget_brain_bg_purple)
        val amber = WidgetThemeStyle(0xFF331B05L, 0xFF070403L, 0xFFFBBF24L, R.drawable.widget_brain_bg_amber)
        val crimson = WidgetThemeStyle(0xFF3B0915L, 0xFF080205L, 0xFFF43F5EL, R.drawable.widget_brain_bg_crimson)
        val obsidian = WidgetThemeStyle(0xFF0B101CL, 0xFF010205L, 0xFF38BDF8L, R.drawable.widget_brain_bg_obsidian)
        val frosted = WidgetThemeStyle(0xFF121D33L, 0xFF040710L, 0xFFE2E8F0L, R.drawable.widget_brain_bg_frosted)

        if (surfaceStyle == WidgetSurfaceStyle.FROSTED_GLASS && mood != BrainMoodState.ROTTEN_SAD) {
            return frosted
        }
        if (surfaceStyle == WidgetSurfaceStyle.PURE_OLED && mood != BrainMoodState.ROTTEN_SAD) {
            return obsidian
        }
        if (colorPref == BrainWidgetColorPref.OBSIDIAN_TITANIUM && mood != BrainMoodState.ROTTEN_SAD) {
            return obsidian
        }

        return when (mood) {
            BrainMoodState.ROTTEN_SAD -> crimson
            BrainMoodState.TIRED_SLIPPING -> if (hour >= 16) amber else purple
            BrainMoodState.FOCUSED_GOOD -> when (colorPref) {
                BrainWidgetColorPref.EMERALD_GREEN -> emerald
                BrainWidgetColorPref.COSMIC_PURPLE -> purple
                BrainWidgetColorPref.SAPPHIRE_BLUE -> blue
                BrainWidgetColorPref.OBSIDIAN_TITANIUM -> obsidian
                BrainWidgetColorPref.AUTO_DYNAMIC -> if (ratio >= 0.68f) purple else blue
            }
            BrainMoodState.RADIANT_HAPPY -> when (colorPref) {
                BrainWidgetColorPref.SAPPHIRE_BLUE -> blue
                BrainWidgetColorPref.COSMIC_PURPLE -> purple
                BrainWidgetColorPref.OBSIDIAN_TITANIUM -> obsidian
                BrainWidgetColorPref.EMERALD_GREEN,
                BrainWidgetColorPref.AUTO_DYNAMIC -> emerald
            }
        }
    }

    private data class WidgetThemeStyle(
        val startHex: Long,
        val endHex: Long,
        val borderHex: Long,
        val drawableRes: Int
    )
}

// ============================================================================
// 2. 512px HD HOLOGRAPHIC 3D NEURAL CORTEX & SPATIAL GAUGE RENDERER
// ============================================================================
object BrainCharacterRenderer {

    fun renderCircularVitalityRingBitmap(
        percent: Int,
        primaryHex: Long,
        secondaryHex: Long,
        sizePx: Int = 180
    ): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = sizePx * 0.5f
        val cy = sizePx * 0.5f
        val stroke = sizePx * 0.105f
        val radius = sizePx * 0.40f
        val oval = RectF(cx - radius, cy - radius, cx + radius, cy + radius)

        // Recessed dark glass backing
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = argb(0x52000000L)
        }
        canvas.drawCircle(cx, cy, radius + stroke * 0.35f, bgPaint)

        // Subtle track ring
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            color = argb(0x2EFFFFFFL)
        }
        canvas.drawCircle(cx, cy, radius, trackPaint)

        val sweep = 360f * (percent.coerceIn(0, 100) / 100f)
        if (sweep > 2f) {
            // Soft outer neon bloom
            val bloomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = stroke * 1.45f
                strokeCap = Paint.Cap.ROUND
                color = argb(primaryHex)
                alpha = 90
                maskFilter = BlurMaskFilter(stroke * 0.7f, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawArc(oval, -90f, sweep, false, bloomPaint)

            // Crisp sweep gradient arc
            val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = stroke
                strokeCap = Paint.Cap.ROUND
                shader = SweepGradient(
                    cx,
                    cy,
                    intArrayOf(argb(primaryHex), argb(secondaryHex), argb(primaryHex)),
                    floatArrayOf(0f, 0.55f, 1f)
                )
            }
            canvas.save()
            canvas.rotate(-90f, cx, cy)
            canvas.drawArc(oval, 0f, sweep, false, arcPaint)
            canvas.restore()
        }

        // Crisp centered percentage numeral
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AColor.WHITE
            textSize = sizePx * 0.255f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val textY = cy - (textPaint.descent() + textPaint.ascent()) * 0.5f
        canvas.drawText("${percent.coerceIn(0, 100)}%", cx, textY, textPaint)

        return bmp
    }

    fun renderHudProgressBarBitmap(
        fraction: Float,
        startColor: Int,
        endColor: Int,
        widthPx: Int = 560,
        heightPx: Int = 24
    ): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val radius = heightPx / 2f

        p.style = Paint.Style.FILL
        p.color = argb(0x52000000L)
        canvas.drawRoundRect(RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat()), radius, radius, p)

        p.style = Paint.Style.STROKE
        p.strokeWidth = 1.6f
        p.color = argb(0x30FFFFFFL)
        canvas.drawRoundRect(RectF(1f, 1f, widthPx - 1f, heightPx - 1f), radius, radius, p)

        val clamped = fraction.coerceIn(0f, 1f)
        if (clamped > 0.01f) {
            val fillW = (widthPx * clamped).coerceAtLeast(heightPx.toFloat())
            p.style = Paint.Style.FILL
            p.shader = LinearGradient(
                0f, 0f, fillW, 0f,
                intArrayOf(startColor, endColor),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(RectF(0f, 0f, fillW, heightPx.toFloat()), radius, radius, p)
            p.shader = null

            // Specular upper glass reflection
            p.color = argb(0x66FFFFFFL)
            canvas.drawRoundRect(
                RectF(radius * 0.4f, 2.5f, fillW - radius * 0.4f, heightPx * 0.42f),
                radius * 0.5f,
                radius * 0.5f,
                p
            )

            // Luminous energy tip flare
            val tipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AColor.WHITE
                alpha = 235
                maskFilter = BlurMaskFilter(6f, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawCircle(fillW - radius * 0.6f, radius, radius * 0.48f, tipPaint)
        }
        return bmp
    }

    /**
     * Renders the flagship 512px HD Aether Holographic 3D Neural Cortex.
     * Anatomical dual-hemisphere translucent glass shell, glowing cortical sulci,
     * 24-node firing connectome, and spatial orbital telemetry ring.
     */
    fun renderBrainBitmap(mood: BrainMoodState, sizePx: Int = 512): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val w = sizePx.toFloat()
        val h = sizePx.toFloat()
        val cx = w * 0.50f
        val cy = h * 0.48f
        val pal = cortexPaletteFor(mood)

        // 1. Volumetric Chamber Backlight & Spatial Telemetry Ring
        val auraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = RadialGradient(
                cx,
                cy,
                w * 0.49f,
                intArrayOf(pal.coreGlow, pal.midGlow, argb(0x00000000L)),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, w * 0.49f, auraPaint)

        // Precision outer HUD orbital ring with degree ticks
        val hudRingR = w * 0.445f
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = w * 0.0055f
            color = pal.primaryNeon
            alpha = 115
        }
        canvas.drawCircle(cx, cy, hudRingR, ringPaint)

        val arcBloom = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = w * 0.011f
            strokeCap = Paint.Cap.ROUND
            color = pal.primaryNeon
            alpha = 200
            maskFilter = BlurMaskFilter((w * 0.014f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        val hudOval = RectF(cx - hudRingR, cy - hudRingR, cx + hudRingR, cy + hudRingR)
        canvas.drawArc(hudOval, -48f, 92f, false, arcBloom)
        canvas.drawArc(hudOval, 132f, 78f, false, arcBloom)

        val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = w * 0.004f
            color = pal.secondaryNeon
            alpha = 140
        }
        for (i in 0 until 24) {
            val rad = (i * 15.0) * PI / 180.0
            val rIn = hudRingR - w * (if (i % 6 == 0) 0.022f else 0.011f)
            val rOut = hudRingR + w * 0.006f
            canvas.drawLine(
                cx + (cos(rad) * rIn).toFloat(),
                cy + (sin(rad) * rIn).toFloat(),
                cx + (cos(rad) * rOut).toFloat(),
                cy + (sin(rad) * rOut).toFloat(),
                tickPaint
            )
        }

        // 2. Sculpted Translucent Brainstem Conduit (Lower Base)
        val stemPath = Path().apply {
            moveTo(cx - w * 0.055f, cy + h * 0.25f)
            cubicTo(cx - w * 0.048f, cy + h * 0.34f, cx - w * 0.070f, cy + h * 0.39f, cx - w * 0.045f, cy + h * 0.435f)
            lineTo(cx + w * 0.045f, cy + h * 0.435f)
            cubicTo(cx + w * 0.070f, cy + h * 0.39f, cx + w * 0.048f, cy + h * 0.34f, cx + w * 0.055f, cy + h * 0.25f)
            close()
        }
        val stemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = LinearGradient(
                cx, cy + h * 0.24f, cx, cy + h * 0.44f,
                intArrayOf(pal.primaryNeon, pal.shellDeep, argb(0x00000000L)),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(stemPath, stemPaint)

        // 3. Anatomical Dual-Hemisphere Translucent Glass Cerebrum
        val leftHemi = buildLeftHemispherePath(cx, cy, w, h)
        val rightHemi = buildRightHemispherePath(cx, cy, w, h)

        // Soft 3D elevation shadow beneath cortex
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = argb(0x8A000000L)
            maskFilter = BlurMaskFilter((w * 0.036f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        canvas.save()
        canvas.translate(0f, h * 0.025f)
        canvas.drawPath(leftHemi, shadowPaint)
        canvas.drawPath(rightHemi, shadowPaint)
        canvas.restore()

        // Inner glass fill with 3D directional dome illumination
        val hemiFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = RadialGradient(
                cx - w * 0.12f,
                cy - h * 0.16f,
                w * 0.56f,
                intArrayOf(pal.shellTop, pal.shellMid, pal.shellDeep, pal.shellEdge),
                floatArrayOf(0f, 0.36f, 0.74f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(leftHemi, hemiFillPaint)
        canvas.drawPath(rightHemi, hemiFillPaint)

        // 4. Sculpted Glowing Cortical Gyri, Subsurface Refraction & Fresnel Rim inside Hemispheres
        drawHemisphereInternalDetails(canvas, leftHemi, cx, cy, w, h, pal, isLeft = true)
        drawHemisphereInternalDetails(canvas, rightHemi, cx, cy, w, h, pal, isLeft = false)

        // Crisp glass silhouette edge rim
        val edgeGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = w * 0.014f
            color = pal.primaryNeon
            alpha = 155
            maskFilter = BlurMaskFilter((w * 0.012f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        val edgeCrispPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = w * 0.007f
            shader = LinearGradient(
                cx, cy - h * 0.36f, cx, cy + h * 0.34f,
                intArrayOf(argb(0xE6FFFFFFL), pal.primaryNeon, pal.secondaryNeon),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(leftHemi, edgeGlowPaint)
        canvas.drawPath(rightHemi, edgeGlowPaint)
        canvas.drawPath(leftHemi, edgeCrispPaint)
        canvas.drawPath(rightHemi, edgeCrispPaint)

        // 5. 24-Node Holographic Neural Connectome & Corpus Callosum Bridge
        drawStaticNeuralConnectome(canvas, cx, cy, w, h, pal, mood)

        return bitmap
    }

    private fun buildLeftHemispherePath(cx: Float, cy: Float, w: Float, h: Float): Path {
        val gap = w * 0.014f
        return Path().apply {
            moveTo(cx - gap, cy - h * 0.34f)
            // Frontal lobe top-left curve
            cubicTo(cx - w * 0.13f, cy - h * 0.36f, cx - w * 0.27f, cy - h * 0.27f, cx - w * 0.31f, cy - h * 0.13f)
            // Temporal lobe outer bulge
            cubicTo(cx - w * 0.39f, cy - h * 0.03f, cx - w * 0.39f, cy + h * 0.14f, cx - w * 0.29f, cy + h * 0.24f)
            // Occipital base curve
            cubicTo(cx - w * 0.22f, cy + h * 0.335f, cx - w * 0.07f, cy + h * 0.345f, cx - gap, cy + h * 0.27f)
            // Medial longitudinal fissure wall
            cubicTo(cx - w * 0.028f, cy + h * 0.10f, cx - w * 0.028f, cy - h * 0.14f, cx - gap, cy - h * 0.34f)
            close()
        }
    }

    private fun buildRightHemispherePath(cx: Float, cy: Float, w: Float, h: Float): Path {
        val gap = w * 0.014f
        return Path().apply {
            moveTo(cx + gap, cy - h * 0.34f)
            cubicTo(cx + w * 0.13f, cy - h * 0.36f, cx + w * 0.27f, cy - h * 0.27f, cx + w * 0.31f, cy - h * 0.13f)
            cubicTo(cx + w * 0.39f, cy - h * 0.03f, cx + w * 0.39f, cy + h * 0.14f, cx + w * 0.29f, cy + h * 0.24f)
            cubicTo(cx + w * 0.22f, cy + h * 0.335f, cx + w * 0.07f, cy + h * 0.345f, cx + gap, cy + h * 0.27f)
            cubicTo(cx + w * 0.028f, cy + h * 0.10f, cx + w * 0.028f, cy - h * 0.14f, cx + gap, cy - h * 0.34f)
            close()
        }
    }

    private fun drawHemisphereInternalDetails(
        c: Canvas,
        clipHemi: Path,
        cx: Float,
        cy: Float,
        w: Float,
        h: Float,
        pal: CortexBitmapPalette,
        isLeft: Boolean
    ) {
        val dir = if (isLeft) -1f else 1f
        c.save()
        c.clipPath(clipHemi)

        // Internal bioluminescent core glow
        val innerCore = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx + dir * w * 0.15f,
                cy - h * 0.02f,
                w * 0.24f,
                intArrayOf(pal.innerPlasma, argb(0x00000000L)),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawCircle(cx + dir * w * 0.15f, cy - h * 0.02f, w * 0.24f, innerCore)

        // Anatomical cortical gyri / sulci curves (smooth fluid geometry)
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
                quadTo(cx + dir * w * 0.17f, cy - h * 0.21f, cx + dir * w * 0.27f, cy - h * 0.17f)
            }
        )

        val trenchShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = w * 0.028f
            color = pal.shellEdge
            alpha = 180
            maskFilter = BlurMaskFilter((w * 0.012f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        val ridgeGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = w * 0.011f
            color = pal.primaryNeon
            alpha = 165
            maskFilter = BlurMaskFilter((w * 0.008f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        val ridgeSpecular = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = w * 0.0045f
            color = AColor.WHITE
            alpha = 175
        }

        for (s in sulci) {
            c.drawPath(s, trenchShadow)
            c.drawPath(s, ridgeGlow)
            c.save()
            c.translate(-w * 0.004f, -h * 0.005f)
            c.drawPath(s, ridgeSpecular)
            c.restore()
        }

        // Upper-left specular glass dome highlight
        val fresnel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = w * 0.018f
            color = argb(0x78FFFFFFL)
            maskFilter = BlurMaskFilter((w * 0.014f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        val arcRect = if (isLeft) {
            RectF(cx - w * 0.34f, cy - h * 0.32f, cx - w * 0.04f, cy + h * 0.02f)
        } else {
            RectF(cx + w * 0.04f, cy - h * 0.32f, cx + w * 0.34f, cy + h * 0.02f)
        }
        c.drawArc(arcRect, if (isLeft) 195f else 265f, 82f, false, fresnel)

        c.restore()
    }

    private fun drawStaticNeuralConnectome(
        c: Canvas,
        cx: Float,
        cy: Float,
        w: Float,
        h: Float,
        pal: CortexBitmapPalette,
        mood: BrainMoodState
    ) {
        // 12 precision normalized coordinates per hemisphere (24 total)
        val halfNodes = listOf(
            0.09f to -0.26f, 0.21f to -0.22f, 0.13f to -0.14f,
            0.28f to -0.10f, 0.08f to -0.04f, 0.22f to -0.01f,
            0.32f to 0.06f, 0.14f to 0.09f, 0.26f to 0.16f,
            0.09f to 0.19f, 0.19f to 0.26f, 0.07f to 0.27f
        )
        val links = listOf(
            0 to 1, 0 to 2, 1 to 3, 2 to 3, 2 to 4, 2 to 5,
            3 to 5, 3 to 6, 4 to 5, 4 to 7, 5 to 6, 5 to 7,
            6 to 8, 7 to 8, 7 to 9, 8 to 10, 9 to 10, 9 to 11, 10 to 11
        )

        val axonGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = w * 0.0085f
            color = pal.primaryNeon
            alpha = if (mood == BrainMoodState.ROTTEN_SAD) 85 else 150
            maskFilter = BlurMaskFilter((w * 0.008f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        val axonCore = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = w * 0.0032f
            color = AColor.WHITE
            alpha = if (mood == BrainMoodState.ROTTEN_SAD) 95 else 185
        }
        val nodeHalo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = pal.secondaryNeon
            alpha = 185
            maskFilter = BlurMaskFilter((w * 0.012f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        val nodeCore = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = AColor.WHITE
        }

        // Cross-hemisphere Corpus Callosum bridges
        listOf(0, 4, 7, 9).forEach { idx ->
            val (nx, ny) = halfNodes[idx]
            val y = cy + ny * h
            c.drawLine(cx - nx * w, y, cx + nx * w, y, axonGlow)
            c.drawLine(cx - nx * w, y, cx + nx * w, y, axonCore)
        }

        for (dir in listOf(-1f, 1f)) {
            for ((a, b) in links) {
                val (ax, ay) = halfNodes[a]
                val (bx, by) = halfNodes[b]
                c.drawLine(cx + dir * ax * w, cy + ay * h, cx + dir * bx * w, cy + by * h, axonGlow)
                c.drawLine(cx + dir * ax * w, cy + ay * h, cx + dir * bx * w, cy + by * h, axonCore)
            }
            halfNodes.forEachIndexed { idx, (nx, ny) ->
                val x = cx + dir * nx * w
                val y = cy + ny * h
                val r = if (idx % 3 == 0) w * 0.016f else w * 0.011f
                c.drawCircle(x, y, r * 1.45f, nodeHalo)
                c.drawCircle(x, y, r * 0.72f, nodeCore)
            }
        }
    }

    private fun cortexPaletteFor(mood: BrainMoodState): CortexBitmapPalette = when (mood) {
        BrainMoodState.RADIANT_HAPPY -> CortexBitmapPalette(
            shellTop = argb(0xD8156F68L),
            shellMid = argb(0xE80A3E48L),
            shellDeep = argb(0xF2061E2AL),
            shellEdge = argb(0xFF030D16L),
            primaryNeon = argb(0xFF34D399L),
            secondaryNeon = argb(0xFF38BDF8L),
            innerPlasma = argb(0x9934D399L),
            coreGlow = argb(0x7534D399L),
            midGlow = argb(0x3838BDF8L)
        )
        BrainMoodState.FOCUSED_GOOD -> CortexBitmapPalette(
            shellTop = argb(0xD81D4ED8L),
            shellMid = argb(0xE8162566L),
            shellDeep = argb(0xF20B1238L),
            shellEdge = argb(0xFF04081CL),
            primaryNeon = argb(0xFF38BDF8L),
            secondaryNeon = argb(0xFFA855F7L),
            innerPlasma = argb(0x9038BDF8L),
            coreGlow = argb(0x7038BDF8L),
            midGlow = argb(0x34A855F7L)
        )
        BrainMoodState.TIRED_SLIPPING -> CortexBitmapPalette(
            shellTop = argb(0xD878350FL),
            shellMid = argb(0xE8451D0CL),
            shellDeep = argb(0xF21F0D0AL),
            shellEdge = argb(0xFF0C0506L),
            primaryNeon = argb(0xFFFBBF24L),
            secondaryNeon = argb(0xFFF97316L),
            innerPlasma = argb(0x7AFBBF24L),
            coreGlow = argb(0x60F59E0BL),
            midGlow = argb(0x28F97316L)
        )
        BrainMoodState.ROTTEN_SAD -> CortexBitmapPalette(
            shellTop = argb(0xD85E1226L),
            shellMid = argb(0xE8330A18L),
            shellDeep = argb(0xF218050CL),
            shellEdge = argb(0xFF0A0206L),
            primaryNeon = argb(0xFFF43F5EL),
            secondaryNeon = argb(0xFFFB7185L),
            innerPlasma = argb(0x80F43F5EL),
            coreGlow = argb(0x6AF43F5EL),
            midGlow = argb(0x2A9F1239L)
        )
    }

    private data class CortexBitmapPalette(
        val shellTop: Int,
        val shellMid: Int,
        val shellDeep: Int,
        val shellEdge: Int,
        val primaryNeon: Int,
        val secondaryNeon: Int,
        val innerPlasma: Int,
        val coreGlow: Int,
        val midGlow: Int
    )
}

// ============================================================================
// 3. 1-TAP PIN TO HOME SCREEN HELPER & SHARED WIDGET UTILITIES
// ============================================================================
object ProWidgetPinHelper {

    const val ACTION_WIDGET_REFRESH = "com.vibrant.habittracker.ACTION_WIDGET_REFRESH"
    const val ACTION_WIDGET_SILENCE = "com.vibrant.habittracker.ACTION_WIDGET_SILENCE"

    fun requestPinWidget(context: Context, providerClass: Class<out AppWidgetProvider>, label: String) {
        try {
            val manager = AppWidgetManager.getInstance(context)
            if (manager.isRequestPinAppWidgetSupported) {
                val component = ComponentName(context, providerClass)
                val requested = manager.requestPinAppWidget(component, null, null)
                if (requested) {
                    Toast.makeText(context, "✨ Tap 'Add' to pin $label to your Home Screen!", Toast.LENGTH_LONG).show()
                    return
                }
            }
            Toast.makeText(
                context,
                "Long-press your Home Screen → Widgets → $label",
                Toast.LENGTH_LONG
            ).show()
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "Long-press your Home Screen → Widgets → $label",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun updateAllAppWidgets(context: Context) {
        HabitWidgetProvider.updateAllWidgets(context)
        TaskWidgetProvider.updateAllTaskWidgets(context)
        BrainMoodWidgetProvider.updateAllBrainWidgets(context)
    }

    fun cardBackgroundFor(style: WidgetSurfaceStyle, isUrgent: Boolean = false): Int {
        if (isUrgent) return R.drawable.widget_bg_urgent
        return when (style) {
            WidgetSurfaceStyle.VIVID_STUDIO -> R.drawable.widget_bg
            WidgetSurfaceStyle.FROSTED_GLASS -> R.drawable.widget_bg_frosted
            WidgetSurfaceStyle.PURE_OLED -> R.drawable.widget_bg_oled
        }
    }

    fun buildOpenAppPending(
        context: Context,
        requestCode: Int,
        openTab: Int,
        triggerIgnite: Boolean = false
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("EXTRA_OPEN_TAB", openTab)
            putExtra("EXTRA_TRIGGER_IGNITE", triggerIgnite)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun buildBroadcastPending(
        context: Context,
        receiverClass: Class<*>,
        action: String,
        requestCode: Int,
        extraKey: String? = null,
        extraValue: String? = null
    ): PendingIntent {
        val intent = Intent(context, receiverClass).apply {
            this.action = action
            addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
            if (extraKey != null && extraValue != null) {
                putExtra(extraKey, extraValue)
            }
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

// ============================================================================
// 4. PRO HOME SCREEN WIDGET 1: AETHER NEURAL CORTEX PRO
// ============================================================================
class BrainMoodWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateAllBrainWidgets(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ProWidgetPinHelper.ACTION_WIDGET_REFRESH -> {
                ProWidgetPinHelper.updateAllAppWidgets(context)
                Toast.makeText(context, "🧠 Aether Cortex Synced", Toast.LENGTH_SHORT).show()
            }
            ProWidgetPinHelper.ACTION_WIDGET_SILENCE -> {
                AlarmSoundForegroundService.stopActiveAlarm(context)
                CelebrationSoundEngine.stopActiveCustomSound()
                Toast.makeText(context, "🔇 Alarm Silenced", Toast.LENGTH_SHORT).show()
            }
        }
    }

    companion object {
        fun updateAllBrainWidgets(context: Context) {
            try {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, BrainMoodWidgetProvider::class.java))
                if (ids.isEmpty()) return

                val storage = StudioStorageManager(context)
                val habits = storage.loadHabitsOnly()
                val tasks = storage.loadTasksOnly()
                val colorPref = storage.getBrainWidgetColorPref()
                val surfaceStyle = storage.getWidgetSurfaceStyle()

                val snapshot = BrainMoodCalculator.evaluate(
                    habits = habits,
                    tasks = tasks,
                    colorPref = colorPref,
                    surfaceStyle = surfaceStyle
                )

                val cortexBitmap = BrainCharacterRenderer.renderBrainBitmap(snapshot.mood, sizePx = 512)
                val (ringPrimary, ringSecondary) = when (snapshot.mood) {
                    BrainMoodState.RADIANT_HAPPY -> 0xFF34D399L to 0xFF38BDF8L
                    BrainMoodState.FOCUSED_GOOD -> 0xFF38BDF8L to 0xFFA855F7L
                    BrainMoodState.TIRED_SLIPPING -> 0xFFFBBF24L to 0xFFF97316L
                    BrainMoodState.ROTTEN_SAD -> 0xFFF43F5EL to 0xFFFB7185L
                }
                val ringBitmap = BrainCharacterRenderer.renderCircularVitalityRingBitmap(
                    percent = snapshot.vitalityPercent,
                    primaryHex = ringPrimary,
                    secondaryHex = ringSecondary,
                    sizePx = 180
                )

                val openPending = ProWidgetPinHelper.buildOpenAppPending(context, 901, openTab = 0)
                val ignitePending = ProWidgetPinHelper.buildOpenAppPending(context, 902, openTab = 3, triggerIgnite = true)
                val refreshPending = ProWidgetPinHelper.buildBroadcastPending(
                    context, BrainMoodWidgetProvider::class.java, ProWidgetPinHelper.ACTION_WIDGET_REFRESH, 903
                )
                val silencePending = ProWidgetPinHelper.buildBroadcastPending(
                    context, BrainMoodWidgetProvider::class.java, ProWidgetPinHelper.ACTION_WIDGET_SILENCE, 904
                )

                for (widgetId in ids) {
                    val views = RemoteViews(context.packageName, R.layout.brain_widget_layout)
                    views.setInt(R.id.brain_widget_root, "setBackgroundResource", snapshot.drawableResId)
                    views.setTextViewText(
                        R.id.brain_widget_badge,
                        "AETHER CORTEX • ${snapshot.mood.badgeText} • ${snapshot.mood.frequencyLabel}"
                    )
                    views.setImageViewBitmap(R.id.brain_widget_ring_img, ringBitmap)
                    views.setTextViewText(R.id.brain_widget_ratio, snapshot.ratioText)
                    views.setTextViewText(R.id.brain_widget_subtitle, snapshot.subtitleText)
                    views.setTextViewText(R.id.brain_widget_message, snapshot.headlineText)
                    views.setTextViewText(R.id.brain_widget_urgency, snapshot.urgencyText)
                    views.setTextColor(
                        R.id.brain_widget_urgency,
                        when (snapshot.mood) {
                            BrainMoodState.RADIANT_HAPPY -> argb(0xFF6EE7B7L)
                            BrainMoodState.ROTTEN_SAD -> argb(0xFFFDA4AFL)
                            else -> argb(0xFFFCD34DL)
                        }
                    )
                    views.setTextViewText(R.id.brain_widget_breakdown, snapshot.breakdownText)
                    views.setImageViewBitmap(R.id.brain_widget_character, cortexBitmap)

                    views.setOnClickPendingIntent(R.id.brain_widget_root, openPending)
                    views.setOnClickPendingIntent(R.id.brain_widget_ignite_btn, ignitePending)
                    views.setOnClickPendingIntent(R.id.brain_widget_refresh_btn, refreshPending)
                    views.setOnClickPendingIntent(R.id.brain_widget_silence_btn, silencePending)

                    manager.updateAppWidget(widgetId, views)
                }
            } catch (_: Exception) {
            }
        }
    }
}

// ============================================================================
// 5. PRO HOME SCREEN WIDGET 2: ALPHA HABITS KINETIC HUD
// ============================================================================
class HabitWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateAllWidgets(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_WIDGET_TOGGLE_HABIT -> {
                val habitId = intent.getStringExtra(EXTRA_HABIT_ID) ?: return
                val storage = StudioStorageManager(context)
                val result = storage.completeOrResetHabitFromWidget(habitId)
                if (result != null) {
                    val (title, soundUri, isNowComplete) = result
                    if (isNowComplete) {
                        CelebrationSoundEngine.playCustomOrDefaultSound(context, soundUri, isReminder = false)
                        Toast.makeText(context, "✓ $title Completed & Alarm Stopped! +35 XP", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "↺ Reset $title for today", Toast.LENGTH_SHORT).show()
                    }
                }
                ProWidgetPinHelper.updateAllAppWidgets(context)
            }

            ACTION_WIDGET_MINI_HABIT -> {
                val habitId = intent.getStringExtra(EXTRA_HABIT_ID) ?: return
                val storage = StudioStorageManager(context)
                val result = storage.miniWinHabitFromWidget(habitId)
                if (result != null) {
                    val (title, isMiniNow) = result
                    if (isMiniNow) {
                        CelebrationSoundEngine.playMiniWinSound(context)
                        Toast.makeText(context, "⚡ Mini-Win: $title Streak Protected! +20 XP", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Cleared Mini-Win for $title", Toast.LENGTH_SHORT).show()
                    }
                }
                ProWidgetPinHelper.updateAllAppWidgets(context)
            }

            ProWidgetPinHelper.ACTION_WIDGET_REFRESH -> {
                ProWidgetPinHelper.updateAllAppWidgets(context)
                Toast.makeText(context, "⚡ Habits HUD Synced", Toast.LENGTH_SHORT).show()
            }

            ProWidgetPinHelper.ACTION_WIDGET_SILENCE -> {
                AlarmSoundForegroundService.stopActiveAlarm(context)
                CelebrationSoundEngine.stopActiveCustomSound()
                Toast.makeText(context, "🔇 Alarm Silenced", Toast.LENGTH_SHORT).show()
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_TOGGLE_HABIT = "com.vibrant.habittracker.ACTION_WIDGET_TOGGLE_HABIT"
        const val ACTION_WIDGET_MINI_HABIT = "com.vibrant.habittracker.ACTION_WIDGET_MINI_HABIT"
        const val EXTRA_HABIT_ID = "EXTRA_HABIT_ID"

        fun updateAllWidgets(context: Context) {
            try {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, HabitWidgetProvider::class.java))
                if (ids.isEmpty()) return

                val storage = StudioStorageManager(context)
                val today = LocalDate.now()
                val now = LocalTime.now()
                val habits = storage.loadHabitsOnly()
                    .sortedWith(compareBy<Habit> { it.isFullCompletedOn(today) }.thenBy { it.isCompletedOn(today) })
                val surfaceStyle = storage.getWidgetSurfaceStyle()

                val doneCount = habits.count { it.isCompletedOn(today) }
                val totalCount = habits.size
                val remaining = (totalCount - doneCount).coerceAtLeast(0)
                val peakStreak = habits.maxOfOrNull { it.currentStreak(today) } ?: 0
                val fraction = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount.toFloat()
                val pct = (fraction * 100f).toInt()
                val isUrgentEvening = now.hour >= 19 && remaining > 0 && fraction < 0.75f

                val progressBmp = BrainCharacterRenderer.renderHudProgressBarBitmap(
                    fraction = fraction,
                    startColor = if (isUrgentEvening) argb(0xFFF43F5EL) else argb(0xFF38BDF8L),
                    endColor = if (isUrgentEvening) argb(0xFFFBBF24L) else argb(0xFF34D399L)
                )

                val urgencySubtitle = BrainMoodCalculator.formatMidnightUrgency(remaining, peakStreak, now)

                val rowDefs = listOf(
                    HabitRowIds(R.id.widget_row_1, R.id.widget_title_1, R.id.widget_meta_1, R.id.widget_mini_1, R.id.widget_btn_1),
                    HabitRowIds(R.id.widget_row_2, R.id.widget_title_2, R.id.widget_meta_2, R.id.widget_mini_2, R.id.widget_btn_2),
                    HabitRowIds(R.id.widget_row_3, R.id.widget_title_3, R.id.widget_meta_3, R.id.widget_mini_3, R.id.widget_btn_3),
                    HabitRowIds(R.id.widget_row_4, R.id.widget_title_4, R.id.widget_meta_4, R.id.widget_mini_4, R.id.widget_btn_4),
                    HabitRowIds(R.id.widget_row_5, R.id.widget_title_5, R.id.widget_meta_5, R.id.widget_mini_5, R.id.widget_btn_5)
                )

                val openPending = ProWidgetPinHelper.buildOpenAppPending(context, 701, openTab = 0)
                val ignitePending = ProWidgetPinHelper.buildOpenAppPending(context, 702, openTab = 3, triggerIgnite = true)
                val refreshPending = ProWidgetPinHelper.buildBroadcastPending(
                    context, HabitWidgetProvider::class.java, ProWidgetPinHelper.ACTION_WIDGET_REFRESH, 703
                )
                val silencePending = ProWidgetPinHelper.buildBroadcastPending(
                    context, HabitWidgetProvider::class.java, ProWidgetPinHelper.ACTION_WIDGET_SILENCE, 704
                )

                for (widgetId in ids) {
                    val views = RemoteViews(context.packageName, R.layout.habit_widget_layout)
                    views.setInt(
                        R.id.widget_root,
                        "setBackgroundResource",
                        ProWidgetPinHelper.cardBackgroundFor(surfaceStyle, isUrgent = isUrgentEvening)
                    )
                    views.setTextViewText(R.id.widget_header_score, "$doneCount/$totalCount • $pct%")
                    views.setImageViewBitmap(R.id.widget_progress_img, progressBmp)
                    views.setTextViewText(R.id.widget_subtitle, urgencySubtitle)
                    views.setTextColor(
                        R.id.widget_subtitle,
                        when {
                            remaining == 0 && totalCount > 0 -> argb(0xFF34D399L)
                            isUrgentEvening -> argb(0xFFFDA4AFL)
                            else -> argb(0xFFCBD5E1L)
                        }
                    )

                    views.setOnClickPendingIntent(R.id.widget_header_title, openPending)
                    views.setOnClickPendingIntent(R.id.widget_ignite_btn, ignitePending)
                    views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPending)
                    views.setOnClickPendingIntent(R.id.widget_silence_btn, silencePending)

                    for (i in 0 until 5) {
                        val row = rowDefs[i]
                        if (i < habits.size) {
                            val h = habits[i]
                            val isFullDone = h.isFullCompletedOn(today)
                            val isMiniDone = h.isMiniWinOn(today)
                            val streak = h.currentStreak(today)

                            views.setViewVisibility(row.rowId, View.VISIBLE)
                            views.setInt(
                                row.rowId,
                                "setBackgroundResource",
                                if (isFullDone) R.drawable.widget_row_bg_done else R.drawable.widget_row_bg
                            )
                            views.setTextViewText(row.titleId, "${h.emoji} ${h.title}")

                            val statusMeta = when {
                                isFullDone -> "✓ Finished • 🔥${streak}d"
                                isMiniDone -> "⚡ Mini-Win Protected • 🔥${streak}d"
                                h.reminderTime.isNotBlank() -> "🔥${streak}d • 🔔 ${h.reminderTime}"
                                else -> "🔥${streak}d streak • Tap ⚡ or ✓"
                            }
                            views.setTextViewText(row.metaId, statusMeta)

                            views.setInt(
                                row.miniBtnId,
                                "setBackgroundResource",
                                if (isMiniDone) R.drawable.widget_btn_mini_done else R.drawable.widget_btn_mini
                            )
                            views.setTextColor(
                                row.miniBtnId,
                                if (isMiniDone) AColor.BLACK else argb(0xFFFBBF24L)
                            )

                            views.setTextViewText(row.doneBtnId, "✓")
                            views.setInt(
                                row.doneBtnId,
                                "setBackgroundResource",
                                if (isFullDone) R.drawable.widget_btn_done else R.drawable.widget_btn_pending
                            )
                            views.setTextColor(
                                row.doneBtnId,
                                if (isFullDone) AColor.BLACK else argb(0xFF34D399L)
                            )

                            val miniPending = ProWidgetPinHelper.buildBroadcastPending(
                                context,
                                HabitWidgetProvider::class.java,
                                ACTION_WIDGET_MINI_HABIT,
                                (h.id + "_mini").hashCode(),
                                EXTRA_HABIT_ID,
                                h.id
                            )
                            val donePending = ProWidgetPinHelper.buildBroadcastPending(
                                context,
                                HabitWidgetProvider::class.java,
                                ACTION_WIDGET_TOGGLE_HABIT,
                                (h.id + "_done").hashCode(),
                                EXTRA_HABIT_ID,
                                h.id
                            )
                            views.setOnClickPendingIntent(row.miniBtnId, miniPending)
                            views.setOnClickPendingIntent(row.doneBtnId, donePending)
                        } else {
                            views.setViewVisibility(row.rowId, View.GONE)
                        }
                    }
                    manager.updateAppWidget(widgetId, views)
                }
            } catch (_: Exception) {
            }
        }
    }

    private data class HabitRowIds(
        val rowId: Int,
        val titleId: Int,
        val metaId: Int,
        val miniBtnId: Int,
        val doneBtnId: Int
    )
}

// ============================================================================
// 6. PRO HOME SCREEN WIDGET 3: ALPHA MISSIONS KINETIC HUD
// ============================================================================
class TaskWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateAllTaskWidgets(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_WIDGET_TOGGLE_TASK -> {
                val taskId = intent.getStringExtra(EXTRA_TASK_ID) ?: return
                val storage = StudioStorageManager(context)
                val resultPair = storage.toggleTaskDirectlyFromWidget(taskId)
                if (resultPair != null) {
                    val (completedTitle, soundUri) = resultPair
                    CelebrationSoundEngine.playCustomOrDefaultSound(context, soundUri, isReminder = false)
                    Toast.makeText(context, "🎯 Mission Complete: $completedTitle!", Toast.LENGTH_SHORT).show()
                }
                ProWidgetPinHelper.updateAllAppWidgets(context)
            }

            ProWidgetPinHelper.ACTION_WIDGET_REFRESH -> {
                ProWidgetPinHelper.updateAllAppWidgets(context)
                Toast.makeText(context, "🎯 Missions HUD Synced", Toast.LENGTH_SHORT).show()
            }

            ProWidgetPinHelper.ACTION_WIDGET_SILENCE -> {
                AlarmSoundForegroundService.stopActiveAlarm(context)
                CelebrationSoundEngine.stopActiveCustomSound()
                Toast.makeText(context, "🔇 Alarm Silenced", Toast.LENGTH_SHORT).show()
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_TOGGLE_TASK = "com.vibrant.habittracker.ACTION_WIDGET_TOGGLE_TASK"
        const val EXTRA_TASK_ID = "EXTRA_TASK_ID"

        fun updateAllTaskWidgets(context: Context) {
            try {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, TaskWidgetProvider::class.java))
                if (ids.isEmpty()) return

                val storage = StudioStorageManager(context)
                val now = LocalTime.now()
                val tasks = storage.loadTasksOnly()
                    .sortedWith(compareBy<TodoTask> { it.isCompleted }.thenBy { it.priority.ordinal })
                val surfaceStyle = storage.getWidgetSurfaceStyle()

                val totalCount = tasks.size
                val doneCount = tasks.count { it.isCompleted }
                val pendingCount = totalCount - doneCount
                val hasCriticalPending = tasks.any { !it.isCompleted && it.priority == TodoPriority.P1_CRITICAL }
                val isUrgentEvening = now.hour >= 19 && (hasCriticalPending || pendingCount >= 2)
                val fraction = if (totalCount == 0) 1f else doneCount.toFloat() / totalCount.toFloat()

                val progressBmp = BrainCharacterRenderer.renderHudProgressBarBitmap(
                    fraction = fraction,
                    startColor = if (isUrgentEvening) argb(0xFFF43F5EL) else argb(0xFFF97316L),
                    endColor = argb(0xFFFBBF24L)
                )

                val rowDefs = listOf(
                    TaskRowIds(R.id.task_widget_row_1, R.id.task_widget_title_1, R.id.task_widget_meta_1, R.id.task_widget_btn_1),
                    TaskRowIds(R.id.task_widget_row_2, R.id.task_widget_title_2, R.id.task_widget_meta_2, R.id.task_widget_btn_2),
                    TaskRowIds(R.id.task_widget_row_3, R.id.task_widget_title_3, R.id.task_widget_meta_3, R.id.task_widget_btn_3),
                    TaskRowIds(R.id.task_widget_row_4, R.id.task_widget_title_4, R.id.task_widget_meta_4, R.id.task_widget_btn_4),
                    TaskRowIds(R.id.task_widget_row_5, R.id.task_widget_title_5, R.id.task_widget_meta_5, R.id.task_widget_btn_5)
                )

                val openPending = ProWidgetPinHelper.buildOpenAppPending(context, 801, openTab = 2)
                val addPending = ProWidgetPinHelper.buildOpenAppPending(context, 802, openTab = 2)
                val refreshPending = ProWidgetPinHelper.buildBroadcastPending(
                    context, TaskWidgetProvider::class.java, ProWidgetPinHelper.ACTION_WIDGET_REFRESH, 803
                )
                val silencePending = ProWidgetPinHelper.buildBroadcastPending(
                    context, TaskWidgetProvider::class.java, ProWidgetPinHelper.ACTION_WIDGET_SILENCE, 804
                )

                for (widgetId in ids) {
                    val views = RemoteViews(context.packageName, R.layout.task_widget_layout)
                    views.setInt(
                        R.id.task_widget_root,
                        "setBackgroundResource",
                        ProWidgetPinHelper.cardBackgroundFor(surfaceStyle, isUrgent = isUrgentEvening)
                    )
                    views.setTextViewText(R.id.task_widget_header_score, "$pendingCount Left")
                    views.setImageViewBitmap(R.id.task_widget_progress_img, progressBmp)
                    views.setTextViewText(
                        R.id.task_widget_subtitle,
                        when {
                            pendingCount == 0 && totalCount > 0 -> "🏆 All priority missions cleared!"
                            hasCriticalPending -> "🔥 P1 Critical Mission pending — Execute now"
                            else -> BrainMoodCalculator.formatMidnightUrgency(pendingCount, 0, now)
                        }
                    )
                    views.setTextColor(
                        R.id.task_widget_subtitle,
                        when {
                            pendingCount == 0 && totalCount > 0 -> argb(0xFF34D399L)
                            hasCriticalPending -> argb(0xFFFDA4AFL)
                            else -> argb(0xFFCBD5E1L)
                        }
                    )

                    views.setOnClickPendingIntent(R.id.task_widget_header_title, openPending)
                    views.setOnClickPendingIntent(R.id.task_widget_add_btn, addPending)
                    views.setOnClickPendingIntent(R.id.task_widget_refresh_btn, refreshPending)
                    views.setOnClickPendingIntent(R.id.task_widget_silence_btn, silencePending)

                    for (i in 0 until 5) {
                        val row = rowDefs[i]
                        if (i < tasks.size) {
                            val t = tasks[i]
                            views.setViewVisibility(row.rowId, View.VISIBLE)
                            views.setInt(
                                row.rowId,
                                "setBackgroundResource",
                                if (t.isCompleted) R.drawable.widget_row_bg_done else R.drawable.widget_row_bg
                            )
                            views.setTextViewText(row.titleId, t.title)

                            val meta = buildString {
                                append("[${t.priority.shortTag}]")
                                if (t.isRecurring) append(" 🔄 Daily ${t.renewalStreak}d")
                                if (t.reminderTime.isNotBlank()) append(" • 🔔 ${t.reminderTime}")
                            }
                            views.setTextViewText(row.metaId, meta)

                            views.setInt(
                                row.btnId,
                                "setBackgroundResource",
                                if (t.isCompleted) R.drawable.widget_btn_done else R.drawable.widget_btn_pending
                            )
                            views.setTextColor(
                                row.btnId,
                                if (t.isCompleted) AColor.BLACK else argb(0xFF34D399L)
                            )

                            val togglePending = ProWidgetPinHelper.buildBroadcastPending(
                                context,
                                TaskWidgetProvider::class.java,
                                ACTION_WIDGET_TOGGLE_TASK,
                                t.id.hashCode(),
                                EXTRA_TASK_ID,
                                t.id
                            )
                            views.setOnClickPendingIntent(row.btnId, togglePending)
                        } else {
                            views.setViewVisibility(row.rowId, View.GONE)
                        }
                    }
                    manager.updateAppWidget(widgetId, views)
                }
            } catch (_: Exception) {
            }
        }
    }

    private data class TaskRowIds(
        val rowId: Int,
        val titleId: Int,
        val metaId: Int,
        val btnId: Int
    )
}
