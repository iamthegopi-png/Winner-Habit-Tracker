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
import android.view.View
import android.widget.RemoteViews
import android.widget.Toast
import java.time.LocalDate
import java.time.LocalTime
import android.graphics.Color as AColor

// ============================================================================
// 1. BRAIN MOOD CALCULATOR & NEURAL TELEMETRY
// ============================================================================
object BrainMoodCalculator {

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
            hour >= 15 && ratio < 0.50f -> BrainMoodState.TIRED_SLIPPING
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
            hour = hour,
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
                buildSnapshot(mood, 8, 8, 0, 4, 4, 4, 4, 14, 19, colorPref, surfaceStyle)
            BrainMoodState.FOCUSED_GOOD ->
                buildSnapshot(mood, 6, 8, 2, 3, 4, 3, 4, 9, 14, colorPref, surfaceStyle)
            BrainMoodState.TIRED_SLIPPING ->
                buildSnapshot(mood, 3, 8, 5, 2, 4, 1, 4, 5, 17, colorPref, surfaceStyle)
            BrainMoodState.ROTTEN_SAD ->
                buildSnapshot(mood, 1, 8, 7, 1, 4, 0, 4, 2, 22, colorPref, surfaceStyle)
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
        hour: Int,
        colorPref: BrainWidgetColorPref,
        surfaceStyle: WidgetSurfaceStyle
    ): BrainMoodSnapshot {
        val ratio = if (total == 0) 1f else completed.toFloat() / total.toFloat()
        val vitalityPct = (ratio * 100f).toInt().coerceIn(0, 100)

        val subtitle = when {
            total == 0 -> "Add habits or missions"
            remaining == 0 -> "100% Crown Day!"
            mood == BrainMoodState.ROTTEN_SAD -> "$remaining missed today"
            else -> "$remaining left • 🔥${peakStreak}d"
        }

        val headline = when (mood) {
            BrainMoodState.RADIANT_HAPPY ->
                if (remaining == 0) "Peak mind\nunlocked" else "Crushing it\ntoday!"
            BrainMoodState.FOCUSED_GOOD ->
                if (ratio >= 0.70f) "Almost\nthere!" else "Locked in\ntoday"
            BrainMoodState.TIRED_SLIPPING ->
                if (hour < 12) "Start your\nfirst win" else "Finish\nstrong now"
            BrainMoodState.ROTTEN_SAD ->
                if (hour >= 21 || ratio < 0.25f) "Rescue with\n1 Mini-Win" else "Save your\nday now"
        }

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
        val emerald = WidgetThemeStyle(0xFF065F46L, 0xFF033B2EL, 0xFF6EE7B7L, R.drawable.widget_brain_bg_emerald)
        val blue = WidgetThemeStyle(0xFF1E3A8AL, 0xFF0A1D52L, 0xFF7DD3FCL, R.drawable.widget_brain_bg_blue)
        val purple = WidgetThemeStyle(0xFF4C1D95L, 0xFF250B54L, 0xFFD8B4FEL, R.drawable.widget_brain_bg_purple)
        val amber = WidgetThemeStyle(0xFF92400EL, 0xFF451A03L, 0xFFFCD34DL, R.drawable.widget_brain_bg_amber)
        val crimson = WidgetThemeStyle(0xFF7F1D1DL, 0xFF450A0AL, 0xFFFDA4AFL, R.drawable.widget_brain_bg_crimson)
        val obsidian = WidgetThemeStyle(0xFF0F172AL, 0xFF020408L, 0xFF38BDF8L, R.drawable.widget_brain_bg_obsidian)
        val frosted = WidgetThemeStyle(0xFF1E293BL, 0xFF060B14L, 0xFFE2E8F0L, R.drawable.widget_brain_bg_frosted)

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
// 2. 512px HD STUDIO BRAIN RENDERER & FUTURISTIC PROGRESS BAR BITMAP GENERATOR
// ============================================================================
object BrainCharacterRenderer {

    fun renderHudProgressBarBitmap(
        fraction: Float,
        startColor: Int,
        endColor: Int,
        widthPx: Int = 520,
        heightPx: Int = 22
    ): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val radius = heightPx / 2f

        // Recessed dark glass track
        p.style = Paint.Style.FILL
        p.color = 0x45000000
        canvas.drawRoundRect(RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat()), radius, radius, p)

        // Subtle track top hairline
        p.style = Paint.Style.STROKE
        p.strokeWidth = 1.6f
        p.color = 0x33FFFFFF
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

            // Specular highlight along top of filled bar
            p.color = 0x66FFFFFF
            canvas.drawRoundRect(
                RectF(radius * 0.4f, 2.5f, fillW - radius * 0.4f, heightPx * 0.42f),
                radius * 0.5f,
                radius * 0.5f,
                p
            )

            // Glowing tip flare
            val tipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AColor.WHITE
                alpha = 220
                maskFilter = BlurMaskFilter(5f, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawCircle(fillW - radius * 0.65f, radius, radius * 0.45f, tipPaint)
        }
        return bmp
    }

    fun renderBrainBitmap(mood: BrainMoodState, sizePx: Int = 512): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val w = sizePx.toFloat()
        val h = sizePx.toFloat()
        val cx = w * 0.50f
        val cy = h * 0.48f

        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val pal = paletteFor(mood)

        // 1. Volumetric Neural Chamber Backlight Aura + Orbiting Energy Ring
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = RadialGradient(
                cx,
                cy * 0.96f,
                w * 0.49f,
                intArrayOf(pal.haloCore, pal.haloMid, 0x00000000),
                floatArrayOf(0f, 0.54f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy * 0.96f, w * 0.49f, haloPaint)

        if (mood == BrainMoodState.RADIANT_HAPPY || mood == BrainMoodState.FOCUSED_GOOD) {
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = w * 0.008f
                color = pal.synapseColor
                alpha = 125
                maskFilter = BlurMaskFilter((w * 0.012f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawOval(RectF(cx - w * 0.44f, cy - h * 0.40f, cx + w * 0.44f, cy + h * 0.36f), ringPaint)
        }

        // 2. Sculpted Character Stem / Collar with Ambient Occlusion Shadow
        val neckPath = Path().apply {
            moveTo(cx - w * 0.132f, cy + h * 0.23f)
            cubicTo(
                cx - w * 0.128f, cy + h * 0.36f,
                cx - w * 0.19f, cy + h * 0.44f,
                cx - w * 0.255f, h * 0.99f
            )
            lineTo(cx + w * 0.255f, h * 0.99f)
            cubicTo(
                cx + w * 0.19f, cy + h * 0.44f,
                cx + w * 0.128f, cy + h * 0.36f,
                cx + w * 0.132f, cy + h * 0.23f
            )
            close()
        }
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(
            cx - w * 0.16f, cy + h * 0.25f,
            cx + w * 0.18f, h,
            intArrayOf(pal.deepShadow, pal.neckMid, pal.neckHighlight),
            floatArrayOf(0f, 0.44f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(neckPath, p)
        p.shader = null

        val neckShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.deepShadow
            alpha = 165
            maskFilter = BlurMaskFilter((w * 0.032f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawOval(
            RectF(cx - w * 0.16f, cy + h * 0.22f, cx + w * 0.16f, cy + h * 0.36f),
            neckShadowPaint
        )

        p.style = Paint.Style.STROKE
        p.strokeWidth = w * 0.015f
        p.color = pal.outline
        p.strokeJoin = Paint.Join.ROUND
        canvas.drawPath(neckPath, p)

        // 3. Sculpted Dual-Hemisphere 3D Organic Brain Silhouette
        val brainSilhouette = buildBrainSilhouettePath(cx, cy, w, h)

        val dropShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x7A000000
            maskFilter = BlurMaskFilter((w * 0.038f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        canvas.save()
        canvas.translate(0f, h * 0.024f)
        canvas.drawPath(brainSilhouette, dropShadowPaint)
        canvas.restore()

        p.style = Paint.Style.FILL
        p.shader = RadialGradient(
            cx - w * 0.13f,
            cy - h * 0.19f,
            w * 0.64f,
            intArrayOf(pal.specularTop, pal.highlight, pal.midTone, pal.shadowTone, pal.deepShadow),
            floatArrayOf(0f, 0.22f, 0.54f, 0.84f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(brainSilhouette, p)
        p.shader = null

        // 4. Sculpted 3D Tubular Cortical Gyri, Subsurface Glow & Neural Synapses
        canvas.save()
        canvas.clipPath(brainSilhouette)

        val bouncePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy + h * 0.27f, w * 0.40f,
                intArrayOf(pal.bounceLight, 0x00000000),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy + h * 0.27f, w * 0.40f, bouncePaint)

        drawSculptedCorticalFolds(canvas, cx, cy, w, h, pal, mood)

        if (mood == BrainMoodState.RADIANT_HAPPY || mood == BrainMoodState.FOCUSED_GOOD) {
            drawStaticNeuralSynapses(canvas, cx, cy, w, h, pal.synapseColor)
        }

        if (mood == BrainMoodState.ROTTEN_SAD) {
            val decayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x484E5438
                maskFilter = BlurMaskFilter((w * 0.034f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawCircle(cx - w * 0.25f, cy - h * 0.17f, w * 0.085f, decayPaint)
            canvas.drawCircle(cx + w * 0.28f, cy + h * 0.10f, w * 0.095f, decayPaint)
            canvas.drawCircle(cx + w * 0.18f, cy - h * 0.22f, w * 0.065f, decayPaint)
        }

        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = w * 0.022f
            color = if (mood == BrainMoodState.ROTTEN_SAD) 0x38FFF8E7 else 0x8AFFFFFF
            maskFilter = BlurMaskFilter((w * 0.014f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawArc(
            RectF(cx - w * 0.36f, cy - h * 0.32f, cx - w * 0.03f, cy - h * 0.02f),
            190f, 110f, false, rimPaint
        )
        canvas.drawArc(
            RectF(cx + w * 0.03f, cy - h * 0.32f, cx + w * 0.36f, cy - h * 0.02f),
            244f, 104f, false, rimPaint
        )

        canvas.restore()

        p.style = Paint.Style.STROKE
        p.strokeWidth = w * 0.016f
        p.color = pal.outline
        p.strokeJoin = Paint.Join.ROUND
        canvas.drawPath(brainSilhouette, p)

        // 5. High-Detail Studio Facial Expression & Mood FX
        drawStudioBrainFace(canvas, cx, cy, w, h, pal, mood)

        return bitmap
    }

    private fun drawStaticNeuralSynapses(c: Canvas, cx: Float, cy: Float, w: Float, h: Float, color: Int) {
        val glowLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = w * 0.010f
            strokeCap = Paint.Cap.ROUND
            this.color = color
            alpha = 180
            maskFilter = BlurMaskFilter((w * 0.012f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        val crispLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = w * 0.0045f
            strokeCap = Paint.Cap.ROUND
            this.color = AColor.WHITE
            alpha = 210
        }
        val nodePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            this.color = AColor.WHITE
            maskFilter = BlurMaskFilter((w * 0.008f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }

        val leftArc = Path().apply {
            moveTo(cx - w * 0.28f, cy - h * 0.21f)
            quadTo(cx - w * 0.16f, cy - h * 0.27f, cx - w * 0.07f, cy - h * 0.17f)
        }
        val rightArc = Path().apply {
            moveTo(cx + w * 0.28f, cy - h * 0.21f)
            quadTo(cx + w * 0.16f, cy - h * 0.27f, cx + w * 0.07f, cy - h * 0.17f)
        }

        c.drawPath(leftArc, glowLine)
        c.drawPath(rightArc, glowLine)
        c.drawPath(leftArc, crispLine)
        c.drawPath(rightArc, crispLine)

        listOf(
            cx - w * 0.28f to cy - h * 0.21f,
            cx - w * 0.07f to cy - h * 0.17f,
            cx + w * 0.28f to cy - h * 0.21f,
            cx + w * 0.07f to cy - h * 0.17f
        ).forEach { (nx, ny) ->
            c.drawCircle(nx, ny, w * 0.016f, nodePaint)
        }
    }

    private fun buildBrainSilhouettePath(cx: Float, cy: Float, w: Float, h: Float): Path {
        return Path().apply {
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
    }

    private fun drawSculptedCorticalFolds(
        c: Canvas,
        cx: Float,
        cy: Float,
        w: Float,
        h: Float,
        pal: BrainStudioPalette,
        mood: BrainMoodState
    ) {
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
                quadTo(cx - w * 0.22f, cy + h * 0.16f, cx - w * 0.17f, cy + h * 0.26f)
            },
            Path().apply {
                moveTo(cx + w * 0.31f, cy + h * 0.20f)
                quadTo(cx + w * 0.22f, cy + h * 0.16f, cx + w * 0.17f, cy + h * 0.26f)
            },
            Path().apply {
                moveTo(cx - w * 0.17f, cy - h * 0.33f)
                quadTo(cx - w * 0.14f, cy - h * 0.26f, cx - w * 0.22f, cy - h * 0.25f)
            },
            Path().apply {
                moveTo(cx + w * 0.17f, cy - h * 0.33f)
                quadTo(cx + w * 0.14f, cy - h * 0.26f, cx + w * 0.22f, cy - h * 0.25f)
            }
        )

        val aoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = w * 0.036f
            color = pal.deepShadow
            alpha = if (mood == BrainMoodState.ROTTEN_SAD) 165 else 115
            maskFilter = BlurMaskFilter((w * 0.014f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        val ridgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = w * 0.021f
            color = pal.specularTop
            alpha = if (mood == BrainMoodState.ROTTEN_SAD) 82 else 155
            maskFilter = BlurMaskFilter((w * 0.008f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        val creasePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = w * 0.011f
            color = pal.outline
            alpha = if (mood == BrainMoodState.ROTTEN_SAD) 185 else 135
        }

        for (fold in folds) {
            c.drawPath(fold, aoPaint)
            c.save()
            c.translate(-w * 0.010f, -h * 0.012f)
            c.drawPath(fold, ridgePaint)
            c.restore()
            c.drawPath(fold, creasePaint)
        }
    }

    private fun drawStudioBrainFace(
        c: Canvas,
        cx: Float,
        cy: Float,
        w: Float,
        h: Float,
        pal: BrainStudioPalette,
        mood: BrainMoodState
    ) {
        val leftX = cx - w * 0.145f
        val rightX = cx + w * 0.145f
        val eyeY = cy + h * 0.018f
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        when (mood) {
            BrainMoodState.RADIANT_HAPPY -> {
                val blushPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0x77FF3E81
                    maskFilter = BlurMaskFilter((w * 0.028f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
                }
                c.drawOval(RectF(leftX - w * 0.11f, eyeY + h * 0.055f, leftX + w * 0.03f, eyeY + h * 0.14f), blushPaint)
                c.drawOval(RectF(rightX - w * 0.03f, eyeY + h * 0.055f, rightX + w * 0.11f, eyeY + h * 0.14f), blushPaint)

                drawStudioIrisEye(c, leftX, eyeY, w * 0.078f, pal.outline, 0xFF38BDF8.toInt(), 0xFF0F172A.toInt(), isSparkling = true)
                drawStudioIrisEye(c, rightX, eyeY, w * 0.078f, pal.outline, 0xFF38BDF8.toInt(), 0xFF0F172A.toInt(), isSparkling = true)

                val smilePath = Path().apply {
                    moveTo(cx - w * 0.115f, cy + h * 0.135f)
                    cubicTo(cx - w * 0.06f, cy + h * 0.155f, cx + w * 0.06f, cy + h * 0.155f, cx + w * 0.115f, cy + h * 0.135f)
                    cubicTo(cx + w * 0.095f, cy + h * 0.255f, cx - w * 0.095f, cy + h * 0.255f, cx - w * 0.115f, cy + h * 0.135f)
                    close()
                }
                p.style = Paint.Style.FILL
                p.color = 0xFF5A0F2E.toInt()
                c.drawPath(smilePath, p)

                c.save()
                c.clipPath(smilePath)
                p.color = 0xFFFF7AA8.toInt()
                c.drawOval(RectF(cx - w * 0.07f, cy + h * 0.185f, cx + w * 0.07f, cy + h * 0.26f), p)
                p.color = AColor.WHITE
                c.drawRoundRect(RectF(cx - w * 0.08f, cy + h * 0.125f, cx + w * 0.08f, cy + h * 0.165f), w * 0.02f, w * 0.02f, p)
                c.restore()

                p.style = Paint.Style.STROKE
                p.color = pal.outline
                p.strokeWidth = w * 0.015f
                c.drawPath(smilePath, p)

                drawGlowStar(c, cx - w * 0.37f, cy - h * 0.28f, w * 0.064f, 0xFFFDE047.toInt())
                drawGlowStar(c, cx + w * 0.38f, cy - h * 0.24f, w * 0.052f, AColor.WHITE)
                drawGlowStar(c, cx + w * 0.40f, cy + h * 0.21f, w * 0.044f, 0xFF34D399.toInt())
            }

            BrainMoodState.FOCUSED_GOOD -> {
                val blushPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0x4D7C3AED
                    maskFilter = BlurMaskFilter((w * 0.025f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
                }
                c.drawOval(RectF(leftX - w * 0.10f, eyeY + h * 0.06f, leftX + w * 0.02f, eyeY + h * 0.13f), blushPaint)
                c.drawOval(RectF(rightX - w * 0.02f, eyeY + h * 0.06f, rightX + w * 0.10f, eyeY + h * 0.13f), blushPaint)

                drawStudioIrisEye(c, leftX, eyeY, w * 0.072f, pal.outline, 0xFF6366F1.toInt(), 0xFF1E1B4B.toInt(), isSparkling = false)
                drawStudioIrisEye(c, rightX, eyeY, w * 0.072f, pal.outline, 0xFF6366F1.toInt(), 0xFF1E1B4B.toInt(), isSparkling = false)

                p.style = Paint.Style.STROKE
                p.color = pal.outline
                p.strokeWidth = w * 0.020f
                p.strokeCap = Paint.Cap.ROUND
                c.drawArc(RectF(leftX - w * 0.075f, eyeY - h * 0.125f, leftX + w * 0.075f, eyeY - h * 0.045f), 200f, 140f, false, p)
                c.drawArc(RectF(rightX - w * 0.075f, eyeY - h * 0.125f, rightX + w * 0.075f, eyeY - h * 0.045f), 200f, 140f, false, p)

                val grin = Path().apply {
                    moveTo(cx - w * 0.095f, cy + h * 0.155f)
                    quadTo(cx, cy + h * 0.235f, cx + w * 0.095f, cy + h * 0.155f)
                }
                c.drawPath(grin, p)

                drawGlowStar(c, cx + w * 0.36f, cy - h * 0.27f, w * 0.048f, 0xFF38BDF8.toInt())
            }

            BrainMoodState.TIRED_SLIPPING -> {
                val bagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0x664A2C3B
                    maskFilter = BlurMaskFilter((w * 0.022f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
                }
                c.drawOval(RectF(leftX - w * 0.095f, eyeY + h * 0.02f, leftX + w * 0.095f, eyeY + h * 0.115f), bagPaint)
                c.drawOval(RectF(rightX - w * 0.095f, eyeY + h * 0.02f, rightX + w * 0.095f, eyeY + h * 0.115f), bagPaint)

                drawStudioHeavyEye(c, leftX, eyeY, w * 0.084f, h * 0.056f, pal.midTone, pal.shadowTone, pal.outline, isRotten = false)
                drawStudioHeavyEye(c, rightX, eyeY, w * 0.084f, h * 0.056f, pal.midTone, pal.shadowTone, pal.outline, isRotten = false)

                p.style = Paint.Style.STROKE
                p.color = pal.outline
                p.strokeWidth = w * 0.019f
                p.strokeCap = Paint.Cap.ROUND
                c.drawLine(leftX - w * 0.085f, eyeY - h * 0.058f, leftX + w * 0.065f, eyeY - h * 0.098f, p)
                c.drawLine(rightX - w * 0.065f, eyeY - h * 0.098f, rightX + w * 0.085f, eyeY - h * 0.058f, p)

                val mouth = Path().apply {
                    moveTo(cx - w * 0.088f, cy + h * 0.185f)
                    quadTo(cx - w * 0.03f, cy + h * 0.158f, cx, cy + h * 0.182f)
                    quadTo(cx + w * 0.03f, cy + h * 0.205f, cx + w * 0.088f, cy + h * 0.178f)
                }
                c.drawPath(mouth, p)

                drawGlossySweatDrop(c, cx + w * 0.30f, cy - h * 0.18f, w * 0.055f, pal.outline)
            }

            BrainMoodState.ROTTEN_SAD -> {
                val socketPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xAA4D2936.toInt()
                    maskFilter = BlurMaskFilter((w * 0.028f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
                }
                c.drawOval(RectF(leftX - w * 0.125f, eyeY - h * 0.02f, leftX + w * 0.11f, eyeY + h * 0.145f), socketPaint)
                c.drawOval(RectF(rightX - w * 0.11f, eyeY - h * 0.02f, rightX + w * 0.125f, eyeY + h * 0.145f), socketPaint)

                p.style = Paint.Style.STROKE
                p.color = pal.outline
                p.alpha = 185
                p.strokeWidth = w * 0.012f
                p.strokeCap = Paint.Cap.ROUND
                c.drawArc(RectF(leftX - w * 0.105f, eyeY + h * 0.02f, leftX + w * 0.09f, eyeY + h * 0.115f), 14f, 152f, false, p)
                c.drawArc(RectF(rightX - w * 0.09f, eyeY + h * 0.02f, rightX + w * 0.105f, eyeY + h * 0.115f), 14f, 152f, false, p)

                drawStudioHeavyEye(c, leftX, eyeY + h * 0.012f, w * 0.098f, h * 0.062f, pal.midTone, pal.shadowTone, pal.outline, isRotten = true)
                drawStudioHeavyEye(c, rightX, eyeY + h * 0.012f, w * 0.098f, h * 0.062f, pal.midTone, pal.shadowTone, pal.outline, isRotten = true)

                p.alpha = 255
                p.strokeWidth = w * 0.022f
                val frown = Path().apply {
                    moveTo(cx - w * 0.115f, cy + h * 0.215f)
                    cubicTo(cx - w * 0.045f, cy + h * 0.145f, cx + w * 0.045f, cy + h * 0.145f, cx + w * 0.115f, cy + h * 0.215f)
                }
                c.drawPath(frown, p)
            }
        }
    }

    private fun drawStudioIrisEye(
        c: Canvas,
        x: Float,
        y: Float,
        r: Float,
        outlineColor: Int,
        irisColor: Int,
        irisDark: Int,
        isSparkling: Boolean
    ) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.style = Paint.Style.FILL
        p.shader = RadialGradient(
            x - r * 0.2f, y - r * 0.2f, r * 1.1f,
            intArrayOf(AColor.WHITE, 0xFFF1F5F9.toInt(), 0xFFCBD5E1.toInt()),
            floatArrayOf(0f, 0.72f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(x, y, r, p)

        p.shader = RadialGradient(
            x, y + r * 0.18f, r * 0.78f,
            intArrayOf(irisColor, irisDark, 0xFF0A0D18.toInt()),
            floatArrayOf(0f, 0.65f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(x, y, r * 0.74f, p)
        p.shader = null

        p.color = 0xFF090B12.toInt()
        c.drawCircle(x, y, r * 0.44f, p)

        p.color = AColor.WHITE
        c.drawOval(RectF(x - r * 0.50f, y - r * 0.52f, x - r * 0.04f, y - r * 0.12f), p)
        if (isSparkling) {
            c.drawCircle(x + r * 0.26f, y + r * 0.26f, r * 0.16f, p)
        }

        p.style = Paint.Style.STROKE
        p.color = outlineColor
        p.strokeWidth = r * 0.20f
        c.drawCircle(x, y, r, p)
    }

    private fun drawStudioHeavyEye(
        c: Canvas,
        x: Float,
        y: Float,
        rx: Float,
        ry: Float,
        lidMid: Int,
        lidShadow: Int,
        outlineColor: Int,
        isRotten: Boolean
    ) {
        val eyeRect = RectF(x - rx, y - ry, x + rx, y + ry)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        p.style = Paint.Style.FILL
        p.shader = RadialGradient(
            x, y, rx * 1.05f,
            intArrayOf(
                if (isRotten) 0xFFEDE2DA.toInt() else 0xFFFBF8FA.toInt(),
                if (isRotten) 0xFFD9B8B4.toInt() else 0xFFE2D8DF.toInt()
            ),
            floatArrayOf(0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawOval(eyeRect, p)
        p.shader = null

        p.color = if (isRotten) 0xFF453A36.toInt() else 0xFF3F3D56.toInt()
        c.drawCircle(x, y + ry * 0.14f, ry * 0.62f, p)
        p.color = 0xFF141012.toInt()
        c.drawCircle(x, y + ry * 0.15f, ry * 0.36f, p)
        p.color = 0xBBFFFFFF.toInt()
        c.drawCircle(x - ry * 0.18f, y + ry * 0.04f, ry * 0.15f, p)

        val lidCutY = if (isRotten) y + ry * 0.12f else y - ry * 0.10f
        val lidPath = Path().apply {
            addArc(eyeRect, 180f, 180f)
            lineTo(x + rx, lidCutY)
            quadTo(x, lidCutY + ry * (if (isRotten) 0.30f else 0.12f), x - rx, lidCutY)
            close()
        }
        p.shader = LinearGradient(x, y - ry, x, lidCutY + ry * 0.25f, lidMid, lidShadow, Shader.TileMode.CLAMP)
        c.drawPath(lidPath, p)
        p.shader = null

        p.style = Paint.Style.STROKE
        p.color = outlineColor
        p.strokeWidth = rx * 0.16f
        c.drawOval(eyeRect, p)

        val lidEdge = Path().apply {
            moveTo(x - rx * 1.05f, lidCutY)
            quadTo(x, lidCutY + ry * (if (isRotten) 0.30f else 0.12f), x + rx * 1.05f, lidCutY)
        }
        p.strokeWidth = rx * 0.19f
        c.drawPath(lidEdge, p)
    }

    private fun drawGlossySweatDrop(c: Canvas, cx: Float, topY: Float, r: Float, outline: Int) {
        val drop = Path().apply {
            moveTo(cx, topY)
            cubicTo(cx + r * 0.9f, topY + r * 1.1f, cx + r * 0.9f, topY + r * 1.9f, cx, topY + r * 1.95f)
            cubicTo(cx - r * 0.9f, topY + r * 1.9f, cx - r * 0.9f, topY + r * 1.1f, cx, topY)
            close()
        }
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.style = Paint.Style.FILL
        p.shader = RadialGradient(
            cx - r * 0.2f, topY + r * 1.2f, r * 1.4f,
            intArrayOf(0xFFE0F2FE.toInt(), 0xFF38BDF8.toInt(), 0xFF0284C7.toInt()),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawPath(drop, p)
        p.shader = null
        p.color = AColor.WHITE
        c.drawCircle(cx - r * 0.22f, topY + r * 1.22f, r * 0.22f, p)
        p.style = Paint.Style.STROKE
        p.color = outline
        p.strokeWidth = r * 0.18f
        c.drawPath(drop, p)
    }

    private fun drawGlowStar(c: Canvas, cx: Float, cy: Float, r: Float, color: Int) {
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            alpha = 150
            maskFilter = BlurMaskFilter((r * 0.65f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        c.drawCircle(cx, cy, r * 0.72f, glow)

        val star = Path().apply {
            moveTo(cx, cy - r)
            quadTo(cx, cy, cx + r, cy)
            quadTo(cx, cy, cx, cy + r)
            quadTo(cx, cy, cx - r, cy)
            quadTo(cx, cy, cx, cy - r)
            close()
        }
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            this.color = color
        }
        c.drawPath(star, p)
    }

    private fun paletteFor(mood: BrainMoodState): BrainStudioPalette = when (mood) {
        BrainMoodState.RADIANT_HAPPY -> BrainStudioPalette(
            specularTop = 0xFFFFE5F0.toInt(),
            highlight = 0xFFFFAFCB.toInt(),
            midTone = 0xFFFF6D9E.toInt(),
            shadowTone = 0xFFC53266.toInt(),
            deepShadow = 0xFF6A1436.toInt(),
            outline = 0xFF390A1E.toInt(),
            neckHighlight = 0xFFFFD8E6.toInt(),
            neckMid = 0xFFE07EA1.toInt(),
            bounceLight = 0x66FDE047,
            haloCore = 0x80FDE047,
            haloMid = 0x3834D399,
            synapseColor = 0xFF6EE7B7.toInt()
        )
        BrainMoodState.FOCUSED_GOOD -> BrainStudioPalette(
            specularTop = 0xFFFCE7F3.toInt(),
            highlight = 0xFFF9A8D4.toInt(),
            midTone = 0xFFEC4899.toInt(),
            shadowTone = 0xFF9D174D.toInt(),
            deepShadow = 0xFF500724.toInt(),
            outline = 0xFF360B22.toInt(),
            neckHighlight = 0xFFF5C7DB.toInt(),
            neckMid = 0xFFB85C85.toInt(),
            bounceLight = 0x5538BDF8,
            haloCore = 0x7038BDF8,
            haloMid = 0x2EA855F7,
            synapseColor = 0xFF38BDF8.toInt()
        )
        BrainMoodState.TIRED_SLIPPING -> BrainStudioPalette(
            specularTop = 0xFFEFE6EA.toInt(),
            highlight = 0xFFD5C1C9.toInt(),
            midTone = 0xFFA68B96.toInt(),
            shadowTone = 0xFF6B535D.toInt(),
            deepShadow = 0xFF3A2930.toInt(),
            outline = 0xFF261A1F.toInt(),
            neckHighlight = 0xFFD8C8CE.toInt(),
            neckMid = 0xFF8B737D.toInt(),
            bounceLight = 0x38FBBF24,
            haloCore = 0x4CF59E0B,
            haloMid = 0x1E78350F,
            synapseColor = 0xFFFBBF24.toInt()
        )
        BrainMoodState.ROTTEN_SAD -> BrainStudioPalette(
            specularTop = 0xFFE6E0D5.toInt(),
            highlight = 0xFFC7BFB1.toInt(),
            midTone = 0xFF988F80.toInt(),
            shadowTone = 0xFF5D544A.toInt(),
            deepShadow = 0xFF332C26.toInt(),
            outline = 0xFF1F1A17.toInt(),
            neckHighlight = 0xFFCFC7BA.toInt(),
            neckMid = 0xFF776E63.toInt(),
            bounceLight = 0x38F43F5E,
            haloCore = 0x559F1239,
            haloMid = 0x1E4C0519,
            synapseColor = 0xFFF43F5E.toInt()
        )
    }

    private data class BrainStudioPalette(
        val specularTop: Int,
        val highlight: Int,
        val midTone: Int,
        val shadowTone: Int,
        val deepShadow: Int,
        val outline: Int,
        val neckHighlight: Int,
        val neckMid: Int,
        val bounceLight: Int,
        val haloCore: Int,
        val haloMid: Int,
        val synapseColor: Int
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

    fun cardBackgroundFor(style: WidgetSurfaceStyle): Int = when (style) {
        WidgetSurfaceStyle.VIVID_STUDIO -> R.drawable.widget_bg
        WidgetSurfaceStyle.FROSTED_GLASS -> R.drawable.widget_bg_frosted
        WidgetSurfaceStyle.PURE_OLED -> R.drawable.widget_bg_oled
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
// 4. PRO HOME SCREEN WIDGET 1: FUTURISTIC BRAIN MINDSTATE HUD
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
                Toast.makeText(context, "🧠 MindState HUD Synced", Toast.LENGTH_SHORT).show()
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

                val brainBitmap = BrainCharacterRenderer.renderBrainBitmap(snapshot.mood, sizePx = 512)
                val progressBmp = BrainCharacterRenderer.renderHudProgressBarBitmap(
                    fraction = snapshot.vitalityPercent / 100f,
                    startColor = 0xFF38BDF8.toInt(),
                    endColor = when (snapshot.mood) {
                        BrainMoodState.RADIANT_HAPPY -> 0xFF34D399.toInt()
                        BrainMoodState.FOCUSED_GOOD -> 0xFFA855F7.toInt()
                        BrainMoodState.TIRED_SLIPPING -> 0xFFFBBF24.toInt()
                        BrainMoodState.ROTTEN_SAD -> 0xFFF43F5E.toInt()
                    }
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
                        "🧠 NEURAL HUD • ${snapshot.mood.badgeText} • ${snapshot.vitalityPercent}%"
                    )
                    views.setTextViewText(R.id.brain_widget_ratio, snapshot.ratioText)
                    views.setTextViewText(R.id.brain_widget_subtitle, snapshot.subtitleText)
                    views.setTextViewText(R.id.brain_widget_message, snapshot.headlineText)
                    views.setTextViewText(R.id.brain_widget_breakdown, snapshot.breakdownText)
                    views.setImageViewBitmap(R.id.brain_widget_progress_img, progressBmp)
                    views.setImageViewBitmap(R.id.brain_widget_character, brainBitmap)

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
// 5. PRO HOME SCREEN WIDGET 2: FUTURISTIC ALPHA HABITS HUD (5 Rows + Mini-Win + Full Stop/Complete)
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
                // Smart Sort: Incomplete habits first so your next actions are always visible at top!
                val habits = storage.loadHabitsOnly()
                    .sortedWith(compareBy<Habit> { it.isFullCompletedOn(today) }.thenBy { it.isCompletedOn(today) })
                val surfaceStyle = storage.getWidgetSurfaceStyle()

                val doneCount = habits.count { it.isCompletedOn(today) }
                val totalCount = habits.size
                val fraction = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount.toFloat()
                val pct = (fraction * 100f).toInt()

                val progressBmp = BrainCharacterRenderer.renderHudProgressBarBitmap(
                    fraction = fraction,
                    startColor = 0xFF38BDF8.toInt(),
                    endColor = 0xFF34D399.toInt()
                )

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
                    views.setInt(R.id.widget_root, "setBackgroundResource", ProWidgetPinHelper.cardBackgroundFor(surfaceStyle))
                    views.setTextViewText(R.id.widget_header_score, "$doneCount/$totalCount • $pct%")
                    views.setImageViewBitmap(R.id.widget_progress_img, progressBmp)
                    views.setTextViewText(
                        R.id.widget_subtitle,
                        if (doneCount == totalCount && totalCount > 0) {
                            "👑 All habits complete today! Neural Vitality at peak."
                        } else {
                            "⚡ Mini-Win (keep streak) • ✓ Complete & Stop Nudge"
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
                            views.setTextViewText(row.titleId, "${h.emoji} ${h.title}")

                            val statusMeta = when {
                                isFullDone -> "✓ Finished • 🔥${streak}d"
                                isMiniDone -> "⚡ Mini-Win Active • 🔥${streak}d"
                                h.reminderTime.isNotBlank() -> "🔥${streak}d • 🔔 ${h.reminderTime}"
                                else -> "🔥${streak}d streak • Pending"
                            }
                            views.setTextViewText(row.metaId, statusMeta)

                            // Mini-Win Button
                            views.setInt(
                                row.miniBtnId,
                                "setBackgroundResource",
                                if (isMiniDone) R.drawable.widget_btn_mini_done else R.drawable.widget_btn_mini
                            )
                            views.setTextColor(
                                row.miniBtnId,
                                if (isMiniDone) AColor.BLACK else AColor.parseColor("#FBBF24")
                            )

                            // Complete / Stop Full Button
                            views.setTextViewText(row.doneBtnId, if (isFullDone) "✓" else "✓")
                            views.setInt(
                                row.doneBtnId,
                                "setBackgroundResource",
                                if (isFullDone) R.drawable.widget_btn_done else R.drawable.widget_btn_pending
                            )
                            views.setTextColor(
                                row.doneBtnId,
                                if (isFullDone) AColor.BLACK else AColor.parseColor("#34D399")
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
// 6. PRO HOME SCREEN WIDGET 3: FUTURISTIC ALPHA MISSIONS HUD (5 Rows + Quick Add + Silence)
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
                val tasks = storage.loadTasksOnly()
                    .sortedWith(compareBy<TodoTask> { it.isCompleted }.thenBy { it.priority.ordinal })
                val surfaceStyle = storage.getWidgetSurfaceStyle()

                val totalCount = tasks.size
                val doneCount = tasks.count { it.isCompleted }
                val pendingCount = totalCount - doneCount
                val fraction = if (totalCount == 0) 1f else doneCount.toFloat() / totalCount.toFloat()

                val progressBmp = BrainCharacterRenderer.renderHudProgressBarBitmap(
                    fraction = fraction,
                    startColor = 0xFFF97316.toInt(),
                    endColor = 0xFFFBBF24.toInt()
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
                    views.setInt(R.id.task_widget_root, "setBackgroundResource", ProWidgetPinHelper.cardBackgroundFor(surfaceStyle))
                    views.setTextViewText(R.id.task_widget_header_score, "$pendingCount Left")
                    views.setImageViewBitmap(R.id.task_widget_progress_img, progressBmp)
                    views.setTextViewText(
                        R.id.task_widget_subtitle,
                        if (pendingCount == 0 && totalCount > 0) {
                            "🏆 All priority missions cleared!"
                        } else {
                            "Tap ✓ to finish mission & cancel follow-up alarm"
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
                                if (t.isCompleted) AColor.BLACK else AColor.parseColor("#34D399")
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
