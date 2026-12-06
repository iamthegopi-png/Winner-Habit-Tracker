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
// 1. BRAIN MOOD CALCULATOR (Tracks Habits + Tasks vs. Time of Day)
// ============================================================================
object BrainMoodCalculator {

    fun evaluate(
        habits: List<Habit>,
        tasks: List<TodoTask>,
        colorPref: BrainWidgetColorPref = BrainWidgetColorPref.AUTO_DYNAMIC,
        nowTime: LocalTime = LocalTime.now(),
        today: LocalDate = LocalDate.now()
    ): BrainMoodSnapshot {
        val habitsTotal = habits.size
        val habitsDone = habits.count { it.isCompletedOn(today) }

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
            hour = hour,
            colorPref = colorPref
        )
    }

    fun buildPreviewSnapshot(
        mood: BrainMoodState,
        colorPref: BrainWidgetColorPref
    ): BrainMoodSnapshot {
        return when (mood) {
            BrainMoodState.RADIANT_HAPPY ->
                buildSnapshot(mood, 8, 8, 0, 4, 4, 4, 4, 19, colorPref)
            BrainMoodState.FOCUSED_GOOD ->
                buildSnapshot(mood, 6, 8, 2, 3, 4, 3, 4, 14, colorPref)
            BrainMoodState.TIRED_SLIPPING ->
                buildSnapshot(mood, 3, 8, 5, 2, 4, 1, 4, 17, colorPref)
            BrainMoodState.ROTTEN_SAD ->
                buildSnapshot(mood, 1, 8, 7, 1, 4, 0, 4, 22, colorPref)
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
        hour: Int,
        colorPref: BrainWidgetColorPref
    ): BrainMoodSnapshot {
        val ratio = if (total == 0) 1f else completed.toFloat() / total.toFloat()

        val subtitle = when {
            total == 0 -> "Add habits or missions"
            remaining == 0 -> "All done today!"
            mood == BrainMoodState.ROTTEN_SAD -> "$remaining missed today"
            else -> "$remaining left today"
        }

        val headline = when (mood) {
            BrainMoodState.RADIANT_HAPPY ->
                if (remaining == 0) "Peak mind\nunlocked" else "Crushing it\ntoday!"
            BrainMoodState.FOCUSED_GOOD ->
                if (ratio >= 0.70f) "Almost\nthere!" else "Locked in\ntoday"
            BrainMoodState.TIRED_SLIPPING ->
                if (hour < 12) "Start your\nfirst win" else "Finish\nstrong now"
            BrainMoodState.ROTTEN_SAD ->
                if (hour >= 21 || ratio < 0.25f) "Try again\ntomorrow" else "Save your\nday now"
        }

        val themeColors = resolveThemeColors(mood, ratio, hour, colorPref)

        return BrainMoodSnapshot(
            mood = mood,
            completedCount = completed,
            totalCount = total,
            habitsDone = habitsDone,
            habitsTotal = habitsTotal,
            tasksDone = tasksDone,
            tasksTotal = tasksTotal,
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
        colorPref: BrainWidgetColorPref
    ): WidgetThemeStyle {
        val emerald = WidgetThemeStyle(0xFF065F46L, 0xFF047857L, 0xFF6EE7B7L, R.drawable.widget_brain_bg_emerald)
        val blue = WidgetThemeStyle(0xFF1E3A8AL, 0xFF1D4ED8L, 0xFF7DD3FCL, R.drawable.widget_brain_bg_blue)
        val purple = WidgetThemeStyle(0xFF4C1D95L, 0xFF6D28D9L, 0xFFD8B4FEL, R.drawable.widget_brain_bg_purple)
        val amber = WidgetThemeStyle(0xFF78350FL, 0xFF92400EL, 0xFFFCD34DL, R.drawable.widget_brain_bg_amber)
        val crimson = WidgetThemeStyle(0xFF6B1120L, 0xFF881828L, 0xFFFDA4AFL, R.drawable.widget_brain_bg_crimson)

        return when (mood) {
            BrainMoodState.ROTTEN_SAD -> crimson
            BrainMoodState.TIRED_SLIPPING -> if (hour >= 16) amber else purple
            BrainMoodState.FOCUSED_GOOD -> when (colorPref) {
                BrainWidgetColorPref.EMERALD_GREEN -> emerald
                BrainWidgetColorPref.COSMIC_PURPLE -> purple
                BrainWidgetColorPref.SAPPHIRE_BLUE -> blue
                BrainWidgetColorPref.AUTO_DYNAMIC -> if (ratio >= 0.68f) purple else blue
            }
            BrainMoodState.RADIANT_HAPPY -> when (colorPref) {
                BrainWidgetColorPref.SAPPHIRE_BLUE -> blue
                BrainWidgetColorPref.COSMIC_PURPLE -> purple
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
// 2. HIGH-PROFILE STUDIO 3D BRAIN BITMAP RENDERER (For Home Screen Widget)
// ============================================================================
object BrainCharacterRenderer {

    fun renderBrainBitmap(mood: BrainMoodState, sizePx: Int = 384): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val w = sizePx.toFloat()
        val h = sizePx.toFloat()
        val cx = w * 0.50f
        val cy = h * 0.49f

        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val pal = paletteFor(mood)

        // 1. Soft Studio Backlight Halo / Atmospheric Gloom
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = RadialGradient(
                cx,
                cy * 0.96f,
                w * 0.48f,
                intArrayOf(pal.haloCore, pal.haloMid, 0x00000000),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy * 0.96f, w * 0.48f, haloPaint)

        // 2. Sculpted Character Neck & Collar with Cast Ambient Shadow
        val neckPath = Path().apply {
            moveTo(cx - w * 0.135f, cy + h * 0.23f)
            cubicTo(
                cx - w * 0.13f, cy + h * 0.36f,
                cx - w * 0.19f, cy + h * 0.43f,
                cx - w * 0.25f, h * 0.99f
            )
            lineTo(cx + w * 0.25f, h * 0.99f)
            cubicTo(
                cx + w * 0.19f, cy + h * 0.43f,
                cx + w * 0.13f, cy + h * 0.36f,
                cx + w * 0.135f, cy + h * 0.23f
            )
            close()
        }
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(
            cx - w * 0.16f, cy + h * 0.26f,
            cx + w * 0.18f, h,
            intArrayOf(pal.deepShadow, pal.neckMid, pal.neckHighlight),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(neckPath, p)
        p.shader = null

        // Cast shadow from brain overhang onto neck
        val neckShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.deepShadow
            alpha = 150
            maskFilter = BlurMaskFilter((w * 0.03f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawOval(
            RectF(cx - w * 0.16f, cy + h * 0.22f, cx + w * 0.16f, cy + h * 0.35f),
            neckShadowPaint
        )

        p.style = Paint.Style.STROKE
        p.strokeWidth = w * 0.017f
        p.color = pal.outline
        p.strokeJoin = Paint.Join.ROUND
        canvas.drawPath(neckPath, p)

        // 3. Sculpted Dual-Hemisphere 3D Organic Brain Silhouette
        val brainSilhouette = buildBrainSilhouettePath(cx, cy, w, h)

        // Soft Drop Shadow Behind Brain Volume
        val dropShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x70000000
            maskFilter = BlurMaskFilter((w * 0.038f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        canvas.save()
        canvas.translate(0f, h * 0.025f)
        canvas.drawPath(brainSilhouette, dropShadowPaint)
        canvas.restore()

        // Base 3D Subsurface-Scattering Fill (Key-lit top-left, deep shadowed bottom-right)
        p.style = Paint.Style.FILL
        p.shader = RadialGradient(
            cx - w * 0.12f,
            cy - h * 0.18f,
            w * 0.62f,
            intArrayOf(pal.specularTop, pal.highlight, pal.midTone, pal.shadowTone, pal.deepShadow),
            floatArrayOf(0f, 0.24f, 0.56f, 0.84f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(brainSilhouette, p)
        p.shader = null

        // 4. Sculpted 3D Tubular Cortical Gyri & Sulci (Clipped inside Silhouette)
        canvas.save()
        canvas.clipPath(brainSilhouette)

        // Subtle warm subsurface bounce along bottom contour
        val bouncePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy + h * 0.26f, w * 0.38f,
                intArrayOf(pal.bounceLight, 0x00000000),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy + h * 0.26f, w * 0.38f, bouncePaint)

        // Draw sculpted 3D tubular brain folds (gyri)
        drawSculptedCorticalFolds(canvas, cx, cy, w, h, pal, mood)

        // Subtle organic mottling / decay creases when Rotten
        if (mood == BrainMoodState.ROTTEN_SAD) {
            val decayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x424E5438
                maskFilter = BlurMaskFilter((w * 0.032f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawCircle(cx - w * 0.25f, cy - h * 0.17f, w * 0.08f, decayPaint)
            canvas.drawCircle(cx + w * 0.28f, cy + h * 0.10f, w * 0.09f, decayPaint)
            canvas.drawCircle(cx + w * 0.18f, cy - h * 0.22f, w * 0.06f, decayPaint)
        }

        // Studio Specular Rim-Light along Upper-Left & Upper-Right Hemispheres
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = w * 0.022f
            color = if (mood == BrainMoodState.ROTTEN_SAD) 0x36FFF8E7 else 0x7AFFFFFF
            maskFilter = BlurMaskFilter((w * 0.015f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawArc(
            RectF(cx - w * 0.36f, cy - h * 0.32f, cx - w * 0.03f, cy - h * 0.02f),
            190f, 108f, false, rimPaint
        )
        canvas.drawArc(
            RectF(cx + w * 0.03f, cy - h * 0.32f, cx + w * 0.36f, cy - h * 0.02f),
            245f, 102f, false, rimPaint
        )

        canvas.restore()

        // Clean Studio Contour Stroke
        p.style = Paint.Style.STROKE
        p.strokeWidth = w * 0.018f
        p.color = pal.outline
        p.strokeJoin = Paint.Join.ROUND
        canvas.drawPath(brainSilhouette, p)

        // 5. High-Detail Studio Facial Expression & Mood FX
        drawStudioBrainFace(canvas, cx, cy, w, h, pal, mood)

        return bitmap
    }

    private fun buildBrainSilhouettePath(cx: Float, cy: Float, w: Float, h: Float): Path {
        return Path().apply {
            // Top center longitudinal fissure dip
            moveTo(cx, cy - h * 0.26f)
            // Right frontal & upper parietal dome
            cubicTo(
                cx + w * 0.07f, cy - h * 0.38f,
                cx + w * 0.28f, cy - h * 0.37f,
                cx + w * 0.34f, cy - h * 0.20f
            )
            // Right temporal lobe bulge
            cubicTo(
                cx + w * 0.46f, cy - h * 0.14f,
                cx + w * 0.47f, cy + h * 0.08f,
                cx + w * 0.36f, cy + h * 0.16f
            )
            // Right lower cheek / cerebellum tuck
            cubicTo(
                cx + w * 0.35f, cy + h * 0.28f,
                cx + w * 0.22f, cy + h * 0.33f,
                cx + w * 0.11f, cy + h * 0.29f
            )
            // Chin base curve
            cubicTo(
                cx + w * 0.04f, cy + h * 0.33f,
                cx - w * 0.04f, cy + h * 0.33f,
                cx - w * 0.11f, cy + h * 0.29f
            )
            // Left lower cheek / cerebellum tuck
            cubicTo(
                cx - w * 0.22f, cy + h * 0.33f,
                cx - w * 0.35f, cy + h * 0.28f,
                cx - w * 0.36f, cy + h * 0.16f
            )
            // Left temporal lobe bulge
            cubicTo(
                cx - w * 0.47f, cy + h * 0.08f,
                cx - w * 0.46f, cy - h * 0.14f,
                cx - w * 0.34f, cy - h * 0.20f
            )
            // Left frontal & upper parietal dome back to center dip
            cubicTo(
                cx - w * 0.28f, cy - h * 0.37f,
                cx - w * 0.07f, cy - h * 0.38f,
                cx, cy - h * 0.26f
            )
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
            // Center fissure
            Path().apply {
                moveTo(cx, cy - h * 0.28f)
                cubicTo(cx - w * 0.015f, cy - h * 0.20f, cx + w * 0.015f, cy - h * 0.15f, cx, cy - h * 0.09f)
            },
            // Left upper S-fold
            Path().apply {
                moveTo(cx - w * 0.28f, cy - h * 0.23f)
                cubicTo(cx - w * 0.19f, cy - h * 0.29f, cx - w * 0.14f, cy - h * 0.14f, cx - w * 0.06f, cy - h * 0.19f)
            },
            // Right upper S-fold
            Path().apply {
                moveTo(cx + w * 0.28f, cy - h * 0.23f)
                cubicTo(cx + w * 0.19f, cy - h * 0.29f, cx + w * 0.14f, cy - h * 0.14f, cx + w * 0.06f, cy - h * 0.19f)
            },
            // Left temporal curl
            Path().apply {
                moveTo(cx - w * 0.41f, cy - h * 0.08f)
                cubicTo(cx - w * 0.30f, cy - h * 0.12f, cx - w * 0.28f, cy + h * 0.02f, cx - w * 0.37f, cy + h * 0.09f)
            },
            // Right temporal curl
            Path().apply {
                moveTo(cx + w * 0.41f, cy - h * 0.08f)
                cubicTo(cx + w * 0.30f, cy - h * 0.12f, cx + w * 0.28f, cy + h * 0.02f, cx + w * 0.37f, cy + h * 0.09f)
            },
            // Left lower cheek fold
            Path().apply {
                moveTo(cx - w * 0.31f, cy + h * 0.20f)
                quadTo(cx - w * 0.22f, cy + h * 0.16f, cx - w * 0.17f, cy + h * 0.26f)
            },
            // Right lower cheek fold
            Path().apply {
                moveTo(cx + w * 0.31f, cy + h * 0.20f)
                quadTo(cx + w * 0.22f, cy + h * 0.16f, cx + w * 0.17f, cy + h * 0.26f)
            },
            // Top-left parietal notch
            Path().apply {
                moveTo(cx - w * 0.17f, cy - h * 0.33f)
                quadTo(cx - w * 0.14f, cy - h * 0.26f, cx - w * 0.22f, cy - h * 0.25f)
            },
            // Top-right parietal notch
            Path().apply {
                moveTo(cx + w * 0.17f, cy - h * 0.33f)
                quadTo(cx + w * 0.14f, cy - h * 0.26f, cx + w * 0.22f, cy - h * 0.25f)
            }
        )

        // Pass 1: Soft recessed crevice shadow (Ambient Occlusion)
        val aoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = w * 0.036f
            color = pal.deepShadow
            alpha = if (mood == BrainMoodState.ROTTEN_SAD) 160 else 110
            maskFilter = BlurMaskFilter((w * 0.014f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        // Pass 2: Raised glossy ridge highlight offset top-left
        val ridgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = w * 0.020f
            color = pal.specularTop
            alpha = if (mood == BrainMoodState.ROTTEN_SAD) 80 else 145
            maskFilter = BlurMaskFilter((w * 0.008f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        // Pass 3: Crisp sulcus crease line
        val creasePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = w * 0.012f
            color = pal.outline
            alpha = if (mood == BrainMoodState.ROTTEN_SAD) 185 else 130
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
                // Soft blurred translucent blush cheeks
                val blushPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0x77FF3E81
                    maskFilter = BlurMaskFilter((w * 0.028f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
                }
                c.drawOval(RectF(leftX - w * 0.11f, eyeY + h * 0.055f, leftX + w * 0.03f, eyeY + h * 0.14f), blushPaint)
                c.drawOval(RectF(rightX - w * 0.03f, eyeY + h * 0.055f, rightX + w * 0.11f, eyeY + h * 0.14f), blushPaint)

                drawStudioIrisEye(c, leftX, eyeY, w * 0.076f, pal.outline, 0xFF38BDF8.toInt(), 0xFF0F172A.toInt(), isSparkling = true)
                drawStudioIrisEye(c, rightX, eyeY, w * 0.076f, pal.outline, 0xFF38BDF8.toInt(), 0xFF0F172A.toInt(), isSparkling = true)

                // Sculpted joyful open smile with depth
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

                // Golden & Emerald Studio Sparkles
                drawGlowStar(c, cx - w * 0.37f, cy - h * 0.28f, w * 0.062f, 0xFFFDE047.toInt())
                drawGlowStar(c, cx + w * 0.38f, cy - h * 0.24f, w * 0.050f, AColor.WHITE)
                drawGlowStar(c, cx + w * 0.40f, cy + h * 0.21f, w * 0.042f, 0xFF34D399.toInt())
            }

            BrainMoodState.FOCUSED_GOOD -> {
                val blushPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0x4D7C3AED
                    maskFilter = BlurMaskFilter((w * 0.025f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
                }
                c.drawOval(RectF(leftX - w * 0.10f, eyeY + h * 0.06f, leftX + w * 0.02f, eyeY + h * 0.13f), blushPaint)
                c.drawOval(RectF(rightX - w * 0.02f, eyeY + h * 0.06f, rightX + w * 0.10f, eyeY + h * 0.13f), blushPaint)

                drawStudioIrisEye(c, leftX, eyeY, w * 0.070f, pal.outline, 0xFF6366F1.toInt(), 0xFF1E1B4B.toInt(), isSparkling = false)
                drawStudioIrisEye(c, rightX, eyeY, w * 0.070f, pal.outline, 0xFF6366F1.toInt(), 0xFF1E1B4B.toInt(), isSparkling = false)

                // Confident sculpted eyebrows
                p.style = Paint.Style.STROKE
                p.color = pal.outline
                p.strokeWidth = w * 0.020f
                p.strokeCap = Paint.Cap.ROUND
                c.drawArc(RectF(leftX - w * 0.075f, eyeY - h * 0.125f, leftX + w * 0.075f, eyeY - h * 0.045f), 200f, 140f, false, p)
                c.drawArc(RectF(rightX - w * 0.075f, eyeY - h * 0.125f, rightX + w * 0.075f, eyeY - h * 0.045f), 200f, 140f, false, p)

                // Confident grin
                val grin = Path().apply {
                    moveTo(cx - w * 0.095f, cy + h * 0.155f)
                    quadTo(cx, cy + h * 0.235f, cx + w * 0.095f, cy + h * 0.155f)
                }
                p.strokeWidth = w * 0.020f
                c.drawPath(grin, p)

                // Electric Cyan Synapse Bolt Spark
                drawGlowStar(c, cx + w * 0.36f, cy - h * 0.27f, w * 0.046f, 0xFF38BDF8.toInt())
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

                // Glossy 3D sweat drop
                drawGlossySweatDrop(c, cx + w * 0.30f, cy - h * 0.18f, w * 0.055f, pal.outline)
            }

            BrainMoodState.ROTTEN_SAD -> {
                // Deep bruised plum-brown sunken eye sockets & heavy bags
                val socketPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xAA4D2936.toInt()
                    maskFilter = BlurMaskFilter((w * 0.028f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
                }
                c.drawOval(RectF(leftX - w * 0.125f, eyeY - h * 0.02f, leftX + w * 0.11f, eyeY + h * 0.145f), socketPaint)
                c.drawOval(RectF(rightX - w * 0.11f, eyeY - h * 0.02f, rightX + w * 0.125f, eyeY + h * 0.145f), socketPaint)

                // Sculpted double under-eye crease folds
                p.style = Paint.Style.STROKE
                p.color = pal.outline
                p.alpha = 185
                p.strokeWidth = w * 0.012f
                p.strokeCap = Paint.Cap.ROUND
                c.drawArc(RectF(leftX - w * 0.105f, eyeY + h * 0.02f, leftX + w * 0.09f, eyeY + h * 0.115f), 14f, 152f, false, p)
                c.drawArc(RectF(leftX - w * 0.085f, eyeY + h * 0.055f, leftX + w * 0.07f, eyeY + h * 0.135f), 20f, 140f, false, p)
                c.drawArc(RectF(rightX - w * 0.09f, eyeY + h * 0.02f, rightX + w * 0.105f, eyeY + h * 0.115f), 14f, 152f, false, p)
                c.drawArc(RectF(rightX - w * 0.07f, eyeY + h * 0.055f, rightX + w * 0.085f, eyeY + h * 0.135f), 20f, 140f, false, p)

                drawStudioHeavyEye(c, leftX, eyeY + h * 0.012f, w * 0.098f, h * 0.062f, pal.midTone, pal.shadowTone, pal.outline, isRotten = true)
                drawStudioHeavyEye(c, rightX, eyeY + h * 0.012f, w * 0.098f, h * 0.062f, pal.midTone, pal.shadowTone, pal.outline, isRotten = true)

                // Deep exhausted downturned frown + chin crease
                p.alpha = 255
                p.strokeWidth = w * 0.022f
                val frown = Path().apply {
                    moveTo(cx - w * 0.115f, cy + h * 0.215f)
                    cubicTo(cx - w * 0.045f, cy + h * 0.145f, cx + w * 0.045f, cy + h * 0.145f, cx + w * 0.115f, cy + h * 0.215f)
                }
                c.drawPath(frown, p)

                p.alpha = 150
                p.strokeWidth = w * 0.012f
                c.drawArc(RectF(cx - w * 0.058f, cy + h * 0.205f, cx + w * 0.058f, cy + h * 0.248f), 205f, 130f, false, p)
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

        // 1. 3D Spherical Sclera with rim AO
        p.style = Paint.Style.FILL
        p.shader = RadialGradient(
            x - r * 0.2f, y - r * 0.2f, r * 1.1f,
            intArrayOf(AColor.WHITE, 0xFFF1F5F9.toInt(), 0xFFCBD5E1.toInt()),
            floatArrayOf(0f, 0.72f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(x, y, r, p)

        // 2. Luminous Radial Iris
        p.shader = RadialGradient(
            x, y + r * 0.18f, r * 0.78f,
            intArrayOf(irisColor, irisDark, 0xFF0A0D18.toInt()),
            floatArrayOf(0f, 0.65f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(x, y, r * 0.74f, p)
        p.shader = null

        // 3. Deep Pupil
        p.color = 0xFF090B12.toInt()
        c.drawCircle(x, y, r * 0.44f, p)

        // 4. Dual Studio Softbox Catchlights
        p.color = AColor.WHITE
        c.drawOval(RectF(x - r * 0.50f, y - r * 0.52f, x - r * 0.04f, y - r * 0.12f), p)
        if (isSparkling) {
            c.drawCircle(x + r * 0.26f, y + r * 0.26f, r * 0.16f, p)
        }

        // 5. Crisp Eyelash Rim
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

        // Sclera with subtle bloodshot tint when Rotten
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

        // Tired iris + half-covered pupil
        p.color = if (isRotten) 0xFF453A36.toInt() else 0xFF3F3D56.toInt()
        c.drawCircle(x, y + ry * 0.14f, ry * 0.62f, p)
        p.color = 0xFF141012.toInt()
        c.drawCircle(x, y + ry * 0.15f, ry * 0.36f, p)
        p.color = 0xBBFFFFFF.toInt()
        c.drawCircle(x - ry * 0.18f, y + ry * 0.04f, ry * 0.15f, p)

        // Heavy upper eyelid with thickness + cast shadow onto sclera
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
            alpha = 140
            maskFilter = BlurMaskFilter((r * 0.6f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        c.drawCircle(cx, cy, r * 0.68f, glow)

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
            specularTop = 0xFFFFE4EE.toInt(),
            highlight = 0xFFFFAEC9.toInt(),
            midTone = 0xFFFF6E9F.toInt(),
            shadowTone = 0xFFC83467.toInt(),
            deepShadow = 0xFF6B1435.toInt(),
            outline = 0xFF3B0A1F.toInt(),
            neckHighlight = 0xFFFFD8E6.toInt(),
            neckMid = 0xFFE37EA2.toInt(),
            bounceLight = 0x55FDE047,
            haloCore = 0x77FDE047,
            haloMid = 0x3334D399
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
            bounceLight = 0x4D38BDF8,
            haloCore = 0x6638BDF8,
            haloMid = 0x26A855F7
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
            bounceLight = 0x33FBBF24,
            haloCore = 0x44F59E0B,
            haloMid = 0x1A78350F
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
            bounceLight = 0x33F43F5E,
            haloCore = 0x4D9F1239,
            haloMid = 0x1A4C0519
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
        val haloMid: Int
    )
}

// ============================================================================
// 3. HOME SCREEN WIDGET 1: REACTIVE BRAIN MOOD WIDGET
// ============================================================================
class BrainMoodWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateAllBrainWidgets(context)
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

                val snapshot = BrainMoodCalculator.evaluate(
                    habits = habits,
                    tasks = tasks,
                    colorPref = colorPref
                )
                val brainBitmap = BrainCharacterRenderer.renderBrainBitmap(snapshot.mood, sizePx = 384)

                val openPending = PendingIntent.getActivity(
                    context,
                    99,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                for (widgetId in ids) {
                    val views = RemoteViews(context.packageName, R.layout.brain_widget_layout)
                    views.setInt(R.id.brain_widget_root, "setBackgroundResource", snapshot.drawableResId)
                    views.setTextViewText(R.id.brain_widget_ratio, snapshot.ratioText)
                    views.setTextViewText(R.id.brain_widget_subtitle, snapshot.subtitleText)
                    views.setTextViewText(R.id.brain_widget_message, snapshot.headlineText)
                    views.setTextViewText(R.id.brain_widget_breakdown, snapshot.breakdownText)
                    views.setImageViewBitmap(R.id.brain_widget_character, brainBitmap)
                    views.setOnClickPendingIntent(R.id.brain_widget_root, openPending)
                    manager.updateAppWidget(widgetId, views)
                }
            } catch (_: Exception) {
            }
        }
    }
}

// ============================================================================
// 4. HOME SCREEN WIDGET 2: ALPHA HABITS CHECKLIST WIDGET
// ============================================================================
class HabitWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateAllWidgets(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_TOGGLE_HABIT) {
            val habitId = intent.getStringExtra(EXTRA_HABIT_ID) ?: return
            val storage = StudioStorageManager(context)
            val resultPair = storage.toggleHabitDirectlyFromWidget(habitId)
            if (resultPair != null) {
                val (toggledTitle, soundUri) = resultPair
                CelebrationSoundEngine.playCustomOrDefaultSound(context, soundUri, isReminder = false)
                Toast.makeText(context, "⚡ $toggledTitle Complete! +35 XP", Toast.LENGTH_SHORT).show()
            }
            updateAllWidgets(context)
            BrainMoodWidgetProvider.updateAllBrainWidgets(context)
        }
    }

    companion object {
        const val ACTION_WIDGET_TOGGLE_HABIT = "com.vibrant.habittracker.ACTION_WIDGET_TOGGLE_HABIT"
        const val EXTRA_HABIT_ID = "EXTRA_HABIT_ID"

        fun updateAllWidgets(context: Context) {
            try {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, HabitWidgetProvider::class.java))
                if (ids.isEmpty()) return

                val storage = StudioStorageManager(context)
                val habits = storage.loadHabitsOnly()
                val today = LocalDate.now()
                val doneCount = habits.count { it.isCompletedOn(today) }

                val rowIds = listOf(
                    Triple(R.id.widget_row_1, R.id.widget_title_1, R.id.widget_btn_1),
                    Triple(R.id.widget_row_2, R.id.widget_title_2, R.id.widget_btn_2),
                    Triple(R.id.widget_row_3, R.id.widget_title_3, R.id.widget_btn_3),
                    Triple(R.id.widget_row_4, R.id.widget_title_4, R.id.widget_btn_4)
                )

                for (widgetId in ids) {
                    val views = RemoteViews(context.packageName, R.layout.habit_widget_layout)
                    views.setTextViewText(R.id.widget_header_score, "$doneCount/${habits.size} Done")

                    val openPending = PendingIntent.getActivity(
                        context,
                        0,
                        Intent(context, MainActivity::class.java),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_header_title, openPending)

                    for (i in 0 until 4) {
                        val (rowId, titleId, btnId) = rowIds[i]
                        if (i < habits.size) {
                            val h = habits[i]
                            val isDone = h.isCompletedOn(today)
                            views.setViewVisibility(rowId, View.VISIBLE)
                            views.setTextViewText(titleId, "${h.emoji} ${h.title}  •  🔥${h.currentStreak(today)}d")
                            views.setTextViewText(btnId, if (isDone) "✓" else "+")
                            views.setInt(
                                btnId,
                                "setBackgroundResource",
                                if (isDone) R.drawable.widget_btn_done else R.drawable.widget_btn_pending
                            )
                            views.setTextColor(
                                btnId,
                                if (isDone) AColor.BLACK else AColor.parseColor("#34D399")
                            )

                            val toggleIntent = Intent(context, HabitWidgetProvider::class.java).apply {
                                action = ACTION_WIDGET_TOGGLE_HABIT
                                putExtra(EXTRA_HABIT_ID, h.id)
                            }
                            val togglePending = PendingIntent.getBroadcast(
                                context,
                                h.id.hashCode(),
                                toggleIntent,
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                            )
                            views.setOnClickPendingIntent(btnId, togglePending)
                        } else {
                            views.setViewVisibility(rowId, View.GONE)
                        }
                    }
                    manager.updateAppWidget(widgetId, views)
                }
            } catch (_: Exception) {
            }
        }
    }
}

// ============================================================================
// 5. HOME SCREEN WIDGET 3: ALPHA MISSIONS (TASKS) WIDGET
// ============================================================================
class TaskWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateAllTaskWidgets(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_TOGGLE_TASK) {
            val taskId = intent.getStringExtra(EXTRA_TASK_ID) ?: return
            val storage = StudioStorageManager(context)
            val resultPair = storage.toggleTaskDirectlyFromWidget(taskId)
            if (resultPair != null) {
                val (completedTitle, soundUri) = resultPair
                CelebrationSoundEngine.playCustomOrDefaultSound(context, soundUri, isReminder = false)
                Toast.makeText(context, "🎯 Mission Complete: $completedTitle!", Toast.LENGTH_SHORT).show()
            }
            updateAllTaskWidgets(context)
            BrainMoodWidgetProvider.updateAllBrainWidgets(context)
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
                val pendingCount = tasks.count { !it.isCompleted }

                val rowIds = listOf(
                    Triple(R.id.task_widget_row_1, R.id.task_widget_title_1, R.id.task_widget_btn_1),
                    Triple(R.id.task_widget_row_2, R.id.task_widget_title_2, R.id.task_widget_btn_2),
                    Triple(R.id.task_widget_row_3, R.id.task_widget_title_3, R.id.task_widget_btn_3),
                    Triple(R.id.task_widget_row_4, R.id.task_widget_title_4, R.id.task_widget_btn_4)
                )

                for (widgetId in ids) {
                    val views = RemoteViews(context.packageName, R.layout.task_widget_layout)
                    views.setTextViewText(R.id.task_widget_header_score, "$pendingCount Active")

                    val openPending = PendingIntent.getActivity(
                        context,
                        1,
                        Intent(context, MainActivity::class.java),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.task_widget_header_title, openPending)

                    for (i in 0 until 4) {
                        val (rowId, titleId, btnId) = rowIds[i]
                        if (i < tasks.size) {
                            val t = tasks[i]
                            val renewIcon = if (t.isRecurring) " 🔄" else ""
                            views.setViewVisibility(rowId, View.VISIBLE)
                            views.setTextViewText(titleId, "[${t.priority.shortTag}] ${t.title}$renewIcon")
                            views.setTextViewText(btnId, "✓")
                            views.setInt(
                                btnId,
                                "setBackgroundResource",
                                if (t.isCompleted) R.drawable.widget_btn_done else R.drawable.widget_btn_pending
                            )
                            views.setTextColor(
                                btnId,
                                if (t.isCompleted) AColor.BLACK else AColor.parseColor("#34D399")
                            )

                            val toggleIntent = Intent(context, TaskWidgetProvider::class.java).apply {
                                action = ACTION_WIDGET_TOGGLE_TASK
                                putExtra(EXTRA_TASK_ID, t.id)
                            }
                            val togglePending = PendingIntent.getBroadcast(
                                context,
                                t.id.hashCode(),
                                toggleIntent,
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                            )
                            views.setOnClickPendingIntent(btnId, togglePending)
                        } else {
                            views.setViewVisibility(rowId, View.GONE)
                        }
                    }
                    manager.updateAppWidget(widgetId, views)
                }
            } catch (_: Exception) {
            }
        }
    }
}
