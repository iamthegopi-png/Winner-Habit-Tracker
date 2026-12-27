package com.vibrant.habittracker

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PsychologyAlt
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewWeek
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

// ============================================================================
// TAB 0: STUDIO HABIT TRACKER (Inline Notes, Vision Photos, Win Ribbon & Ignite)
// ============================================================================
@Composable
fun StudioHabitTrackerSection(
    vm: HabitTrackerViewModel,
    onOpenSentinelSheet: () -> Unit,
    onOpenBrainStudio: () -> Unit,
    onJumpToExecute: () -> Unit,
    onNewHabit: () -> Unit,
    onEditHabit: (Habit) -> Unit,
    onLaunchFocusTimer: (Habit) -> Unit
) {
    val context = LocalContext.current
    var habitToLogCustom by remember { mutableStateOf<Habit?>(null) }

    val filteredHabits = remember(
        vm.habits.toList(),
        vm.selectedTimeOfDay.value,
        vm.selectedCategory.value
    ) {
        vm.habits.filter { h ->
            val matchesTime = vm.selectedTimeOfDay.value == TimeOfDay.ALL ||
                h.timeOfDay == vm.selectedTimeOfDay.value ||
                h.timeOfDay == TimeOfDay.ALL
            val matchesCat = vm.selectedCategory.value == "All" ||
                h.category.equals(vm.selectedCategory.value, ignoreCase = true)
            matchesTime && matchesCat
        }
    }

    val brainSnap = vm.cachedBrainSnapshot.value

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "brain_mood_card") {
            StaggeredEntrance(index = 0) {
                BrainMoodDashboardCard(
                    snapshot = brainSnap,
                    onOpenWidgetStudio = onOpenBrainStudio
                )
            }
        }

        item(key = "daily_win_ribbon") {
            StaggeredEntrance(index = 1) {
                DailyWinRibbonCard(
                    winFraction = vm.cachedDailyWinFraction.floatValue,
                    completedCount = brainSnap.completedCount,
                    totalCount = brainSnap.totalCount,
                    onJumpToExecute = onJumpToExecute
                )
            }
        }

        item(key = "sentinel_hero") {
            StaggeredEntrance(index = 2) {
                SentinelHeroCard(
                    vm = vm,
                    onOpenSentinelSheet = onOpenSentinelSheet
                )
            }
        }

        item(key = "daily_quests") {
            StaggeredEntrance(index = 3) {
                DailyBonusQuestsRow(
                    quests = vm.cachedDailyQuests.value,
                    onClaimQuest = { vm.claimDailyQuest(context, it) }
                )
            }
        }

        item(key = "seven_day_strip") {
            StaggeredEntrance(index = 4) {
                InteractiveSevenDayCalendarStrip(
                    habits = vm.habits,
                    selectedDate = vm.selectedDate.value,
                    onSelectDate = { vm.selectedDate.value = it }
                )
            }
        }

        item(key = "filter_bar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(TimeOfDay.entries) { tod ->
                        val active = vm.selectedTimeOfDay.value == tod
                        Surface(
                            color = if (active) AppColors.MintGlow.copy(alpha = 0.16f) else AppColors.BgCard,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                width = 0.8.dp,
                                color = if (active) AppColors.MintGlow else AppColors.BorderSubtle
                            ),
                            modifier = Modifier.clickable { vm.selectedTimeOfDay.value = tod }
                        ) {
                            Text(
                                text = "${tod.icon} ${tod.label}",
                                color = if (active) AppColors.MintGlow else AppColors.TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.width(6.dp))

                IconButton(
                    onClick = {
                        vm.habitViewMode.value = when (vm.habitViewMode.value) {
                            HabitViewMode.STUDIO_CARDS -> HabitViewMode.HEATMAP_GRID
                            HabitViewMode.HEATMAP_GRID -> HabitViewMode.COMPACT_WEEKLY
                            HabitViewMode.COMPACT_WEEKLY -> HabitViewMode.STUDIO_CARDS
                        }
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AppColors.BgCardElevated)
                ) {
                    Icon(
                        imageVector = when (vm.habitViewMode.value) {
                            HabitViewMode.STUDIO_CARDS -> Icons.Default.ViewAgenda
                            HabitViewMode.HEATMAP_GRID -> Icons.Default.GridOn
                            HabitViewMode.COMPACT_WEEKLY -> Icons.Default.ViewWeek
                        },
                        contentDescription = "Switch View",
                        tint = AppColors.CyberCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(Modifier.width(6.dp))

                IconButton(
                    onClick = onNewHabit,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AppColors.MintGlow)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Habit",
                        tint = Color.Black,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        itemsIndexed(filteredHabits, key = { _, h -> h.id }) { idx, habit ->
            val isPinned = vm.isPinnedTopThree(habit.id, isHabit = true)
            StaggeredEntrance(index = (idx + 5).coerceAtMost(7)) {
                StudioHabitCard(
                    habit = habit,
                    selectedDate = vm.selectedDate.value,
                    viewMode = vm.habitViewMode.value,
                    isPinnedTopThree = isPinned,
                    onToggleOrStep = { vm.toggleOrStepHabit(context, habit, vm.selectedDate.value) },
                    onMiniWin = { vm.completeHabitMiniWin(context, habit, vm.selectedDate.value) },
                    onIgnite = {
                        vm.startIgnitionSprint(
                            context = context,
                            targetId = habit.id,
                            isHabit = true,
                            title = habit.title,
                            tinyStepHint = habit.miniVersion.ifBlank { habit.notes.lines().firstOrNull().orEmpty() }
                        )
                    },
                    onTogglePinTopThree = { vm.toggleTopThreePin(context, habit.id, isHabit = true) },
                    onSaveQuickNotes = { updatedText -> vm.updateHabitNotesQuick(context, habit.id, updatedText) },
                    onDecrement = {
                        val cur = habit.valueOn(vm.selectedDate.value)
                        vm.setHabitMeasurement(
                            context = context,
                            habit = habit,
                            newAmount = (cur - habit.stepSize).coerceAtLeast(0f),
                            date = vm.selectedDate.value
                        )
                    },
                    onToggleAnyDate = { d -> vm.toggleOrStepHabit(context, habit, d) },
                    onOpenCustomValue = { habitToLogCustom = habit },
                    onLaunchFocus = { onLaunchFocusTimer(habit) },
                    onEdit = { onEditHabit(habit) },
                    onDelete = { vm.deleteHabit(context, habit.id) }
                )
            }
        }

        item { Spacer(Modifier.height(28.dp)) }
    }

    habitToLogCustom?.let { habit ->
        CustomMeasurementDialog(
            habit = habit,
            selectedDate = vm.selectedDate.value,
            onDismiss = { habitToLogCustom = null },
            onSave = { amount ->
                vm.setHabitMeasurement(context, habit, amount, vm.selectedDate.value)
                habitToLogCustom = null
            }
        )
    }
}

@Composable
fun InteractiveSevenDayCalendarStrip(
    habits: List<Habit>,
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit
) {
    val today = remember { LocalDate.now() }
    val days = remember(today) { (6 downTo 0).map { today.minusDays(it.toLong()) } }
    val total = habits.size.coerceAtLeast(1)

    StudioGlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            days.forEach { date ->
                val isSelected = date == selectedDate
                val isToday = date == today
                val doneCount = habits.count { it.isCompletedOn(date) }
                val progress by animateFloatAsState(
                    targetValue = (doneCount.toFloat() / total.toFloat()).coerceIn(0f, 1f),
                    animationSpec = spring(stiffness = Spring.StiffnessLow),
                    label = "dayRing"
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) AppColors.MintGlow.copy(alpha = 0.14f) else Color.Transparent)
                        .clickable { onSelectDate(date) }
                        .padding(horizontal = 5.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (isToday) {
                            "TODAY"
                        } else {
                            date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).uppercase().take(3)
                        },
                        color = if (isSelected) AppColors.MintGlow else AppColors.TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(5.dp))
                    Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 3.dp.toPx()
                            drawCircle(color = AppColors.BorderSubtle, style = Stroke(width = stroke))
                            drawArc(
                                color = if (progress >= 1f) AppColors.MintGlow else AppColors.CyberCyan,
                                startAngle = -90f,
                                sweepAngle = 360f * progress,
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = "${date.dayOfMonth}",
                            color = AppColors.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "$doneCount/${habits.size}",
                        color = if (doneCount == habits.size && habits.isNotEmpty()) {
                            AppColors.MintGlow
                        } else {
                            AppColors.TextMuted
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun StudioHabitCard(
    habit: Habit,
    selectedDate: LocalDate,
    viewMode: HabitViewMode,
    isPinnedTopThree: Boolean,
    onToggleOrStep: () -> Unit,
    onMiniWin: () -> Unit,
    onIgnite: () -> Unit,
    onTogglePinTopThree: () -> Unit,
    onSaveQuickNotes: (String) -> Unit,
    onDecrement: () -> Unit,
    onToggleAnyDate: (LocalDate) -> Unit,
    onOpenCustomValue: () -> Unit,
    onLaunchFocus: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isFullDone = habit.isFullCompletedOn(selectedDate)
    val isMiniDone = habit.isMiniWinOn(selectedDate)
    val isAnyDone = isFullDone || isMiniDone
    val valueToday = habit.valueOn(selectedDate)
    val progress = habit.progressOn(selectedDate)
    val streak = remember(habit.logs, habit.miniWinDates, selectedDate) { habit.currentStreak() }
    var sparkTrigger by remember { mutableIntStateOf(0) }

    // Inline Expandable Habit Notes & Vision Photo state
    var notesExpanded by remember { mutableStateOf(false) }
    var editingNotesInline by remember { mutableStateOf(false) }
    var notesDraft by remember(habit.notes) { mutableStateOf(habit.notes) }
    val hasNotesOrPhoto = habit.notes.isNotBlank() || habit.photoUri.isNotBlank()

    val scale by animateFloatAsState(
        targetValue = if (isFullDone) 1.06f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "habitBtnScale"
    )

    StudioGlassCard(
        cornerRadius = 24.dp,
        accentColor = if (isAnyDone) habit.accentColor else AppColors.BorderSubtle,
        accentAlpha = if (isAnyDone) 0.65f else 0.35f,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { notesExpanded = !notesExpanded }
                        .padding(end = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(habit.accentColor.copy(alpha = 0.14f))
                            .border(0.9.dp, habit.accentColor.copy(alpha = 0.4f), RoundedCornerShape(15.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(habit.emoji, fontSize = 22.sp)
                    }

                    Spacer(Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = habit.title,
                            color = AppColors.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val hintLine = when {
                            habit.miniVersion.isNotBlank() -> "⚡ Mini-Win: ${habit.miniVersion}"
                            habit.habitStackingCue.isNotBlank() -> "🔗 ${habit.habitStackingCue}"
                            else -> ""
                        }
                        if (hintLine.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = hintLine,
                                color = AppColors.TextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.size(56.dp),
                    contentAlignment = Alignment.Center
                ) {
                    MicroSparkBurst(
                        triggerCount = sparkTrigger,
                        accentColor = habit.accentColor,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .scale(scale)
                            .size(46.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(
                                when {
                                    isFullDone -> habit.accentColor
                                    isMiniDone -> AppColors.SolarGold.copy(alpha = 0.28f)
                                    else -> habit.accentColor.copy(alpha = 0.15f)
                                }
                            )
                            .border(
                                width = 1.4.dp,
                                color = if (isMiniDone && !isFullDone) AppColors.SolarGold else habit.accentColor,
                                shape = RoundedCornerShape(15.dp)
                            )
                            .studioBounceClick {
                                if (!isFullDone || habit.type == HabitType.MEASUREMENT || habit.type == HabitType.FOCUS_TIMER) {
                                    sparkTrigger += 1
                                }
                                onToggleOrStep()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                habit.type == HabitType.QUIT_SHIELD -> Icons.Default.Shield
                                isFullDone -> Icons.Default.Check
                                isMiniDone -> Icons.Default.Bolt
                                else -> Icons.Default.Add
                            },
                            contentDescription = "Complete",
                            tint = when {
                                isFullDone -> Color.Black
                                isMiniDone -> AppColors.SolarGold
                                else -> habit.accentColor
                            }
                        )
                    }
                }
            }

            // Easy-View Collapsed Note Preview (Always Readable at a Glance, 1-Tap to Expand Full Note + Photo)
            if (habit.notes.isNotBlank() && !notesExpanded) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = AppColors.BgSurface.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.7.dp, habit.accentColor.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { notesExpanded = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = habit.accentColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = habit.notes,
                            color = AppColors.Platinum,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Default.ExpandMore,
                            contentDescription = "Expand notes",
                            tint = AppColors.TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(9.dp))

            // Quick Execution Row: Streak, Mini-Win, Notes Toggle, 2-Min Ignite & Pin Top-3
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(color = AppColors.SolarGold.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = "🔥 $streak d",
                            color = AppColors.SolarGold,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                    if (!isFullDone) {
                        Surface(
                            color = if (isMiniDone) AppColors.SolarGold else AppColors.SolarGold.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(0.7.dp, AppColors.SolarGold.copy(alpha = 0.55f)),
                            modifier = Modifier.studioBounceClick {
                                sparkTrigger += 1
                                onMiniWin()
                            }
                        ) {
                            Text(
                                text = if (isMiniDone) "⚡ Mini ✓" else "⚡ Mini",
                                color = if (isMiniDone) Color.Black else AppColors.SolarGold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Surface(
                        color = if (notesExpanded) habit.accentColor.copy(alpha = 0.24f) else AppColors.BgCardElevated,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            width = 0.7.dp,
                            color = if (notesExpanded || hasNotesOrPhoto) habit.accentColor.copy(alpha = 0.5f) else AppColors.BorderSubtle
                        ),
                        modifier = Modifier.studioBounceClick {
                            if (!hasNotesOrPhoto && !notesExpanded) {
                                notesExpanded = true
                                editingNotesInline = true
                            } else {
                                notesExpanded = !notesExpanded
                            }
                        }
                    ) {
                        Text(
                            text = when {
                                habit.photoUri.isNotBlank() && habit.notes.isNotBlank() -> "📝🖼️"
                                habit.photoUri.isNotBlank() -> "🖼️ Photo"
                                habit.notes.isNotBlank() -> "📝 Note"
                                else -> "+ Note"
                            },
                            color = if (notesExpanded || hasNotesOrPhoto) habit.accentColor else AppColors.TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                    if (habit.type == HabitType.MEASUREMENT || habit.type == HabitType.FOCUS_TIMER) {
                        Surface(color = habit.accentColor.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = "${valueToday.cleanStr()}/${habit.targetValue.cleanStr()} ${habit.unit}",
                                color = habit.accentColor,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SmallToolPillButton(Icons.Default.RocketLaunch, AppColors.CyberCyan, onIgnite)
                    SmallToolPillButton(
                        icon = Icons.Default.PushPin,
                        tint = if (isPinnedTopThree) AppColors.SolarGold else AppColors.TextMuted,
                        onClick = onTogglePinTopThree
                    )
                    if (habit.type == HabitType.FOCUS_TIMER || habit.type == HabitType.MEASUREMENT) {
                        SmallToolPillButton(Icons.Default.Timer, AppColors.MintGlow, onLaunchFocus)
                        SmallToolPillButton(Icons.Default.Remove, AppColors.TextSecondary, onDecrement)
                        SmallToolPillButton(Icons.Default.MoreVert, habit.accentColor, onOpenCustomValue)
                    }
                    SmallToolPillButton(Icons.Default.Edit, AppColors.TextSecondary, onEdit)
                    SmallToolPillButton(Icons.Default.Delete, AppColors.TextMuted, onDelete)
                }
            }

            // Expandable Full Habit Playbook Drawer (Complete Notes + Vision Photo + Quick Inline Edit)
            AnimatedVisibility(
                visible = notesExpanded,
                enter = expandVertically(tween(240)) + fadeIn(tween(240)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(AppColors.BgSurface)
                        .border(0.9.dp, habit.accentColor.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "📝 HABIT NOTES & VISION",
                            color = habit.accentColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                color = habit.accentColor.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.clickable {
                                    if (editingNotesInline) {
                                        onSaveQuickNotes(notesDraft)
                                        editingNotesInline = false
                                    } else {
                                        notesDraft = habit.notes
                                        editingNotesInline = true
                                    }
                                }
                            ) {
                                Text(
                                    text = if (editingNotesInline) "Save ✓" else "Quick Edit",
                                    color = habit.accentColor,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ExpandLess,
                                contentDescription = "Collapse",
                                tint = AppColors.TextSecondary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable {
                                        editingNotesInline = false
                                        notesExpanded = false
                                    }
                            )
                        }
                    }

                    if (habit.photoUri.isNotBlank()) {
                        AsyncImage(
                            model = Uri.parse(habit.photoUri),
                            contentDescription = "Habit Vision Photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(136.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(0.8.dp, habit.accentColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        )
                    }

                    if (editingNotesInline) {
                        OutlinedTextField(
                            value = notesDraft,
                            onValueChange = { notesDraft = it },
                            placeholder = { Text("Write workout sets, study checklist, or motivation notes...") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { editingNotesInline = false }) {
                                Text("Cancel", fontSize = 12.sp)
                            }
                            Spacer(Modifier.width(6.dp))
                            Button(
                                onClick = {
                                    onSaveQuickNotes(notesDraft)
                                    editingNotesInline = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = habit.accentColor),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text("Save Note", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    } else if (habit.notes.isNotBlank()) {
                        Text(
                            text = habit.notes,
                            color = AppColors.TextPrimary,
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp
                        )
                    } else {
                        Text(
                            text = "No notes saved yet. Tap 'Quick Edit' to jot down your checklist or routine.",
                            color = AppColors.TextMuted,
                            fontSize = 12.sp
                        )
                    }

                    if (habit.reminderTime.isNotBlank()) {
                        Text(
                            text = "🔔 Daily Alarm: ${habit.reminderTime}${if (habit.customSoundUri.isNotBlank()) " • 🎵 Custom Loud Sound" else ""}",
                            color = AppColors.CyberCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (habit.type == HabitType.MEASUREMENT || habit.type == HabitType.FOCUS_TIMER) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    color = habit.accentColor,
                    trackColor = AppColors.BgCardElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }

            Spacer(Modifier.height(12.dp))

            when (viewMode) {
                HabitViewMode.HEATMAP_GRID -> GpuSixteenWeekHeatmapCanvas(habit)
                else -> StudioSevenDayInteractiveStrip(habit, onToggleAnyDate)
            }
        }
    }
}

@Composable
fun StudioSevenDayInteractiveStrip(
    habit: Habit,
    onToggleDate: (LocalDate) -> Unit
) {
    val today = remember { LocalDate.now() }
    val days = remember(today) { (6 downTo 0).map { today.minusDays(it.toLong()) } }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        days.forEach { d ->
            val fullDone = habit.isFullCompletedOn(d)
            val miniDone = habit.isMiniWinOn(d)
            val raw = habit.valueOn(d)
            val isToday = d == today

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).take(2),
                    color = if (isToday) AppColors.TextPrimary else AppColors.TextMuted,
                    fontSize = 10.sp
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            when {
                                fullDone -> habit.accentColor
                                miniDone -> AppColors.SolarGold.copy(alpha = 0.72f)
                                raw > 0f -> habit.accentColor.copy(alpha = 0.35f)
                                else -> AppColors.BgCardElevated
                            }
                        )
                        .border(
                            width = if (isToday) 1.4.dp else 0.8.dp,
                            color = if (isToday) Color.White else AppColors.BorderSubtle,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onToggleDate(d) },
                    contentAlignment = Alignment.Center
                ) {
                    if (habit.type == HabitType.MEASUREMENT || habit.type == HabitType.FOCUS_TIMER) {
                        if (raw > 0f) {
                            Text(
                                text = raw.cleanStr(),
                                color = if (fullDone) Color.Black else AppColors.TextPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else if (miniDone) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = Color.Black, modifier = Modifier.size(15.dp))
                        }
                    } else if (fullDone) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(15.dp))
                    } else if (miniDone) {
                        Icon(Icons.Default.Bolt, contentDescription = null, tint = Color.Black, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
    }
}

// ============================================================================
// TAB 1: GOAL ACHIEVEMENT & DAILY WORK MONITOR (With Cinematic Vision Photos)
// ============================================================================
@Composable
fun StudioGoalsAchievementSection(vm: HabitTrackerViewModel) {
    val context = LocalContext.current
    var showCreateGoal by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<GoalItem?>(null) }
    var loggingWorkForGoal by remember { mutableStateOf<GoalItem?>(null) }

    val today = remember { LocalDate.now() }
    val activeGoalsCount = vm.goals.count { !it.isCompleted }
    val completedGoalsCount = vm.goals.count { it.isCompleted }
    val workedTodayCount = vm.goals.count { it.workedToday(today) }
    val totalMinutesAllGoals = vm.goals.sumOf { it.totalMinutesInvested() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "goals_header_card") {
            StaggeredEntrance(index = 0) {
                StudioGlassCard(
                    cornerRadius = 24.dp,
                    accentColor = AppColors.CyberCyan,
                    accentAlpha = 0.55f,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "GOAL ACHIEVEMENT STUDIO",
                                    color = AppColors.CyberCyan,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.sp
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = "Deadlines, Vision & Daily Work",
                                    color = AppColors.TextPrimary,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Button(
                                onClick = {
                                    editingGoal = null
                                    showCreateGoal = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AppColors.MintGlow),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("New Goal", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StudioMetricPill(Modifier.weight(1f), "Active", "$activeGoalsCount", AppColors.CyberCyan)
                            StudioMetricPill(Modifier.weight(1f), "Worked Today", "$workedTodayCount/${vm.goals.size}", AppColors.MintGlow)
                            StudioMetricPill(
                                Modifier.weight(1f),
                                "Invested",
                                "${totalMinutesAllGoals / 60}h ${totalMinutesAllGoals % 60}m",
                                AppColors.SolarGold
                            )
                        }

                        if (completedGoalsCount > 0) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "🏆 $completedGoalsCount major goal(s) achieved",
                                color = AppColors.MintGlow,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        if (vm.goals.isEmpty()) {
            item(key = "empty_goals") {
                StudioGlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("🎯", fontSize = 38.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Set Your First Measurable Goal",
                            color = AppColors.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Add a deadline, vision photo, and log daily progress step by step.",
                            color = AppColors.TextSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { showCreateGoal = true },
                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.CyberCyan)
                        ) {
                            Text("Create Goal", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        itemsIndexed(vm.goals, key = { _, g -> g.id }) { idx, goal ->
            StaggeredEntrance(index = (idx + 1).coerceAtMost(6)) {
                StudioGoalCard(
                    goal = goal,
                    today = today,
                    onLogWork = { loggingWorkForGoal = goal },
                    onEdit = {
                        editingGoal = goal
                        showCreateGoal = true
                    },
                    onDelete = { vm.deleteGoal(context, goal.id) },
                    onDeleteWorkLog = { logId -> vm.deleteGoalWorkLog(context, goal.id, logId) }
                )
            }
        }

        item { Spacer(Modifier.height(28.dp)) }
    }

    if (showCreateGoal) {
        StudioCreateOrEditGoalDialog(
            goalToEdit = editingGoal,
            onDismiss = {
                showCreateGoal = false
                editingGoal = null
            },
            onSave = { id, title, emoji, cat, desc, photoUri, deadlineIso, target, unit, colorHex ->
                vm.saveOrUpdateGoal(context, id, title, emoji, cat, desc, photoUri, deadlineIso, target, unit, colorHex)
                showCreateGoal = false
                editingGoal = null
            }
        )
    }

    loggingWorkForGoal?.let { goal ->
        LogDailyGoalWorkDialog(
            goal = goal,
            onDismiss = { loggingWorkForGoal = null },
            onSave = { summary, delta, mins, date ->
                vm.logDailyGoalWork(context, goal.id, summary, delta, mins, date)
                loggingWorkForGoal = null
            }
        )
    }
}

@Composable
fun StudioGoalCard(
    goal: GoalItem,
    today: LocalDate,
    onLogWork: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDeleteWorkLog: (String) -> Unit
) {
    var expandedLogs by remember { mutableStateOf(false) }
    val daysLeft = goal.daysRemaining(today)
    val pace = goal.requiredDailyPace(today)
    val workedToday = goal.workedToday(today)
    val animatedProg by animateFloatAsState(
        targetValue = goal.progressFraction,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "goalProg"
    )

    val deadlineBadgeText = when {
        goal.isCompleted -> "ACHIEVED ✓"
        daysLeft < 0 -> "OVERDUE (${-daysLeft}d)"
        daysLeft == 0L -> "DUE TODAY"
        else -> "${daysLeft}d LEFT"
    }
    val deadlineBadgeColor = when {
        goal.isCompleted -> AppColors.MintGlow
        daysLeft <= 3 -> AppColors.CrimsonRose
        daysLeft <= 10 -> AppColors.SolarGold
        else -> goal.accentColor
    }

    StudioGlassCard(
        cornerRadius = 24.dp,
        accentColor = if (goal.isCompleted) AppColors.MintGlow else goal.accentColor,
        accentAlpha = if (goal.isCompleted) 0.7f else 0.45f,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (goal.photoUri.isNotBlank()) {
                AsyncImage(
                    model = Uri.parse(goal.photoUri),
                    contentDescription = "Goal Vision Banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(0.8.dp, goal.accentColor.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                )
                Spacer(Modifier.height(12.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onEdit() }
                        .padding(end = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(goal.accentColor.copy(alpha = 0.16f))
                            .border(1.dp, goal.accentColor.copy(alpha = 0.4f), RoundedCornerShape(15.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(goal.emoji, fontSize = 22.sp)
                    }

                    Spacer(Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = goal.title,
                            color = AppColors.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(3.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(color = deadlineBadgeColor.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = deadlineBadgeText,
                                    color = deadlineBadgeColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text("Due ${goal.deadlineIso}", color = AppColors.TextSecondary, fontSize = 11.sp)
                        }
                    }
                }

                Box(modifier = Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 4.5.dp.toPx()
                        drawCircle(color = AppColors.BgCardElevated, style = Stroke(stroke))
                        drawArc(
                            color = if (goal.isCompleted) AppColors.MintGlow else goal.accentColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProg,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "${goal.progressPercent}%",
                        color = AppColors.TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                }
            }

            if (goal.description.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(goal.description, color = AppColors.TextSecondary, fontSize = 12.sp, lineHeight = 17.sp)
            }

            Spacer(Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { animatedProg },
                color = if (goal.isCompleted) AppColors.MintGlow else goal.accentColor,
                trackColor = AppColors.BgCardElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${goal.currentValue.cleanStr()} / ${goal.targetValue.cleanStr()} ${goal.unit}",
                    color = goal.accentColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                Text(
                    text = if (goal.isCompleted) "Target Reached!" else "Daily pace: ${pace.cleanStr()} ${goal.unit}/day",
                    color = AppColors.TextSecondary,
                    fontSize = 11.sp
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onLogWork,
                    colors = ButtonDefaults.buttonColors(containerColor = goal.accentColor),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (workedToday) "Log More Work ✓" else "Log Today's Work",
                        color = Color.Black,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = AppColors.BgCardElevated,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.clickable { expandedLogs = !expandedLogs }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Logs (${goal.dailyLogs.size})",
                                color = AppColors.Platinum,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                imageVector = if (expandedLogs) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = AppColors.TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    SmallToolPillButton(Icons.Default.Edit, AppColors.TextSecondary, onEdit)
                    SmallToolPillButton(Icons.Default.Delete, AppColors.TextMuted, onDelete)
                }
            }

            AnimatedVisibility(
                visible = expandedLogs,
                enter = expandVertically(tween(220)) + fadeIn(tween(220)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(150))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(AppColors.BgSurface)
                        .border(0.8.dp, AppColors.BorderSubtle, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "DAILY WORK LOGS (${goal.totalMinutesInvested()} mins total)",
                        color = AppColors.TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (goal.dailyLogs.isEmpty()) {
                        Text(
                            text = "No daily work logged yet. Tap 'Log Today's Work' to start.",
                            color = AppColors.TextMuted,
                            fontSize = 12.sp
                        )
                    } else {
                        goal.dailyLogs.take(10).forEach { wl ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = wl.workSummary,
                                        color = AppColors.TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${wl.date} • +${wl.progressDelta.cleanStr()} ${goal.unit} • ${wl.minutesSpent}m",
                                        color = goal.accentColor,
                                        fontSize = 11.sp
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteWorkLog(wl.id) },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove Log",
                                        tint = AppColors.TextMuted,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// TAB 2: MISSION MATRIX (2-Min Ignition, Tiny Step, Custom Loud Alarm & Top-3)
// ============================================================================
@Composable
fun StudioTodoMatrixSection(
    vm: HabitTrackerViewModel,
    onLaunchTaskTimer: (TodoTask) -> Unit
) {
    val context = LocalContext.current
    var selectedPriority by remember { mutableStateOf<TodoPriority?>(null) }
    var showAddTodo by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TodoTask?>(null) }

    val filteredTodos = remember(vm.todos.toList(), selectedPriority) {
        val base = if (selectedPriority == null) {
            vm.todos
        } else {
            vm.todos.filter { it.priority == selectedPriority }
        }
        base.sortedWith(compareBy<TodoTask> { it.isCompleted }.thenBy { it.priority.ordinal })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Mission Matrix",
                    color = AppColors.TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Tap 🚀 on any resisted task to launch a 2-Min Ignition",
                    color = AppColors.CyberCyan,
                    fontSize = 11.sp
                )
            }
            Button(
                onClick = {
                    editingTask = null
                    showAddTodo = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.MintGlow),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = Color.Black)
                Spacer(Modifier.width(4.dp))
                Text("New Task", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedPriority == null,
                        onClick = { selectedPriority = null },
                        label = { Text("All") }
                    )
                }
                items(TodoPriority.entries) { prio ->
                    FilterChip(
                        selected = selectedPriority == prio,
                        onClick = { selectedPriority = prio },
                        label = { Text(prio.shortTag) }
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            OutlinedButton(
                onClick = { vm.checkAndAutoRenewDailyTasks(context, forceRenewForTesting = true) },
                border = BorderStroke(1.dp, AppColors.CyberCyan),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = AppColors.CyberCyan, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Renew Daily", color = AppColors.CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 10.dp)
        ) {
            itemsIndexed(filteredTodos, key = { _, t -> t.id }) { idx, task ->
                val isPinned = vm.isPinnedTopThree(task.id, isHabit = false)
                StaggeredEntrance(index = idx.coerceAtMost(6)) {
                    StudioTodoCard(
                        task = task,
                        isPinnedTopThree = isPinned,
                        onToggleMain = { vm.toggleTodo(context, task) },
                        onToggleSubTask = { subId -> vm.toggleSubTask(context, task, subId) },
                        onIgnite = {
                            vm.startIgnitionSprint(
                                context = context,
                                targetId = task.id,
                                isHabit = false,
                                title = task.title,
                                tinyStepHint = task.nextTinyStep
                            )
                        },
                        onTogglePinTopThree = { vm.toggleTopThreePin(context, task.id, isHabit = false) },
                        onStartFocus = { onLaunchTaskTimer(task) },
                        onEdit = {
                            editingTask = task
                            showAddTodo = true
                        },
                        onDelete = { vm.deleteTodoTask(context, task.id) }
                    )
                }
            }
        }
    }

    if (showAddTodo) {
        StudioAddOrEditTodoDialog(
            taskToEdit = editingTask,
            onDismiss = {
                CelebrationSoundEngine.stopActiveCustomSound()
                showAddTodo = false
                editingTask = null
            },
            onSave = { id, title, tinyStep, cat, prio, remTime, mins, subs, rec, customSound ->
                CelebrationSoundEngine.stopActiveCustomSound()
                vm.saveOrUpdateTodoTask(
                    context = context,
                    existingId = id,
                    title = title,
                    nextTinyStep = tinyStep,
                    category = cat,
                    priority = prio,
                    reminderTime = remTime,
                    estimatedMinutes = mins,
                    subTaskTitles = subs,
                    isRecurring = rec,
                    customSoundUri = customSound
                )
                showAddTodo = false
                editingTask = null
            }
        )
    }
}

@Composable
fun StudioTodoCard(
    task: TodoTask,
    isPinnedTopThree: Boolean,
    onToggleMain: () -> Unit,
    onToggleSubTask: (String) -> Unit,
    onIgnite: () -> Unit,
    onTogglePinTopThree: () -> Unit,
    onStartFocus: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val prioColor = Color(task.priority.colorHex)
    var sparkTrigger by remember { mutableIntStateOf(0) }

    StudioGlassCard(
        cornerRadius = 22.dp,
        accentColor = if (task.isCompleted) AppColors.BorderSubtle else prioColor,
        accentAlpha = if (task.isCompleted) 0.3f else 0.5f,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onEdit() }
            ) {
                Box(
                    modifier = Modifier.size(38.dp),
                    contentAlignment = Alignment.Center
                ) {
                    MicroSparkBurst(
                        triggerCount = sparkTrigger,
                        accentColor = AppColors.MintGlow,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(if (task.isCompleted) AppColors.MintGlow else Color.Transparent)
                            .border(2.dp, if (task.isCompleted) AppColors.MintGlow else prioColor, CircleShape)
                            .studioBounceClick {
                                if (!task.isCompleted) sparkTrigger += 1
                                onToggleMain()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (task.isCompleted) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Spacer(Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.title,
                        color = if (task.isCompleted) AppColors.TextMuted else AppColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    )
                    if (task.nextTinyStep.isNotBlank() && !task.isCompleted) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "🚀 First step: ${task.nextTinyStep}",
                            color = AppColors.CyberCyan,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(color = prioColor.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = task.priority.shortTag,
                            color = prioColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (task.isRecurring) {
                        Surface(color = AppColors.MintGlow.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = "🔄 Daily • ${task.renewalStreak}d",
                                color = AppColors.MintGlow,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (task.reminderTime.isNotBlank()) {
                        Text(
                            text = "🔔 ${task.reminderTime}${if (task.customSoundUri.isNotBlank()) " 🎵" else ""}",
                            color = AppColors.CyberCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (!task.isCompleted) {
                        SmallToolPillButton(Icons.Default.RocketLaunch, AppColors.CyberCyan, onIgnite)
                    }
                    SmallToolPillButton(
                        icon = Icons.Default.PushPin,
                        tint = if (isPinnedTopThree) AppColors.SolarGold else AppColors.TextMuted,
                        onClick = onTogglePinTopThree
                    )
                    SmallToolPillButton(Icons.Default.PlayArrow, AppColors.MintGlow, onStartFocus)
                    SmallToolPillButton(Icons.Default.Edit, AppColors.TextSecondary, onEdit)
                    SmallToolPillButton(Icons.Default.Close, AppColors.TextMuted, onDelete)
                }
            }

            if (task.subTasks.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppColors.BgCardElevated)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    task.subTasks.forEach { sub ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleSubTask(sub.id) }
                        ) {
                            Icon(
                                imageVector = if (sub.isDone) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                contentDescription = null,
                                tint = if (sub.isDone) AppColors.MintGlow else AppColors.TextSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = sub.title,
                                color = if (sub.isDone) AppColors.TextMuted else AppColors.TextPrimary,
                                fontSize = 13.sp,
                                textDecoration = if (sub.isDone) TextDecoration.LineThrough else TextDecoration.None
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// TAB 3: EXECUTION COCKPIT (Autopilot + Habit Notes, 2-Min Ignition, Top-3, Rescue)
// ============================================================================
@Composable
fun StudioExecutionCockpitSection(vm: HabitTrackerViewModel) {
    val context = LocalContext.current
    val recommended = vm.cachedRecommendedAction.value
    val topThreeSlots = vm.cachedTopThreeSlots.value
    val rescuableHabits = vm.cachedRescuableHabits.value
    val topBlocker = vm.cachedTopBlocker.value
    val countdownLabel = rememberMidnightCountdownLabel()

    val recommendedHabitNotes = remember(recommended, vm.habits.toList()) {
        if (recommended != null && recommended.isHabit) {
            vm.habits.find { it.id == recommended.id }?.notes.orEmpty()
        } else {
            ""
        }
    }

    var showTopThreePicker by remember { mutableStateOf(false) }
    var showObstacleDialog by remember { mutableStateOf(false) }
    var obstacleTargetTitle by remember { mutableStateOf("") }
    var showAddRuleDialog by remember { mutableStateOf(false) }

    val topThreeDoneCount = topThreeSlots.count { it.isDone }
    val topThreeProgress by animateFloatAsState(
        targetValue = if (topThreeSlots.isEmpty()) 0f else topThreeDoneCount.toFloat() / 3f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "top3Prog"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. AUTOPILOT "DO THIS RIGHT NOW" CARD
        item(key = "autopilot_card") {
            StaggeredEntrance(index = 0) {
                val accent = recommended?.let { Color(it.accentHex) } ?: AppColors.MintGlow
                StudioGlassCard(
                    cornerRadius = 28.dp,
                    accentColor = accent,
                    accentAlpha = 0.72f,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = accent.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(0.8.dp, accent.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = recommended?.reasonBadge ?: "ALL CLEAR ✓",
                                    color = accent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = "⏳ $countdownLabel",
                                color = AppColors.SolarGold,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        if (recommended != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ExecutionIgnitionOrbCanvas(
                                    progress = if (topThreeSlots.isEmpty()) 0.35f else (topThreeProgress.coerceAtLeast(0.18f)),
                                    accentColor = accent,
                                    isRunning = false,
                                    modifier = Modifier.size(84.dp)
                                )

                                Spacer(Modifier.width(14.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${recommended.emoji} ${recommended.title}",
                                        color = AppColors.TextPrimary,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = recommended.subtitle,
                                        color = AppColors.TextSecondary,
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp
                                    )
                                }
                            }

                            if (recommendedHabitNotes.isNotBlank()) {
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    color = AppColors.BgSurface,
                                    shape = RoundedCornerShape(13.dp),
                                    border = BorderStroke(0.7.dp, accent.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(11.dp)) {
                                        Text(
                                            text = "📝 HABIT NOTES",
                                            color = accent,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = recommendedHabitNotes,
                                            color = AppColors.Platinum,
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            Button(
                                onClick = {
                                    vm.startIgnitionSprint(
                                        context = context,
                                        targetId = recommended.id,
                                        isHabit = recommended.isHabit,
                                        title = recommended.title,
                                        tinyStepHint = recommended.miniVersion.ifBlank {
                                            recommendedHabitNotes.lines().firstOrNull().orEmpty()
                                        }
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = accent),
                                shape = RoundedCornerShape(15.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Default.RocketLaunch, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "START 2-MINUTE IGNITION",
                                    color = Color.Black,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    letterSpacing = 0.5.sp
                                )
                            }

                            Spacer(Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (recommended.isHabit) {
                                            vm.habits.find { it.id == recommended.id }?.let {
                                                vm.toggleOrStepHabit(context, it, LocalDate.now())
                                            }
                                        } else {
                                            vm.todos.find { it.id == recommended.id }?.let {
                                                vm.toggleTodo(context, it)
                                            }
                                        }
                                    },
                                    border = BorderStroke(1.dp, AppColors.MintGlow),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(vertical = 8.dp)
                                ) {
                                    Text("✓ Done Now", color = AppColors.MintGlow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }

                                if (recommended.isHabit) {
                                    OutlinedButton(
                                        onClick = {
                                            vm.habits.find { it.id == recommended.id }?.let {
                                                vm.completeHabitMiniWin(context, it, LocalDate.now())
                                            }
                                        },
                                        border = BorderStroke(1.dp, AppColors.SolarGold),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(vertical = 8.dp)
                                    ) {
                                        Text("⚡ Mini-Win", color = AppColors.SolarGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        obstacleTargetTitle = recommended.title
                                        showObstacleDialog = true
                                    },
                                    border = BorderStroke(1.dp, AppColors.CrimsonRose.copy(alpha = 0.7f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(0.85f),
                                    contentPadding = PaddingValues(vertical = 8.dp)
                                ) {
                                    Text("Stuck?", color = AppColors.CrimsonRose, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("👑", fontSize = 40.sp)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Peak Execution — Everything Done!",
                                    color = AppColors.MintGlow,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 17.sp
                                )
                                Text(
                                    text = "Every habit and priority mission is complete for today.",
                                    color = AppColors.TextSecondary,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. STREAK RESCUE ALERT BANNER
        if (rescuableHabits.isNotEmpty()) {
            item(key = "streak_rescue_banner") {
                StudioGlassCard(
                    cornerRadius = 22.dp,
                    accentColor = AppColors.SolarGold,
                    accentAlpha = 0.85f,
                    modifier = Modifier.fillMaxWidth()
                ) {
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
                                text = "🛡️ STREAK RESCUE AVAILABLE",
                                color = AppColors.SolarGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${vm.streakShields.intValue} Shield(s) Ready",
                                color = AppColors.MintGlow,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        rescuableHabits.forEach { habit ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${habit.emoji} ${habit.title}",
                                        color = AppColors.TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "Missed yesterday — rescue now before streak resets",
                                        color = AppColors.TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                                Button(
                                    onClick = { vm.rescueHabitStreak(context, habit) },
                                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.SolarGold),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Rescue", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. TODAY'S TOP 3 NON-NEGOTIABLES CONTRACT
        item(key = "top_three_contract") {
            StaggeredEntrance(index = 1) {
                StudioGlassCard(
                    cornerRadius = 24.dp,
                    accentColor = if (topThreeDoneCount == 3 && topThreeSlots.size == 3) AppColors.MintGlow else AppColors.CyberCyan,
                    accentAlpha = 0.55f,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "📌 TODAY'S TOP 3 NON-NEGOTIABLES",
                                    color = AppColors.SolarGold,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = "Win these 3 & today is a victory ($topThreeDoneCount/3)",
                                    color = AppColors.TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SmallToolPillButton(
                                    icon = Icons.Default.AutoFixHigh,
                                    tint = AppColors.CyberCyan,
                                    onClick = { vm.autoFillTopThree(context) }
                                )
                                SmallToolPillButton(
                                    icon = Icons.Default.Edit,
                                    tint = AppColors.SolarGold,
                                    onClick = { showTopThreePicker = true }
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { topThreeProgress },
                            color = if (topThreeDoneCount == 3) AppColors.MintGlow else AppColors.SolarGold,
                            trackColor = AppColors.BgCardElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )

                        if (topThreeSlots.isEmpty()) {
                            OutlinedButton(
                                onClick = { vm.autoFillTopThree(context) },
                                border = BorderStroke(1.dp, AppColors.SolarGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Auto-Pick My Top 3 for Today", color = AppColors.SolarGold, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            topThreeSlots.forEach { slot ->
                                val slotAccent = Color(slot.accentHex)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(AppColors.BgSurface)
                                        .border(
                                            width = 0.8.dp,
                                            color = if (slot.isDone) AppColors.MintGlow.copy(alpha = 0.5f) else AppColors.BorderSubtle,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                if (slot.isHabit) {
                                                    vm.habits.find { it.id == slot.id }?.let {
                                                        vm.toggleOrStepHabit(context, it, LocalDate.now())
                                                    }
                                                } else {
                                                    vm.todos.find { it.id == slot.id }?.let {
                                                        vm.toggleTodo(context, it)
                                                    }
                                                }
                                            }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(if (slot.isDone) AppColors.MintGlow else Color.Transparent)
                                                .border(2.dp, if (slot.isDone) AppColors.MintGlow else slotAccent, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (slot.isDone) {
                                                Icon(Icons.Default.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
                                            }
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = "${slot.emoji} ${slot.title}",
                                            color = if (slot.isDone) AppColors.TextMuted else AppColors.TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            textDecoration = if (slot.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    if (!slot.isDone) {
                                        SmallToolPillButton(
                                            icon = Icons.Default.RocketLaunch,
                                            tint = AppColors.CyberCyan,
                                            onClick = {
                                                val hint = if (slot.isHabit) {
                                                    vm.habits.find { it.id == slot.id }?.miniVersion.orEmpty()
                                                } else {
                                                    vm.todos.find { it.id == slot.id }?.nextTinyStep.orEmpty()
                                                }
                                                vm.startIgnitionSprint(context, slot.id, slot.isHabit, slot.title, hint)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. EXECUTION ENGINE TELEMETRY
        item(key = "execution_metrics") {
            StaggeredEntrance(index = 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioMetricPill(Modifier.weight(1f), "🚀 Ignitions", "${vm.ignitionCompletionsTotal.intValue}", AppColors.CyberCyan)
                    StudioMetricPill(Modifier.weight(1f), "🏆 Top-3 Wins", "${vm.perfectTopThreeDays.intValue}", AppColors.SolarGold)
                    StudioMetricPill(Modifier.weight(1f), "🛡️ Shields", "${vm.streakShields.intValue}", AppColors.MintGlow)
                }
            }
        }

        // 5. OBSTACLE DIAGNOSTIC & BLOCKER COACH
        item(key = "obstacle_coach") {
            StaggeredEntrance(index = 3) {
                val blockerColor = topBlocker?.first?.let { Color(it.colorHex) } ?: AppColors.ElectricViolet
                StudioGlassCard(
                    cornerRadius = 22.dp,
                    accentColor = blockerColor,
                    accentAlpha = 0.55f,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.PsychologyAlt, contentDescription = null, tint = blockerColor, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "OBSTACLE DIAGNOSTIC",
                                    color = blockerColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    obstacleTargetTitle = recommended?.title ?: "Daily Execution"
                                    showObstacleDialog = true
                                },
                                border = BorderStroke(1.dp, blockerColor),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("Log Blocker", color = blockerColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (topBlocker != null) {
                            val (obs, count) = topBlocker
                            Text(
                                text = "Top Blocker: ${obs.emoji} ${obs.label} (${count}x logged)",
                                color = AppColors.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "💡 Fix: ${obs.counterStrategy}",
                                color = AppColors.Platinum,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        } else {
                            Text(
                                text = "When you skip or stall on a habit, tap 'Log Blocker' so the app pinpoints what's holding you back and shows the exact counter-move.",
                                color = AppColors.TextSecondary,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }
            }
        }

        // 6. PERSONAL IF-THEN IMPLEMENTATION PLAYBOOK
        item(key = "if_then_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "🧭 If-Then Action Playbook",
                    color = AppColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                OutlinedButton(
                    onClick = { showAddRuleDialog = true },
                    border = BorderStroke(1.dp, AppColors.MintGlow),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = AppColors.MintGlow, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Rule", color = AppColors.MintGlow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        items(vm.ifThenRules, key = { it.id }) { rule ->
            StudioGlassCard(
                cornerRadius = 18.dp,
                accentColor = AppColors.MintGlow,
                accentAlpha = 0.35f,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "IF: ${rule.ifTrigger}",
                        color = AppColors.SolarGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "THEN: ${rule.thenAction}",
                        color = AppColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = AppColors.MintGlow.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.studioBounceClick { vm.triggerIfThenRule(context, rule.id) }
                        ) {
                            Text(
                                text = "✓ Followed This (+15 XP) • ${rule.timesTriggered}x",
                                color = AppColors.MintGlow,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        SmallToolPillButton(
                            icon = Icons.Default.Delete,
                            tint = AppColors.TextMuted,
                            onClick = { vm.deleteIfThenRule(context, rule.id) }
                        )
                    }
                }
            }
        }

        // 7. STUDIO EXECUTION TROPHIES
        item(key = "trophy_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = AppColors.SolarGold, modifier = Modifier.size(18.dp))
                    Text("Execution Milestones", color = AppColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                Text(
                    text = "${vm.unlockedTrophyIds.size}/${TrophyBadge.entries.size} Earned",
                    color = AppColors.MintGlow,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        val trophyRows = TrophyBadge.entries.chunked(2)
        itemsIndexed(trophyRows, key = { idx, _ -> "trophy_row_$idx" }) { _, pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { badge ->
                    TrophyBadgeCard(
                        badge = badge,
                        unlocked = vm.unlockedTrophyIds.contains(badge.id),
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        item { Spacer(Modifier.height(28.dp)) }
    }

    if (showTopThreePicker) {
        TopThreePickerDialog(
            vm = vm,
            onDismiss = { showTopThreePicker = false }
        )
    }

    if (showObstacleDialog) {
        LogObstacleFrictionDialog(
            defaultItemTitle = obstacleTargetTitle,
            onDismiss = { showObstacleDialog = false },
            onSave = { title, obstacle, note ->
                vm.logObstacleFriction(context, title, obstacle, note)
                showObstacleDialog = false
            }
        )
    }

    if (showAddRuleDialog) {
        AddIfThenRuleDialog(
            onDismiss = { showAddRuleDialog = false },
            onSave = { ifTrigger, thenAction ->
                vm.addIfThenRule(context, ifTrigger, thenAction)
                showAddRuleDialog = false
            }
        )
    }
}

@Composable
fun TrophyBadgeCard(
    badge: TrophyBadge,
    unlocked: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = Color(badge.accentHex)

    StudioGlassCard(
        cornerRadius = 20.dp,
        accentColor = if (unlocked) accent else AppColors.BorderSubtle,
        accentAlpha = if (unlocked) 0.7f else 0.25f,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(if (unlocked) accent.copy(alpha = 0.20f) else AppColors.BgSurface)
                    .border(
                        width = 1.dp,
                        color = if (unlocked) accent else AppColors.BorderSubtle,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (unlocked) {
                    Text(badge.emoji, fontSize = 22.sp)
                } else {
                    Icon(Icons.Default.Lock, contentDescription = "Locked", tint = AppColors.TextMuted, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = badge.title,
                color = if (unlocked) AppColors.TextPrimary else AppColors.TextSecondary,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = badge.description,
                color = AppColors.TextMuted,
                fontSize = 10.sp,
                lineHeight = 14.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (unlocked) "EARNED ✓" else "LOCKED",
                color = if (unlocked) accent else AppColors.TextMuted,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp
            )
        }
    }
}

@Composable
fun StudioMetricPill(
    modifier: Modifier,
    title: String,
    value: String,
    color: Color
) {
    Surface(
        modifier = modifier,
        color = AppColors.BgCardElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(0.8.dp, color.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, color = AppColors.TextSecondary, fontSize = 10.sp)
            Spacer(Modifier.height(2.dp))
            RollingCounterText(
                text = value,
                color = color,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

// ============================================================================
// TAB 4: SANCTUARY HUB (JOURNAL + SECOND-BRAIN KNOWLEDGE VAULT)
// ============================================================================
@Composable
fun StudioSanctuaryHubSection(vm: HabitTrackerViewModel) {
    var subTab by remember { mutableIntStateOf(0) }
    val theme = vm.readingTheme.value

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.bgColor)
    ) {
        Surface(
            color = theme.cardColor,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(0.8.dp, theme.borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp)
            ) {
                listOf(0 to "📖 Sanctuary Journal", 1 to "🧠 Knowledge Vault").forEach { (idx, label) ->
                    val selected = subTab == idx
                    Surface(
                        color = if (selected) theme.accent else Color.Transparent,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { subTab = idx }
                    ) {
                        Text(
                            text = label,
                            color = if (selected) Color.Black else theme.textSecondary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }

        AnimatedContent(
            targetState = subTab,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
            label = "SanctuarySwitch"
        ) { current ->
            if (current == 0) {
                StudioReflectionJournalSection(vm = vm)
            } else {
                StudioSecondBrainNotebookSection(vm = vm)
            }
        }
    }
}

@Composable
fun StudioReflectionJournalSection(vm: HabitTrackerViewModel) {
    val context = LocalContext.current
    var showWriteJournal by remember { mutableStateOf(false) }
    var editingJournal by remember { mutableStateOf<JournalEntry?>(null) }
    val theme = vm.readingTheme.value
    val fontScale = vm.readingFontScale.floatValue

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Sanctuary Journal",
                    color = theme.textPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif
                )
                Text(
                    text = "Eye-soothing reflections & photo memories",
                    color = theme.textSecondary,
                    fontSize = 12.sp
                )
            }
            Button(
                onClick = {
                    editingJournal = null
                    showWriteJournal = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = theme.accent),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Edit, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Write", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        }

        SanctuaryComfortBar(
            currentTheme = theme,
            fontScale = fontScale,
            onSelectTheme = {
                vm.readingTheme.value = it
                vm.persistStateAsync(context)
            },
            onChangeFontScale = { newScale ->
                vm.readingFontScale.floatValue = newScale.coerceIn(0.85f, 1.35f)
                vm.persistStateAsync(context)
            }
        )

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(vertical = 10.dp)
        ) {
            items(vm.journals, key = { it.id }) { entry ->
                StudioJournalEntryCard(
                    entry = entry,
                    theme = theme,
                    fontScale = fontScale,
                    onEdit = {
                        editingJournal = entry
                        showWriteJournal = true
                    },
                    onDelete = { vm.deleteJournalEntry(context, entry.id) }
                )
            }
        }
    }

    if (showWriteJournal) {
        StudioCreateOrEditJournalDialog(
            entryToEdit = editingJournal,
            onDismiss = {
                showWriteJournal = false
                editingJournal = null
            },
            onSave = { id, title, mood, energy, wins, story, mistakes, actions, photos, tags, push ->
                vm.saveOrUpdateJournalEntry(context, id, title, mood, energy, wins, story, mistakes, actions, photos, tags, push)
                showWriteJournal = false
                editingJournal = null
            }
        )
    }
}

@Composable
fun SanctuaryComfortBar(
    currentTheme: SanctuaryReadingTheme,
    fontScale: Float,
    onSelectTheme: (SanctuaryReadingTheme) -> Unit,
    onChangeFontScale: (Float) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        LazyRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(SanctuaryReadingTheme.entries) { st ->
                val active = currentTheme == st
                Surface(
                    color = if (active) st.accent.copy(alpha = 0.22f) else st.cardColor,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.8.dp, if (active) st.accent else st.borderColor),
                    modifier = Modifier.clickable { onSelectTheme(st) }
                ) {
                    Text(
                        text = st.label,
                        color = if (active) st.accent else st.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(Modifier.width(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(currentTheme.cardColor)
                .border(0.8.dp, currentTheme.borderColor, RoundedCornerShape(10.dp))
        ) {
            Text(
                text = "A-",
                color = currentTheme.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clickable { onChangeFontScale(fontScale - 0.1f) }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            )
            Text(
                text = "A+",
                color = currentTheme.accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clickable { onChangeFontScale(fontScale + 0.1f) }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
fun StudioJournalEntryCard(
    entry: JournalEntry,
    theme: SanctuaryReadingTheme,
    fontScale: Float,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val bodyFontSize = (15f * fontScale).sp
    val bodyLineHeight = (23f * fontScale).sp

    Surface(
        color = theme.cardColor,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(0.8.dp, theme.borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() }
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(entry.moodEmoji, fontSize = 28.sp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = entry.title,
                            color = theme.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            fontFamily = FontFamily.Serif
                        )
                        Text(
                            text = "${entry.date}  •  ⚡ Energy: ${entry.energyScore}/10",
                            color = theme.accent,
                            fontSize = 12.sp
                        )
                    }
                }
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = theme.textSecondary, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = theme.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (entry.photoUris.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(entry.photoUris) { uriStr ->
                        AsyncImage(
                            model = Uri.parse(uriStr),
                            contentDescription = "Memory Photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(140.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, theme.borderColor, RoundedCornerShape(16.dp))
                        )
                    }
                }
            }

            if (entry.gratitudeOrWins.isNotBlank()) {
                Surface(
                    color = theme.accent.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("✨ DAILY WINS & GRATITUDE", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.height(4.dp))
                        Text(entry.gratitudeOrWins, color = theme.textPrimary, fontSize = bodyFontSize, lineHeight = bodyLineHeight, fontFamily = FontFamily.Serif)
                    }
                }
            }

            if (entry.dailyStory.isNotBlank()) {
                Text(entry.dailyStory, color = theme.textPrimary, fontSize = bodyFontSize, lineHeight = bodyLineHeight, fontFamily = FontFamily.Serif)
            }

            if (entry.frictionOrMistakes.isNotBlank()) {
                Surface(
                    color = AppColors.CrimsonRose.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("🔍 REFLECTION ON FRICTION", color = AppColors.CrimsonRose, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.height(4.dp))
                        Text(entry.frictionOrMistakes, color = theme.textPrimary, fontSize = (13.5f * fontScale).sp, lineHeight = (20f * fontScale).sp)
                    }
                }
            }

            if (entry.actionItems.isNotEmpty()) {
                Surface(
                    color = AppColors.MintGlow.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("🎯 ACTIONS TO TAKE", color = AppColors.MintGlow, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.height(4.dp))
                        entry.actionItems.forEach { act ->
                            Text("• $act", color = theme.textPrimary, fontSize = (13.5f * fontScale).sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudioSecondBrainNotebookSection(vm: HabitTrackerViewModel) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var catFilter by remember { mutableStateOf<NoteCategory?>(null) }
    var showCreateNote by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<NotebookEntry?>(null) }
    val theme = vm.readingTheme.value
    val fontScale = vm.readingFontScale.floatValue

    val displayedNotes = remember(vm.notes.toList(), query, catFilter) {
        vm.notes
            .filter { n ->
                val matchesCat = catFilter == null || n.category == catFilter
                val matchesQuery = query.isBlank() ||
                    n.title.contains(query, ignoreCase = true) ||
                    n.authorOrSubtitle.contains(query, ignoreCase = true) ||
                    n.detailedNotes.contains(query, ignoreCase = true)
                matchesCat && matchesQuery
            }
            .sortedByDescending { it.isPinned }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Second-Brain Vault",
                    color = theme.textPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif
                )
                Text("Notes, mental models & active recall", color = theme.textSecondary, fontSize = 12.sp)
            }
            Button(
                onClick = {
                    editingNote = null
                    showCreateNote = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = theme.accent),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("New Note", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        }

        SanctuaryComfortBar(
            currentTheme = theme,
            fontScale = fontScale,
            onSelectTheme = {
                vm.readingTheme.value = it
                vm.persistStateAsync(context)
            },
            onChangeFontScale = { newScale ->
                vm.readingFontScale.floatValue = newScale.coerceIn(0.85f, 1.35f)
                vm.persistStateAsync(context)
            }
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search notes, quotes, or takeaways...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = theme.textSecondary) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 4.dp)
        ) {
            item {
                FilterChip(
                    selected = catFilter == null,
                    onClick = { catFilter = null },
                    label = { Text("All (${vm.notes.size})") }
                )
            }
            items(NoteCategory.entries) { c ->
                FilterChip(
                    selected = catFilter == c,
                    onClick = { catFilter = c },
                    label = { Text(c.label) }
                )
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(vertical = 10.dp)
        ) {
            items(displayedNotes, key = { it.id }) { note ->
                StudioNotebookCard(
                    note = note,
                    theme = theme,
                    fontScale = fontScale,
                    onTogglePin = { vm.togglePinNote(context, note.id) },
                    onEdit = {
                        editingNote = note
                        showCreateNote = true
                    },
                    onDelete = { vm.deleteNotebookEntry(context, note.id) }
                )
            }
        }
    }

    if (showCreateNote) {
        StudioCreateOrEditNoteDialog(
            noteToEdit = editingNote,
            onDismiss = {
                showCreateNote = false
                editingNote = null
            },
            onSave = { entry ->
                vm.saveOrUpdateNotebookEntry(context, editingNote?.id, entry)
                showCreateNote = false
                editingNote = null
            }
        )
    }
}

@Composable
fun StudioNotebookCard(
    note: NotebookEntry,
    theme: SanctuaryReadingTheme,
    fontScale: Float,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = Color(note.coverColorHex)
    var flipped by remember { mutableStateOf(false) }
    val bodyFontSize = (14.5f * fontScale).sp
    val bodyLineHeight = (22f * fontScale).sp

    Surface(
        color = theme.cardColor,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(0.9.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() }
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(6.dp)
                        .height(52.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(accent)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(note.category.label.uppercase(), color = accent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        if (note.category == NoteCategory.BOOK_SUMMARY) {
                            Spacer(Modifier.width(8.dp))
                            Text("• ${note.readingProgress}% Read", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(note.title, color = theme.textPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp, fontFamily = FontFamily.Serif)
                    Text(note.authorOrSubtitle, color = theme.textSecondary, fontSize = 13.sp)
                }

                IconButton(onClick = onTogglePin) {
                    Icon(Icons.Default.PushPin, contentDescription = "Pin", tint = if (note.isPinned) AppColors.SolarGold else theme.textSecondary.copy(alpha = 0.4f))
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = theme.textSecondary, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = theme.textSecondary, modifier = Modifier.size(18.dp))
                }
            }

            if (note.favoriteQuote.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Surface(color = theme.bgColor, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("“${note.favoriteQuote}”", color = theme.accent, fontStyle = FontStyle.Italic, fontFamily = FontFamily.Serif, fontSize = bodyFontSize, lineHeight = bodyLineHeight, modifier = Modifier.padding(14.dp))
                }
            }

            if (note.keyTakeaways.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text("💡 KEY TAKEAWAYS", color = accent, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(4.dp))
                note.keyTakeaways.forEach { bullet ->
                    Text("• $bullet", color = theme.textPrimary, fontSize = bodyFontSize, lineHeight = bodyLineHeight, fontFamily = FontFamily.Serif, modifier = Modifier.padding(vertical = 2.dp))
                }
            }

            if (note.detailedNotes.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(note.detailedNotes, color = theme.textSecondary, fontSize = bodyFontSize, lineHeight = bodyLineHeight, fontFamily = FontFamily.Serif)
            }

            if (note.flashcards.isNotEmpty()) {
                val fc = note.flashcards.first()
                Spacer(Modifier.height(14.dp))
                Surface(
                    color = accent.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.9.dp, accent.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { flipped = !flipped }
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = if (flipped) "🧠 ANSWER (Tap to flip)" else "🧠 ACTIVE RECALL QUESTION (Tap to reveal)",
                            color = accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(if (flipped) fc.answer else fc.question, color = theme.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = bodyFontSize)
                    }
                }
            }
        }
    }
}
