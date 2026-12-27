package com.vibrant.habittracker

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

class HabitTrackerViewModel : ViewModel() {

    // Core Data Collections
    val habits = mutableStateListOf<Habit>()
    val todos = mutableStateListOf<TodoTask>()
    val goals = mutableStateListOf<GoalItem>()
    val journals = mutableStateListOf<JournalEntry>()
    val notes = mutableStateListOf<NotebookEntry>()
    val claimedQuestKeys = mutableStateListOf<String>()
    val unlockedTrophyIds = mutableStateListOf<String>()

    // Execution Engine State
    val topThreeDate = mutableStateOf(LocalDate.now().toString())
    val topThreeKeys = mutableStateListOf<String>()
    val frictionLogs = mutableStateListOf<FrictionLog>()
    val ifThenRules = mutableStateListOf<IfThenRule>()
    val ignitionCompletionsTotal = mutableIntStateOf(0)
    val ignitionCompletionsToday = mutableIntStateOf(0)
    val perfectTopThreeDays = mutableIntStateOf(0)
    val ignitionState = mutableStateOf(IgnitionSessionState())
    private var ignitionJob: Job? = null

    // Studio Environment, Audio, Widget Style & Display Preferences
    val studioEnvironment = mutableStateOf(StudioEnvironment.AUTO_LIVING_SKY)
    val audioPrefs = mutableStateOf(StudioAudioPrefs())
    val selectedTimeOfDay = mutableStateOf(TimeOfDay.ALL)
    val selectedCategory = mutableStateOf("All")
    val habitViewMode = mutableStateOf(HabitViewMode.STUDIO_CARDS)
    val selectedDate = mutableStateOf(LocalDate.now())

    val readingTheme = mutableStateOf(SanctuaryReadingTheme.WARM_SEPIA)
    val readingFontScale = mutableFloatStateOf(1.0f)
    val brainWidgetColorPref = mutableStateOf(BrainWidgetColorPref.AUTO_DYNAMIC)
    val widgetSurfaceStyle = mutableStateOf(WidgetSurfaceStyle.VIVID_STUDIO)
    val ambientSoundMode = mutableStateOf(AmbientSoundMode.OFF)

    // Earned XP, Level & Progression (Zero Shortcuts)
    val userXp = mutableIntStateOf(420)
    val streakShields = mutableIntStateOf(3)
    val customHeroQuote = mutableStateOf<String?>(null)

    val userLevel: Int
        get() = (userXp.intValue.coerceAtLeast(0) / 200) + 1

    val xpProgressInLevel: Float
        get() = ((userXp.intValue.coerceAtLeast(0)) % 200) / 200f

    val userRankTitle: String
        get() = cachedCharacterStats.value.stage.title

    // Cached Computed Snapshots (120fps Scrolling & Low Battery)
    val cachedCharacterStats = mutableStateOf(
        AlphaCharacterStats(
            stage = CharacterStage.STAGE_2_SENTINEL,
            nextStage = CharacterStage.STAGE_3_WARDEN,
            stageProgressFraction = 0.2f,
            level = 3,
            combatPower = 780,
            strength = 50,
            intellect = 55,
            willpower = 55,
            vitality = 50,
            activeStreakBonus = 5,
            comboMultiplier = 1.0f,
            heroSpeechBubble = "“Start with 2 minutes. Motion creates motivation.”",
            nextUpgradeRequirementText = "Next armor tier at 900 XP or 7d streak"
        )
    )

    val cachedBrainSnapshot = mutableStateOf(
        BrainMoodCalculator.buildPreviewSnapshot(
            mood = BrainMoodState.FOCUSED_GOOD,
            colorPref = BrainWidgetColorPref.AUTO_DYNAMIC,
            surfaceStyle = WidgetSurfaceStyle.VIVID_STUDIO
        )
    )

    val cachedRecommendedAction = mutableStateOf<RecommendedAction?>(null)
    val cachedTopThreeSlots = mutableStateOf<List<TopThreeSlot>>(emptyList())
    val cachedRescuableHabits = mutableStateOf<List<Habit>>(emptyList())
    val cachedTopBlocker = mutableStateOf<Pair<ObstacleType, Int>?>(null)
    val cachedTodayScore = mutableIntStateOf(70)
    val cachedDailyWinFraction = mutableFloatStateOf(0f)
    val cachedDailyQuests = mutableStateOf<List<DailyQuestStatus>>(emptyList())
    val notificationHealth = mutableStateOf(
        NotificationHealthStatus(
            notificationsGranted = true,
            exactAlarmsGranted = true,
            batteryUnrestricted = true,
            scheduledRemindersCount = 0
        )
    )
    val storageHealthText = mutableStateOf("Full Media Vault Active")

    // Focus Timer State
    val activeFocusTitle = mutableStateOf("Deep Focus Session")
    val activeFocusHabitId = mutableStateOf<String?>(null)
    val focusRemainingSeconds = mutableLongStateOf(25 * 60L)
    val focusTotalSeconds = mutableLongStateOf(25 * 60L)
    val isFocusTimerRunning = mutableStateOf(false)
    private var timerJob: Job? = null

    // Full-Screen Celebration Overlay State
    val showCelebration = mutableStateOf(false)
    val celebrationTitle = mutableStateOf("")
    val celebrationSubtitle = mutableStateOf("")
    val celebrationXpEarned = mutableIntStateOf(25)

    // Full Media-Bundled (.ZIP) Automated Backup & Snapshot State
    val connectedGoogleEmail = mutableStateOf<String?>(null)
    val lastCloudBackup = mutableStateOf("Auto-saved locally")
    val autoCloudSync = mutableStateOf(true)
    val isSyncingCloud = mutableStateOf(false)
    val linkedAutoBackupUri = mutableStateOf<String?>(null)
    val linkedAutoBackupName = mutableStateOf("Not linked yet")
    val autoSyncStatusText = mutableStateOf("Local Full Media Vault Active")
    val mediaVaultSummary = mutableStateOf("0 Sounds • 0 Photos")
    val localSnapshots = mutableStateListOf<BackupSnapshotInfo>()

    private var persistJob: Job? = null
    private var isInitialized = false

    private val executionCoachLines = listOf(
        "“Don't negotiate with a 45-minute task—just launch a 2-Minute Ignition.”",
        "“On low-energy days, a 2-Minute Mini-Win beats a zero day every time.”",
        "“Win your Top 3 Non-Negotiables first. Everything else is a bonus.”",
        "“Motivation arrives after you start, never before. Tap Ignite.”",
        "“Never miss twice—deploy a Streak Shield or shrink the step today.”",
        "“Open your habit notes right on the card and execute step one.”"
    )

    // ========================================================================
    // 1. STUDIO ENVIRONMENT, DEFAULT TONE, HARDWARE AUTO-SNOOZE & WIDGET CONTROLS
    // ========================================================================
    fun setStudioEnvironment(context: Context, env: StudioEnvironment) {
        studioEnvironment.value = env
        persistStateAsync(context)
    }

    fun updateAudioPrefs(context: Context, updated: StudioAudioPrefs) {
        audioPrefs.value = updated
        persistStateAsync(context)
    }

    fun setHardwareSnoozeMinutes(context: Context, minutes: Int) {
        val safe = minutes.coerceIn(1, 120)
        audioPrefs.value = audioPrefs.value.copy(
            hardwareSnoozeMinutes = safe,
            autoSnoozeOnHardwareKey = true
        )
        persistStateAsync(context)
    }

    fun setDefaultGeneralSoundUri(context: Context, rawUriString: String) {
        val persisted = if (rawUriString.isBlank()) {
            ""
        } else {
            LocalMediaVault.importAudioToPrivateVault(context, rawUriString)
        }
        audioPrefs.value = audioPrefs.value.copy(defaultSoundUri = persisted)
        persistStateAsync(context)
        if (persisted.isNotBlank()) {
            CelebrationSoundEngine.playCustomOrDefaultSound(context, persisted, isReminder = true)
        }
    }

    fun setDefaultGeneralSoundPreset(context: Context, preset: StudioSoundPreset) {
        audioPrefs.value = audioPrefs.value.copy(
            defaultSoundUri = "",
            defaultSoundPreset = preset
        )
        persistStateAsync(context)
        CelebrationSoundEngine.playPresetPreview(context, preset)
    }

    fun setBrainWidgetColorPref(context: Context, pref: BrainWidgetColorPref) {
        brainWidgetColorPref.value = pref
        refreshCachedMetrics()
        persistStateAsync(context)
    }

    fun setWidgetSurfaceStyle(context: Context, style: WidgetSurfaceStyle) {
        widgetSurfaceStyle.value = style
        refreshCachedMetrics()
        persistStateAsync(context)
    }

    fun silenceActiveAlarm(context: Context) {
        AlarmSoundForegroundService.stopActiveAlarm(context)
        CelebrationSoundEngine.stopActiveCustomSound()
    }

    // ========================================================================
    // 2. FULL MEDIA-BUNDLED (.ZIP) AUTOMATIC BACKUP & 1-TAP RESTORE
    // ========================================================================
    fun refreshBackupStatus(context: Context) {
        val appCtx = context.applicationContext
        val storage = StudioStorageManager(appCtx)
        val (sCount, pCount) = LocalMediaVault.getMediaCounts(appCtx)
        mediaVaultSummary.value = "$sCount Sounds • $pCount Photos"
        linkedAutoBackupUri.value = storage.getLinkedAutoBackupUri()
        linkedAutoBackupName.value = storage.getLinkedAutoBackupName()
        autoSyncStatusText.value = storage.getLastAutoSyncStatus()
        storageHealthText.value = storage.getStorageHealthSummary()
        localSnapshots.clear()
        localSnapshots.addAll(storage.listLocalSnapshots())
    }

    fun linkAutoSyncBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            isSyncingCloud.value = true
            val ok = withContext(Dispatchers.IO) {
                val storage = StudioStorageManager(context.applicationContext)
                storage.setLinkedAutoBackupUri(uri)
                autoCloudSync.value = true
                val json = buildBackupJsonNow(context)
                storage.syncToLinkedBackupFile(json)
            }
            isSyncingCloud.value = false
            refreshBackupStatus(context)
            Toast.makeText(
                context,
                if (ok) "☁️ Full Media Auto-Sync (.zip) linked & backed up!" else "⚠️ Linked, but write failed—try another folder",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun unlinkAutoSyncBackup(context: Context) {
        val storage = StudioStorageManager(context.applicationContext)
        storage.setLinkedAutoBackupUri(null)
        refreshBackupStatus(context)
        Toast.makeText(context, "Auto-Sync file unlinked (local media snapshots still active)", Toast.LENGTH_SHORT).show()
    }

    fun syncNowToLinkedBackup(context: Context) {
        viewModelScope.launch {
            isSyncingCloud.value = true
            val ok = withContext(Dispatchers.IO) {
                val storage = StudioStorageManager(context.applicationContext)
                val json = buildBackupJsonNow(context)
                val linked = storage.getLinkedAutoBackupUri()
                val result = if (!linked.isNullOrBlank()) storage.syncToLinkedBackupFile(json) else true
                delay(250L)
                result
            }
            isSyncingCloud.value = false
            refreshBackupStatus(context)
            Toast.makeText(
                context,
                if (ok) "✓ Full Backup (Data + Sounds + Photos) Synced!" else "⚠️ Sync failed — tap Re-Link file",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun exportFullBackupToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            isSyncingCloud.value = true
            val ok = withContext(Dispatchers.IO) {
                val storage = StudioStorageManager(context.applicationContext)
                val json = buildBackupJsonNow(context)
                storage.exportFullMediaBundleToUri(uri, json)
            }
            isSyncingCloud.value = false
            refreshBackupStatus(context)
            Toast.makeText(
                context,
                if (ok) "✓ Exported full .zip backup (with sounds & photos)!" else "Export failed",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun restoreFromLinkedBackup(context: Context) {
        viewModelScope.launch {
            isSyncingCloud.value = true
            val bundle = withContext(Dispatchers.IO) {
                StudioStorageManager(context.applicationContext).restoreFromLinkedBackupFile()
            }
            isSyncingCloud.value = false
            if (bundle != null) {
                applyRestoredBundle(context, bundle, "Linked Auto-Backup")
            } else {
                Toast.makeText(context, "Could not read linked backup file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun restoreFromExternalUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            isSyncingCloud.value = true
            val bundle = withContext(Dispatchers.IO) {
                StudioStorageManager(context.applicationContext).restoreBundleFromUri(uri)
            }
            isSyncingCloud.value = false
            if (bundle != null) {
                applyRestoredBundle(context, bundle, "Backup Archive")
            } else {
                Toast.makeText(context, "Invalid or unreadable backup file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun createLocalSnapshotNow(context: Context) {
        viewModelScope.launch {
            isSyncingCloud.value = true
            withContext(Dispatchers.IO) {
                val storage = StudioStorageManager(context.applicationContext)
                val json = buildBackupJsonNow(context)
                storage.saveLocalSnapshot(json, forceManual = true, isPreRestoreSafety = false)
            }
            isSyncingCloud.value = false
            refreshBackupStatus(context)
            Toast.makeText(context, "📌 Full Media Snapshot (.zip) saved!", Toast.LENGTH_SHORT).show()
        }
    }

    fun restoreFromLocalSnapshot(context: Context, fileName: String) {
        viewModelScope.launch {
            isSyncingCloud.value = true
            val bundle = withContext(Dispatchers.IO) {
                StudioStorageManager(context.applicationContext).restoreLocalSnapshot(fileName)
            }
            isSyncingCloud.value = false
            if (bundle != null) {
                applyRestoredBundle(context, bundle, "Snapshot")
            } else {
                Toast.makeText(context, "Snapshot could not be restored", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun deleteLocalSnapshot(context: Context, fileName: String) {
        StudioStorageManager(context.applicationContext).deleteLocalSnapshot(fileName)
        refreshBackupStatus(context)
    }

    private fun applyRestoredBundle(
        context: Context,
        bundle: RestoredBundleResult,
        sourceLabel: String
    ) {
        val appCtx = context.applicationContext
        val storage = StudioStorageManager(appCtx)

        // Save automatic pre-restore safety snapshot before overwriting
        storage.getSavedJson()?.let { current ->
            storage.saveLocalSnapshot(current, forceManual = false, isPreRestoreSafety = true)
        }

        // Reload restored prefs (studio environment, audio prefs, default tone, snooze minutes, widget style)
        readingTheme.value = storage.getReadingTheme()
        readingFontScale.floatValue = storage.getReadingFontScale()
        brainWidgetColorPref.value = storage.getBrainWidgetColorPref()
        widgetSurfaceStyle.value = storage.getWidgetSurfaceStyle()
        studioEnvironment.value = storage.getStudioEnvironment()
        audioPrefs.value = storage.getAudioPrefs()

        val ok = restoreFromJsonString(bundle.jsonContent, appCtx)
        if (ok) {
            persistStateAsync(appCtx)
            ReminderScheduler.rescheduleAllSavedAlarms(appCtx)
            refreshBackupStatus(appCtx)
            val mediaInfo = if (bundle.restoredSoundsCount > 0 || bundle.restoredPhotosCount > 0) {
                " (+${bundle.restoredSoundsCount} sounds, ${bundle.restoredPhotosCount} photos)"
            } else {
                ""
            }
            Toast.makeText(context, "✓ Restored smoothly from $sourceLabel$mediaInfo!", Toast.LENGTH_LONG).show()
        } else {
            Toast.makeText(context, "Invalid backup format", Toast.LENGTH_SHORT).show()
        }
    }

    // ========================================================================
    // 3. EXECUTION ENGINE: 2-MINUTE IGNITION, TOP-3 CONTRACT, MINI-WINS & RESCUE
    // ========================================================================
    fun triggerRecommendedIgnition(context: Context) {
        refreshCachedMetrics()
        val rec = cachedRecommendedAction.value
        if (rec != null) {
            startIgnitionSprint(
                context = context,
                targetId = rec.id,
                isHabit = rec.isHabit,
                title = rec.title,
                tinyStepHint = rec.miniVersion.ifBlank { rec.subtitle }
            )
        } else {
            Toast.makeText(context, "👑 Everything is already complete today!", Toast.LENGTH_SHORT).show()
        }
    }

    fun startIgnitionSprint(
        context: Context,
        targetId: String?,
        isHabit: Boolean,
        title: String,
        tinyStepHint: String
    ) {
        ignitionJob?.cancel()
        val hint = tinyStepHint.trim().ifBlank {
            "Just start for 120 seconds—open what you need and do the very first rep."
        }
        ignitionState.value = IgnitionSessionState(
            isActive = true,
            targetId = targetId,
            isHabit = isHabit,
            title = title,
            tinyStepHint = hint,
            remainingSeconds = 120,
            totalSeconds = 120,
            isCompletedTwoMin = false
        )
        CelebrationSoundEngine.playIgnitionStartSound(context)

        ignitionJob = viewModelScope.launch {
            while (ignitionState.value.isActive && ignitionState.value.remainingSeconds > 0) {
                delay(1000L)
                val cur = ignitionState.value
                if (!cur.isActive) break
                val nextRem = (cur.remainingSeconds - 1).coerceAtLeast(0)
                if (nextRem == 0) {
                    ignitionState.value = cur.copy(
                        remainingSeconds = 0,
                        isCompletedTwoMin = true
                    )
                    ignitionCompletionsTotal.intValue += 1
                    ignitionCompletionsToday.intValue += 1
                    CelebrationSoundEngine.playIgnitionCompleteSound(context)
                    refreshCachedMetrics()
                    persistStateAsync(context)
                } else {
                    ignitionState.value = cur.copy(remainingSeconds = nextRem)
                }
            }
        }
    }

    fun cancelIgnition() {
        ignitionJob?.cancel()
        ignitionState.value = IgnitionSessionState(isActive = false)
    }

    fun completeTargetFromIgnition(context: Context, asMiniWin: Boolean = false) {
        val state = ignitionState.value
        val targetId = state.targetId
        val wasFinishedTwoMin = state.isCompletedTwoMin
        ignitionJob?.cancel()
        ignitionState.value = IgnitionSessionState(isActive = false)

        if (!wasFinishedTwoMin) {
            ignitionCompletionsTotal.intValue += 1
            ignitionCompletionsToday.intValue += 1
        }

        if (targetId == null) {
            awardXpAndCelebrate(
                context = context,
                title = "🚀 2-Min Ignition Complete!",
                subtitle = "You broke resistance and started \"${state.title}\"!",
                xpEarned = 30
            )
            return
        }

        if (state.isHabit) {
            val habit = habits.find { it.id == targetId }
            if (habit != null) {
                if (asMiniWin) {
                    completeHabitMiniWin(context, habit, LocalDate.now())
                } else if (!habit.isFullCompletedOn(LocalDate.now())) {
                    toggleOrStepHabit(context, habit, LocalDate.now())
                } else {
                    refreshCachedMetrics()
                    persistStateAsync(context)
                }
            }
        } else {
            val task = todos.find { it.id == targetId }
            if (task != null && !task.isCompleted) {
                toggleTodo(context, task)
            } else {
                refreshCachedMetrics()
                persistStateAsync(context)
            }
        }
    }

    fun rollIgnitionIntoFocus(context: Context, minutes: Int = 15) {
        val state = ignitionState.value
        ignitionJob?.cancel()
        ignitionState.value = IgnitionSessionState(isActive = false)
        startFocusTimer(
            context = context,
            title = "🚀 ${state.title}",
            minutes = minutes,
            habitId = if (state.isHabit) state.targetId else null
        )
    }

    fun completeHabitMiniWin(
        context: Context,
        habit: Habit,
        date: LocalDate = selectedDate.value
    ) {
        val index = habits.indexOfFirst { it.id == habit.id }
        if (index == -1) return
        val key = date.toString()
        val updatedMiniDates = habit.miniWinDates.toMutableSet()
        val alreadyMini = updatedMiniDates.contains(key)

        if (alreadyMini) {
            updatedMiniDates.remove(key)
            habits[index] = habit.copy(miniWinDates = updatedMiniDates)
            refreshCachedMetrics()
            persistStateAsync(context)
            return
        }

        updatedMiniDates.add(key)
        val updated = habit.copy(miniWinDates = updatedMiniDates)
        habits[index] = updated
        ReminderScheduler.cancelSnoozeAndNudge(context, habit.id)
        checkTopThreeCompletionBonus(context)
        refreshCachedMetrics()

        CelebrationSoundEngine.playMiniWinSound(context)
        val miniDesc = updated.miniVersion.ifBlank { "2-Minute minimum rep" }
        awardXpAndCelebrate(
            context = context,
            title = "⚡ Mini-Win Logged!",
            subtitle = "${updated.title} ($miniDesc) • 🔥 ${updated.currentStreak()}-day streak protected!",
            xpEarned = 20,
            playDefaultSound = false
        )
    }

    fun rescueHabitStreak(context: Context, habit: Habit) {
        if (streakShields.intValue <= 0) {
            Toast.makeText(
                context,
                "No Streak Shields left—earn shields by completing Daily Quests or leveling up!",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        val index = habits.indexOfFirst { it.id == habit.id }
        if (index == -1) return

        val yesterdayKey = LocalDate.now().minusDays(1).toString()
        val updatedMiniDates = habit.miniWinDates + yesterdayKey
        habits[index] = habit.copy(miniWinDates = updatedMiniDates)
        streakShields.intValue = (streakShields.intValue - 1).coerceAtLeast(0)
        refreshCachedMetrics()

        CelebrationSoundEngine.playStreakRescueSound(context)
        awardXpAndCelebrate(
            context = context,
            title = "🛡️ STREAK RESCUED!",
            subtitle = "${habit.emoji} ${habit.title} streak saved (${habits[index].currentStreak()}d unbroken)!",
            xpEarned = 15,
            playDefaultSound = false
        )
    }

    // --- TODAY'S TOP 3 NON-NEGOTIABLES CONTRACT ---
    fun isPinnedTopThree(id: String, isHabit: Boolean): Boolean {
        val key = if (isHabit) "H:$id" else "T:$id"
        return topThreeKeys.contains(key)
    }

    fun toggleTopThreePin(context: Context, id: String, isHabit: Boolean) {
        ensureTopThreeDateFresh()
        val key = if (isHabit) "H:$id" else "T:$id"
        if (topThreeKeys.contains(key)) {
            topThreeKeys.remove(key)
        } else {
            if (topThreeKeys.size >= 3) {
                Toast.makeText(
                    context,
                    "Top 3 Contract is full! Unpin one item first to keep laser focus.",
                    Toast.LENGTH_SHORT
                ).show()
                return
            }
            topThreeKeys.add(key)
        }
        refreshCachedMetrics()
        persistStateAsync(context)
    }

    fun autoFillTopThree(context: Context) {
        ensureTopThreeDateFresh()
        val today = LocalDate.now()
        topThreeKeys.clear()

        val topTasks = todos
            .filter { !it.isCompleted }
            .sortedBy { it.priority.ordinal }
            .take(1)
        topTasks.forEach { topThreeKeys.add("T:${it.id}") }

        val topHabits = habits
            .filter { !it.isCompletedOn(today) }
            .sortedByDescending { it.currentStreak(today) }
            .take(3 - topThreeKeys.size)
        topHabits.forEach { topThreeKeys.add("H:${it.id}") }

        if (topThreeKeys.size < 3) {
            todos.filter { !it.isCompleted && !topThreeKeys.contains("T:${it.id}") }
                .take(3 - topThreeKeys.size)
                .forEach { topThreeKeys.add("T:${it.id}") }
        }

        refreshCachedMetrics()
        persistStateAsync(context)
        Toast.makeText(context, "📌 Today's Top 3 Non-Negotiables locked in!", Toast.LENGTH_SHORT).show()
    }

    private fun ensureTopThreeDateFresh() {
        val todayStr = LocalDate.now().toString()
        if (topThreeDate.value != todayStr) {
            topThreeDate.value = todayStr
            topThreeKeys.clear()
        }
    }

    private fun checkTopThreeCompletionBonus(context: Context) {
        val slots = computeTopThreeSlots()
        val todayBonusKey = "${LocalDate.now()}_top3_bonus"
        if (slots.size == 3 && slots.all { it.isDone } && !claimedQuestKeys.contains(todayBonusKey)) {
            claimedQuestKeys.add(todayBonusKey)
            perfectTopThreeDays.intValue += 1
            streakShields.intValue += 1
            userXp.intValue += 75
            Toast.makeText(
                context,
                "🏆 TOP 3 NON-NEGOTIABLES CLEARED! +75 Bonus XP & +1 Shield!",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // --- OBSTACLE DIAGNOSTIC & IF-THEN PLAYBOOK ---
    fun logObstacleFriction(
        context: Context,
        itemTitle: String,
        obstacle: ObstacleType,
        note: String = ""
    ) {
        frictionLogs.add(
            0,
            FrictionLog(
                itemTitle = itemTitle.ifBlank { "General Focus" },
                obstacle = obstacle,
                note = note.trim()
            )
        )
        refreshCachedMetrics()
        persistStateAsync(context)
        Toast.makeText(
            context,
            "${obstacle.emoji} Logged! Tip: ${obstacle.counterStrategy}",
            Toast.LENGTH_LONG
        ).show()
    }

    fun addIfThenRule(context: Context, ifTrigger: String, thenAction: String) {
        val cleanIf = ifTrigger.trim()
        val cleanThen = thenAction.trim()
        if (cleanIf.isEmpty() || cleanThen.isEmpty()) return
        ifThenRules.add(0, IfThenRule(ifTrigger = cleanIf, thenAction = cleanThen))
        refreshCachedMetrics()
        persistStateAsync(context)
    }

    fun triggerIfThenRule(context: Context, ruleId: String) {
        val idx = ifThenRules.indexOfFirst { it.id == ruleId }
        if (idx == -1) return
        val rule = ifThenRules[idx]
        ifThenRules[idx] = rule.copy(timesTriggered = rule.timesTriggered + 1)
        refreshCachedMetrics()
        CelebrationSoundEngine.playMiniWinSound(context)
        awardXpAndCelebrate(
            context = context,
            title = "🧭 Playbook Executed!",
            subtitle = "Followed your If-Then rule (${rule.timesTriggered + 1}x total)",
            xpEarned = 15,
            playDefaultSound = false
        )
    }

    fun deleteIfThenRule(context: Context, ruleId: String) {
        ifThenRules.removeAll { it.id == ruleId }
        refreshCachedMetrics()
        persistStateAsync(context)
    }

    // ========================================================================
    // 4. SMART AUTOPILOT & CACHED METRICS COMPUTATION
    // ========================================================================
    private fun computeTopThreeSlots(): List<TopThreeSlot> {
        ensureTopThreeDateFresh()
        val today = LocalDate.now()
        val slots = mutableListOf<TopThreeSlot>()

        topThreeKeys.forEach { key ->
            if (key.startsWith("H:")) {
                val id = key.removePrefix("H:")
                habits.find { it.id == id }?.let { h ->
                    slots.add(
                        TopThreeSlot(
                            id = h.id,
                            title = h.title,
                            emoji = h.emoji,
                            isHabit = true,
                            isDone = h.isCompletedOn(today),
                            accentHex = h.colorHex
                        )
                    )
                }
            } else if (key.startsWith("T:")) {
                val id = key.removePrefix("T:")
                todos.find { it.id == id }?.let { t ->
                    slots.add(
                        TopThreeSlot(
                            id = t.id,
                            title = t.title,
                            emoji = "🎯",
                            isHabit = false,
                            isDone = t.isCompleted,
                            accentHex = t.priority.colorHex
                        )
                    )
                }
            }
        }
        return slots
    }

    private fun computeRecommendedAction(topSlots: List<TopThreeSlot>): RecommendedAction? {
        val today = LocalDate.now()
        val hour = LocalTime.now().hour
        val currentBucket = when (hour) {
            in 5..11 -> TimeOfDay.MORNING
            in 12..16 -> TimeOfDay.AFTERNOON
            else -> TimeOfDay.EVENING
        }

        val pendingTop3 = topSlots.firstOrNull { !it.isDone }
        if (pendingTop3 != null) {
            val miniHint = if (pendingTop3.isHabit) {
                habits.find { it.id == pendingTop3.id }?.miniVersion.orEmpty()
            } else {
                todos.find { it.id == pendingTop3.id }?.nextTinyStep.orEmpty()
            }
            return RecommendedAction(
                id = pendingTop3.id,
                title = pendingTop3.title,
                subtitle = miniHint.ifBlank { "Part of Today's Top 3 Contract — start with 2 minutes." },
                emoji = pendingTop3.emoji,
                isHabit = pendingTop3.isHabit,
                reasonBadge = "TOP 3 PRIORITY",
                accentHex = pendingTop3.accentHex,
                miniVersion = miniHint
            )
        }

        val streakAtRisk = habits
            .filter { !it.isCompletedOn(today) && it.currentStreak(today) >= 3 }
            .maxByOrNull { it.currentStreak(today) }
        if (streakAtRisk != null) {
            return RecommendedAction(
                id = streakAtRisk.id,
                title = streakAtRisk.title,
                subtitle = "Protect your 🔥 ${streakAtRisk.currentStreak(today)}-day streak — full or 2-Min Mini-Win!",
                emoji = streakAtRisk.emoji,
                isHabit = true,
                reasonBadge = "PROTECT ${streakAtRisk.currentStreak(today)}D STREAK",
                accentHex = streakAtRisk.colorHex,
                miniVersion = streakAtRisk.miniVersion
            )
        }

        val timeMatchedHabit = habits.firstOrNull { !it.isCompletedOn(today) && it.timeOfDay == currentBucket }
        if (timeMatchedHabit != null) {
            return RecommendedAction(
                id = timeMatchedHabit.id,
                title = timeMatchedHabit.title,
                subtitle = timeMatchedHabit.miniVersion.ifBlank { "Ideal for your ${currentBucket.label.lowercase()} routine." },
                emoji = timeMatchedHabit.emoji,
                isHabit = true,
                reasonBadge = "${currentBucket.icon} ${currentBucket.label.uppercase()} ROUTINE",
                accentHex = timeMatchedHabit.colorHex,
                miniVersion = timeMatchedHabit.miniVersion
            )
        }

        val topTask = todos.filter { !it.isCompleted }.minByOrNull { it.priority.ordinal }
        if (topTask != null) {
            return RecommendedAction(
                id = topTask.id,
                title = topTask.title,
                subtitle = topTask.nextTinyStep.ifBlank { "Estimated ${topTask.estimatedMinutes}m — break inertia with a 2-Min Ignition." },
                emoji = "🎯",
                isHabit = false,
                reasonBadge = "${topTask.priority.shortTag} MISSION",
                accentHex = topTask.priority.colorHex,
                miniVersion = topTask.nextTinyStep
            )
        }

        val anyHabit = habits.firstOrNull { !it.isCompletedOn(today) }
        if (anyHabit != null) {
            return RecommendedAction(
                id = anyHabit.id,
                title = anyHabit.title,
                subtitle = anyHabit.miniVersion.ifBlank { "Knock out one quick rep right now." },
                emoji = anyHabit.emoji,
                isHabit = true,
                reasonBadge = "NEXT HABIT",
                accentHex = anyHabit.colorHex,
                miniVersion = anyHabit.miniVersion
            )
        }

        return null
    }

    private fun evaluateAndUnlockTrophies() {
        val peakStreak = habits.maxOfOrNull { it.bestStreak() } ?: 0
        val totalMindEntries = journals.size + notes.size
        val stageNum = cachedCharacterStats.value.stage.stageNumber

        fun unlock(badge: TrophyBadge, condition: Boolean) {
            if (condition && !unlockedTrophyIds.contains(badge.id)) {
                unlockedTrophyIds.add(badge.id)
            }
        }

        unlock(TrophyBadge.IGNITION_SPARK, ignitionCompletionsTotal.intValue >= 1)
        unlock(TrophyBadge.PERFECT_TOP_THREE, perfectTopThreeDays.intValue >= 1)
        unlock(TrophyBadge.IRON_STREAK, peakStreak >= 7)
        unlock(TrophyBadge.OBSTACLE_BREAKER, ifThenRules.size >= 2 || frictionLogs.isNotEmpty())
        unlock(TrophyBadge.NIGHT_SENTINEL, stageNum >= 3)
        unlock(TrophyBadge.ZEN_MASTER, totalMindEntries >= 3)
    }

    fun refreshCachedMetrics() {
        val today = LocalDate.now()
        val slots = computeTopThreeSlots()
        cachedTopThreeSlots.value = slots
        cachedRecommendedAction.value = computeRecommendedAction(slots)
        cachedRescuableHabits.value = habits.filter { it.canRescueYesterdayStreak(today) }

        val countsByObstacle = frictionLogs.groupingBy { it.obstacle }.eachCount()
        cachedTopBlocker.value = countsByObstacle.maxByOrNull { it.value }?.let { it.key to it.value }

        val brainSnap = BrainMoodCalculator.evaluate(
            habits = habits,
            tasks = todos,
            colorPref = brainWidgetColorPref.value,
            surfaceStyle = widgetSurfaceStyle.value
        )
        cachedBrainSnapshot.value = brainSnap
        cachedDailyWinFraction.floatValue = if (brainSnap.totalCount == 0) {
            1f
        } else {
            (brainSnap.completedCount.toFloat() / brainSnap.totalCount.toFloat()).coerceIn(0f, 1f)
        }

        cachedCharacterStats.value = computeCharacterStats()
        evaluateAndUnlockTrophies()
        cachedTodayScore.intValue = getDailyProductivityScore(today)
        cachedDailyQuests.value = computeDailyQuests()
    }

    fun setAmbientSound(mode: AmbientSoundMode) {
        ambientSoundMode.value = mode
        CelebrationSoundEngine.startAmbientSound(mode)
    }

    fun refreshNotificationHealth(context: Context) {
        notificationHealth.value = ReminderScheduler.checkHealth(context)
        refreshBackupStatus(context)
    }

    fun triggerNewHeroMotivation(context: Context) {
        customHeroQuote.value = executionCoachLines.random()
        refreshCachedMetrics()
        CelebrationSoundEngine.playMotivationalReminderSound(context)
    }

    fun claimDailyQuest(context: Context, quest: DailyQuestStatus) {
        if (!quest.isCompleted || quest.isClaimed) return
        val key = "${LocalDate.now()}_${quest.id}"
        if (!claimedQuestKeys.contains(key)) {
            claimedQuestKeys.add(key)
        }
        if (quest.grantsShield) {
            streakShields.intValue += 1
        }
        awardXpAndCelebrate(
            context = context,
            title = "${quest.emoji} Daily Quest Complete",
            subtitle = "${quest.title} • +${quest.rewardXp} XP${if (quest.grantsShield) " & +1 Streak Shield" else ""}",
            xpEarned = quest.rewardXp
        )
    }

    fun getDailyProductivityScore(date: LocalDate = selectedDate.value): Int {
        val habitsDone = habits.count { it.isCompletedOn(date) }
        val habitScore = if (habits.isEmpty()) 45 else ((habitsDone.toFloat() / habits.size) * 52f).toInt()
        val taskScore = (todos.count { it.isCompleted } * 8).coerceAtMost(28)
        val goalBonus = if (goals.any { it.workedToday(date) }) 14 else 0
        val ignitionBonus = if (ignitionCompletionsToday.intValue > 0) 6 else 0
        return (habitScore + taskScore + goalBonus + ignitionBonus).coerceIn(0, 100)
    }

    // ========================================================================
    // 5. GOAL ACHIEVEMENT & DAILY WORK LOGGING
    // ========================================================================
    fun saveOrUpdateGoal(
        context: Context,
        existingId: String?,
        title: String,
        emoji: String,
        category: String,
        description: String,
        photoUri: String = "",
        deadlineIso: String,
        targetValue: Float,
        unit: String,
        colorHex: Long
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val safeTarget = targetValue.coerceAtLeast(1f)
        val persistedPhoto = if (photoUri.isNotBlank()) {
            LocalMediaVault.importPhotoToPrivateVault(context, photoUri)
        } else {
            ""
        }

        if (existingId != null) {
            val idx = goals.indexOfFirst { it.id == existingId }
            if (idx != -1) {
                goals[idx] = goals[idx].copy(
                    title = cleanTitle,
                    emoji = emoji.ifBlank { "🎯" },
                    category = category.ifBlank { "Career" },
                    description = description.trim(),
                    photoUri = persistedPhoto,
                    deadlineIso = deadlineIso,
                    targetValue = safeTarget,
                    unit = unit.ifBlank { "%" },
                    colorHex = colorHex
                )
                refreshCachedMetrics()
                persistStateAsync(context)
                return
            }
        }

        goals.add(
            0,
            GoalItem(
                title = cleanTitle,
                emoji = emoji.ifBlank { "🎯" },
                category = category.ifBlank { "Career" },
                description = description.trim(),
                photoUri = persistedPhoto,
                deadlineIso = deadlineIso,
                targetValue = safeTarget,
                currentValue = 0f,
                unit = unit.ifBlank { "%" },
                colorHex = colorHex
            )
        )
        refreshCachedMetrics()
        persistStateAsync(context)
    }

    fun logDailyGoalWork(
        context: Context,
        goalId: String,
        workSummary: String,
        progressDelta: Float,
        minutesSpent: Int,
        date: LocalDate = LocalDate.now()
    ) {
        val idx = goals.indexOfFirst { it.id == goalId }
        if (idx == -1) return
        val currentGoal = goals[idx]
        val wasDone = currentGoal.isCompleted

        val newLog = GoalWorkLog(
            date = date.toString(),
            workSummary = workSummary.trim().ifBlank { "Daily progress logged" },
            progressDelta = progressDelta.coerceAtLeast(0f),
            minutesSpent = minutesSpent.coerceAtLeast(5)
        )
        val updatedGoal = currentGoal.copy(
            currentValue = (currentGoal.currentValue + progressDelta).coerceAtLeast(0f),
            dailyLogs = listOf(newLog) + currentGoal.dailyLogs
        )
        goals[idx] = updatedGoal
        refreshCachedMetrics()

        val justFinished = !wasDone && updatedGoal.isCompleted
        awardXpAndCelebrate(
            context = context,
            title = if (justFinished) "🏆 GOAL ACHIEVED!" else "${updatedGoal.emoji} Goal Work Logged",
            subtitle = if (justFinished) {
                "\"${updatedGoal.title}\" 100% completed!"
            } else {
                "+${progressDelta.cleanStr()} ${updatedGoal.unit} • ${updatedGoal.progressPercent}% complete"
            },
            xpEarned = if (justFinished) 120 else 40
        )
    }

    fun deleteGoalWorkLog(context: Context, goalId: String, logId: String) {
        val idx = goals.indexOfFirst { it.id == goalId }
        if (idx == -1) return
        val g = goals[idx]
        val removed = g.dailyLogs.find { it.id == logId } ?: return
        goals[idx] = g.copy(
            currentValue = (g.currentValue - removed.progressDelta).coerceAtLeast(0f),
            dailyLogs = g.dailyLogs.filterNot { it.id == logId }
        )
        refreshCachedMetrics()
        persistStateAsync(context)
    }

    fun deleteGoal(context: Context, goalId: String) {
        goals.removeAll { it.id == goalId }
        refreshCachedMetrics()
        persistStateAsync(context)
    }

    // ========================================================================
    // 6. DAILY QUESTS & STRICT STEP-BY-STEP ARMOR EVOLUTION
    // ========================================================================
    private fun computeDailyQuests(): List<DailyQuestStatus> {
        val today = LocalDate.now()
        val todayStr = today.toString()
        val habitsDoneToday = habits.count { it.isCompletedOn(today) }
        val topThreeDone = cachedTopThreeSlots.value.count { it.isDone }
        val goalLogsToday = goals.sumOf { g -> g.dailyLogs.count { it.date == todayStr } }

        return listOf(
            DailyQuestStatus(
                id = "q_ignite",
                title = "Momentum Starter",
                description = "Run 1 two-minute Ignition sprint",
                emoji = "🚀",
                current = ignitionCompletionsToday.intValue,
                target = 1,
                rewardXp = 45,
                grantsShield = false,
                isClaimed = claimedQuestKeys.contains("${todayStr}_q_ignite")
            ),
            DailyQuestStatus(
                id = "q_top3",
                title = "Top-3 Closer",
                description = "Finish 2 Top-3 Non-Negotiables",
                emoji = "📌",
                current = topThreeDone,
                target = 2,
                rewardXp = 60,
                grantsShield = true,
                isClaimed = claimedQuestKeys.contains("${todayStr}_q_top3")
            ),
            DailyQuestStatus(
                id = "q_habits",
                title = "Habit Striker",
                description = "Complete 2 habits (Full or Mini-Win)",
                emoji = "⚡",
                current = habitsDoneToday,
                target = 2,
                rewardXp = 50,
                grantsShield = false,
                isClaimed = claimedQuestKeys.contains("${todayStr}_q_habits")
            ),
            DailyQuestStatus(
                id = "q_goal",
                title = "Goal Builder",
                description = "Log daily work on 1 Goal",
                emoji = "🎯",
                current = goalLogsToday,
                target = 1,
                rewardXp = 55,
                grantsShield = false,
                isClaimed = claimedQuestKeys.contains("${todayStr}_q_goal")
            )
        )
    }

    private fun computeCharacterStats(): AlphaCharacterStats {
        val today = LocalDate.now()
        val xp = userXp.intValue.coerceAtLeast(0)
        val lvl = userLevel

        var peakStreak = 0
        var totalStreakSum = 0
        var habitsDoneToday = 0

        for (h in habits) {
            val s = h.currentStreak(today)
            if (s > peakStreak) peakStreak = s
            totalStreakSum += s
            if (h.isCompletedOn(today)) habitsDoneToday++
        }

        val goalsWorkedToday = goals.count { it.workedToday(today) }
        val totalGoalWorkSessions = goals.sumOf { it.dailyLogs.size }
        val goalsCompleted = goals.count { it.isCompleted }

        val combo = when {
            habitsDoneToday + goalsWorkedToday >= 4 -> 2.0f
            habitsDoneToday + goalsWorkedToday >= 2 -> 1.5f
            habitsDoneToday + goalsWorkedToday >= 1 -> 1.25f
            else -> 1.0f
        }

        val stages = CharacterStage.entries
        var currentStage = stages.first()
        for (st in stages) {
            val meetsXpAndStreak = xp >= st.minXpRequired && peakStreak >= st.minStreakRequired
            val meetsHighXpFallback = xp >= st.minXpRequired + 350
            if (meetsXpAndStreak || meetsHighXpFallback) {
                currentStage = st
            }
        }

        val nextIdx = stages.indexOf(currentStage) + 1
        val nextStage = if (nextIdx < stages.size) stages[nextIdx] else null

        val stageProgress = if (nextStage == null) {
            1f
        } else {
            val span = (nextStage.minXpRequired - currentStage.minXpRequired).coerceAtLeast(1)
            ((xp - currentStage.minXpRequired).toFloat() / span.toFloat()).coerceIn(0.05f, 1f)
        }

        val nextReqText = if (nextStage == null) {
            "Maximum Ascended Armor Achieved"
        } else {
            val xpNeeded = (nextStage.minXpRequired - xp).coerceAtLeast(0)
            val xpLabel = if (xpNeeded > 0) "$xpNeeded XP needed" else "XP Ready"
            "Next Armor (${nextStage.title}): $xpLabel • ${nextStage.minStreakRequired}d streak"
        }

        val strLogs = habits
            .filter { it.category.contains("Fitness", true) || it.category.contains("Health", true) }
            .sumOf { it.logs.size + it.miniWinDates.size }

        val intLogs = habits
            .filter { it.category.contains("Career", true) || it.category.contains("Growth", true) }
            .sumOf { it.logs.size + it.miniWinDates.size } + (notes.size * 4) + (totalGoalWorkSessions * 3)

        val wilLogs = totalStreakSum * 3 +
            todos.count { it.isCompleted } * 3 +
            goalsCompleted * 15 +
            ignitionCompletionsTotal.intValue * 4 +
            perfectTopThreeDays.intValue * 10

        val vitLogs = journals.size * 4 + habits.size * 3

        val str = (25 + strLogs * 2 + lvl * 4).coerceAtLeast(10)
        val intStat = (30 + intLogs * 2 + lvl * 4).coerceAtLeast(10)
        val wil = (28 + wilLogs + lvl * 5).coerceAtLeast(10)
        val vit = (25 + vitLogs * 2 + lvl * 3).coerceAtLeast(10)
        val power = ((str + intStat + wil + vit) * 3 + xp).coerceAtLeast(100)

        val nextRec = cachedRecommendedAction.value
        val dynamicBubble = customHeroQuote.value ?: when {
            cachedRescuableHabits.value.isNotEmpty() && streakShields.intValue > 0 ->
                "“A streak can be rescued in Execute! Deploy a Streak Shield to keep it unbroken.”"
            nextRec != null ->
                "“Next move: ${nextRec.title}. Launch a 2-Min Ignition to crush inertia right now.”"
            combo >= 1.5f ->
                "“${combo}x momentum active. Every habit and Top-3 win upgrades your ${currentStage.suitName}.”"
            else ->
                "“100% Crown Day achieved! Your ${currentStage.title} armor is thriving.”"
        }

        return AlphaCharacterStats(
            stage = currentStage,
            nextStage = nextStage,
            stageProgressFraction = stageProgress,
            level = lvl,
            combatPower = power,
            strength = str,
            intellect = intStat,
            willpower = wil,
            vitality = vit,
            activeStreakBonus = totalStreakSum,
            comboMultiplier = combo,
            heroSpeechBubble = dynamicBubble,
            nextUpgradeRequirementText = nextReqText
        )
    }

    // ========================================================================
    // 7. AUTO-RENEWING DAILY TASKS
    // ========================================================================
    fun checkAndAutoRenewDailyTasks(context: Context, forceRenewForTesting: Boolean = false) {
        val todayStr = LocalDate.now().toString()
        var renewedCount = 0

        for (i in todos.indices) {
            val t = todos[i]
            val isFromPreviousDay = t.lastCompletedDate.isNotBlank() && t.lastCompletedDate != todayStr
            val shouldRenew = t.isRecurring && t.isCompleted && (forceRenewForTesting || isFromPreviousDay)
            if (shouldRenew) {
                todos[i] = t.copy(
                    isCompleted = false,
                    date = todayStr,
                    subTasks = t.subTasks.map { it.copy(isDone = false) }
                )
                renewedCount++
            }
        }

        if (renewedCount > 0) {
            refreshCachedMetrics()
            persistStateAsync(context)
            if (forceRenewForTesting) {
                Toast.makeText(
                    context,
                    "🔄 $renewedCount Auto-Renewing task(s) refreshed!",
                    Toast.LENGTH_SHORT
                ).show()
            }
        } else if (forceRenewForTesting) {
            Toast.makeText(
                context,
                "Complete a 🔄 Daily Auto-Renew task first to test renewal!",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // ========================================================================
    // 8. INITIALIZATION, ATOMIC ASYNC PERSISTENCE & RESTORE
    // ========================================================================
    fun initializeOrRefreshFromDisk(context: Context) {
        val appContext = context.applicationContext
        val storage = StudioStorageManager(appContext)
        connectedGoogleEmail.value = storage.getGoogleEmail()
        lastCloudBackup.value = storage.getLastBackupTime()
        autoCloudSync.value = storage.isAutoBackup()
        readingTheme.value = storage.getReadingTheme()
        readingFontScale.floatValue = storage.getReadingFontScale()
        brainWidgetColorPref.value = storage.getBrainWidgetColorPref()
        widgetSurfaceStyle.value = storage.getWidgetSurfaceStyle()
        studioEnvironment.value = storage.getStudioEnvironment()
        audioPrefs.value = storage.getAudioPrefs()

        val savedJson = storage.getSavedJson()
        if (!savedJson.isNullOrBlank()) {
            restoreFromJsonString(savedJson, appContext)
            isInitialized = true
            checkAndAutoRenewDailyTasks(appContext, forceRenewForTesting = false)
            if (goals.isEmpty()) seedStarterGoals()
            if (ifThenRules.isEmpty()) seedStarterIfThenRules()
        } else if (!isInitialized) {
            isInitialized = true
            seedStarterTemplates()
            persistStateAsync(appContext)
        }

        refreshCachedMetrics()
        refreshNotificationHealth(appContext)

        viewModelScope.launch(Dispatchers.IO) {
            ReminderScheduler.rescheduleAllSavedAlarms(appContext)
            ProWidgetPinHelper.updateAllAppWidgets(appContext)
        }
    }

    fun persistStateAsync(context: Context) {
        val appContext = context.applicationContext
        val snapshotXp = userXp.intValue
        val snapshotShields = streakShields.intValue
        val snapshotQuests = claimedQuestKeys.toSet()
        val snapshotTrophies = unlockedTrophyIds.toSet()
        val snapshotTopDate = topThreeDate.value
        val snapshotTopKeys = topThreeKeys.toList()
        val snapshotIgnitions = ignitionCompletionsTotal.intValue
        val snapshotPerfectTop3 = perfectTopThreeDays.intValue
        val snapshotFriction = frictionLogs.toList()
        val snapshotRules = ifThenRules.toList()
        val snapshotEnv = studioEnvironment.value
        val snapshotAudio = audioPrefs.value
        val snapshotEmail = connectedGoogleEmail.value
        val snapshotAuto = autoCloudSync.value
        val snapshotTheme = readingTheme.value
        val snapshotScale = readingFontScale.floatValue
        val snapshotBrainPref = brainWidgetColorPref.value
        val snapshotWidgetStyle = widgetSurfaceStyle.value
        val snapshotHabits = habits.toList()
        val snapshotTodos = todos.toList()
        val snapshotGoals = goals.toList()
        val snapshotJournals = journals.toList()
        val snapshotNotes = notes.toList()

        persistJob?.cancel()
        persistJob = viewModelScope.launch {
            delay(300L)
            val (savedTime, syncStatus, healthSummary) = withContext(Dispatchers.IO) {
                val storage = StudioStorageManager(appContext)
                storage.saveFullState(
                    xp = snapshotXp,
                    streakShields = snapshotShields,
                    claimedQuests = snapshotQuests,
                    unlockedTrophyIds = snapshotTrophies,
                    topThreeDate = snapshotTopDate,
                    topThreeKeys = snapshotTopKeys,
                    ignitionCompletionsTotal = snapshotIgnitions,
                    perfectTopThreeDays = snapshotPerfectTop3,
                    frictionLogs = snapshotFriction,
                    ifThenRules = snapshotRules,
                    studioEnvironment = snapshotEnv,
                    audioPrefs = snapshotAudio,
                    googleEmail = snapshotEmail,
                    autoBackup = snapshotAuto,
                    readingTheme = snapshotTheme,
                    readingFontScale = snapshotScale,
                    brainWidgetColorPref = snapshotBrainPref,
                    widgetSurfaceStyle = snapshotWidgetStyle,
                    habits = snapshotHabits,
                    todos = snapshotTodos,
                    goals = snapshotGoals,
                    journals = snapshotJournals,
                    notes = snapshotNotes
                )
                Triple(
                    storage.getLastBackupTime(),
                    storage.getLastAutoSyncStatus(),
                    storage.getStorageHealthSummary()
                )
            }
            lastCloudBackup.value = savedTime
            autoSyncStatusText.value = syncStatus
            storageHealthText.value = healthSummary
            val (sCount, pCount) = LocalMediaVault.getMediaCounts(appContext)
            mediaVaultSummary.value = "$sCount Sounds • $pCount Photos"
        }
    }

    fun buildBackupJsonNow(context: Context): String {
        val storage = StudioStorageManager(context.applicationContext)
        val json = storage.saveFullState(
            xp = userXp.intValue,
            streakShields = streakShields.intValue,
            claimedQuests = claimedQuestKeys.toSet(),
            unlockedTrophyIds = unlockedTrophyIds.toSet(),
            topThreeDate = topThreeDate.value,
            topThreeKeys = topThreeKeys.toList(),
            ignitionCompletionsTotal = ignitionCompletionsTotal.intValue,
            perfectTopThreeDays = perfectTopThreeDays.intValue,
            frictionLogs = frictionLogs.toList(),
            ifThenRules = ifThenRules.toList(),
            studioEnvironment = studioEnvironment.value,
            audioPrefs = audioPrefs.value,
            googleEmail = connectedGoogleEmail.value,
            autoBackup = autoCloudSync.value,
            readingTheme = readingTheme.value,
            readingFontScale = readingFontScale.floatValue,
            brainWidgetColorPref = brainWidgetColorPref.value,
            widgetSurfaceStyle = widgetSurfaceStyle.value,
            habits = habits.toList(),
            todos = todos.toList(),
            goals = goals.toList(),
            journals = journals.toList(),
            notes = notes.toList()
        )
        storageHealthText.value = storage.getStorageHealthSummary()
        autoSyncStatusText.value = storage.getLastAutoSyncStatus()
        return json
    }

    fun restoreFromJsonString(jsonStr: String, contextForRemap: Context? = null): Boolean {
        fun remap(raw: String): String =
            if (contextForRemap != null) LocalMediaVault.remapLocalMediaUri(contextForRemap, raw) else raw

        return try {
            val root = JSONObject(jsonStr)
            userXp.intValue = root.optInt("xp", 420)
            streakShields.intValue = root.optInt("streakShields", 3)
            ignitionCompletionsTotal.intValue = root.optInt("ignitionCompletionsTotal", 0)
            perfectTopThreeDays.intValue = root.optInt("perfectTopThreeDays", 0)
            topThreeDate.value = root.optString("topThreeDate", LocalDate.now().toString())

            topThreeKeys.clear()
            root.optJSONArray("topThreeKeys")?.let { arr ->
                for (i in 0 until arr.length()) topThreeKeys.add(arr.optString(i))
            }

            claimedQuestKeys.clear()
            root.optJSONArray("claimedQuests")?.let { arr ->
                for (i in 0 until arr.length()) claimedQuestKeys.add(arr.optString(i))
            }

            unlockedTrophyIds.clear()
            root.optJSONArray("unlockedTrophyIds")?.let { arr ->
                for (i in 0 until arr.length()) unlockedTrophyIds.add(arr.optString(i))
            }

            frictionLogs.clear()
            root.optJSONArray("frictionLogs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    frictionLogs.add(
                        FrictionLog(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            date = o.optString("date", LocalDate.now().toString()),
                            itemTitle = o.optString("itemTitle", ""),
                            obstacle = runCatching { ObstacleType.valueOf(o.optString("obstacle")) }
                                .getOrDefault(ObstacleType.OVERWHELMED),
                            note = o.optString("note", "")
                        )
                    )
                }
            }

            ifThenRules.clear()
            root.optJSONArray("ifThenRules")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    ifThenRules.add(
                        IfThenRule(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            ifTrigger = o.optString("ifTrigger", ""),
                            thenAction = o.optString("thenAction", ""),
                            timesTriggered = o.optInt("timesTriggered", 0)
                        )
                    )
                }
            }

            habits.clear()
            val habitsArr = root.optJSONArray("habits") ?: JSONArray()
            for (i in 0 until habitsArr.length()) {
                val o = habitsArr.getJSONObject(i)
                val logsMap = mutableMapOf<String, Float>()
                val logsObj = o.optJSONObject("logs")
                logsObj?.keys()?.forEach { k ->
                    logsMap[k] = logsObj.optDouble(k, 0.0).toFloat()
                }
                val miniDates = mutableSetOf<String>()
                o.optJSONArray("miniWinDates")?.let { arr ->
                    for (k in 0 until arr.length()) miniDates.add(arr.optString(k))
                }
                habits.add(
                    Habit(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        title = o.optString("title"),
                        emoji = o.optString("emoji", "⚡"),
                        category = o.optString("category", "Growth"),
                        timeOfDay = runCatching { TimeOfDay.valueOf(o.optString("timeOfDay")) }
                            .getOrDefault(TimeOfDay.ANYTIME),
                        habitStackingCue = o.optString("habitStackingCue", ""),
                        miniVersion = o.optString("miniVersion", ""),
                        notes = o.optString("notes", ""),
                        photoUri = remap(o.optString("photoUri", "")),
                        type = runCatching { HabitType.valueOf(o.optString("type")) }
                            .getOrDefault(HabitType.CHECKLIST),
                        colorHex = o.optLong("colorHex", 0xFF34D399),
                        targetValue = o.optDouble("targetValue", 1.0).toFloat(),
                        unit = o.optString("unit", "times"),
                        stepSize = o.optDouble("stepSize", 1.0).toFloat(),
                        reminderTime = o.optString("reminderTime", ""),
                        customSoundUri = remap(o.optString("customSoundUri", "")),
                        logs = logsMap,
                        miniWinDates = miniDates
                    )
                )
            }

            todos.clear()
            val todosArr = root.optJSONArray("todos") ?: JSONArray()
            for (i in 0 until todosArr.length()) {
                val o = todosArr.getJSONObject(i)
                val subs = mutableListOf<SubTask>()
                val subArr = o.optJSONArray("subTasks") ?: JSONArray()
                for (j in 0 until subArr.length()) {
                    val s = subArr.getJSONObject(j)
                    subs.add(SubTask(s.optString("id"), s.optString("title"), s.optBoolean("isDone")))
                }
                todos.add(
                    TodoTask(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        title = o.optString("title"),
                        nextTinyStep = o.optString("nextTinyStep", ""),
                        category = o.optString("category", "Personal"),
                        priority = runCatching { TodoPriority.valueOf(o.optString("priority")) }
                            .getOrDefault(TodoPriority.P2_HIGH),
                        date = o.optString("date", LocalDate.now().toString()),
                        timeBlock = o.optString("timeBlock", "Anytime"),
                        reminderTime = o.optString("reminderTime", ""),
                        customSoundUri = remap(o.optString("customSoundUri", "")),
                        isCompleted = o.optBoolean("isCompleted", false),
                        isRecurring = o.optBoolean("isRecurring", false),
                        lastCompletedDate = o.optString("lastCompletedDate", ""),
                        renewalStreak = o.optInt("renewalStreak", 0),
                        estimatedMinutes = o.optInt("estimatedMinutes", 25),
                        subTasks = subs,
                        notes = o.optString("notes", "")
                    )
                )
            }

            goals.clear()
            val goalsArr = root.optJSONArray("goals") ?: JSONArray()
            for (i in 0 until goalsArr.length()) {
                val o = goalsArr.getJSONObject(i)
                val workLogs = mutableListOf<GoalWorkLog>()
                val wArr = o.optJSONArray("dailyLogs") ?: JSONArray()
                for (j in 0 until wArr.length()) {
                    val w = wArr.getJSONObject(j)
                    workLogs.add(
                        GoalWorkLog(
                            id = w.optString("id", UUID.randomUUID().toString()),
                            date = w.optString("date", LocalDate.now().toString()),
                            workSummary = w.optString("workSummary", ""),
                            progressDelta = w.optDouble("progressDelta", 0.0).toFloat(),
                            minutesSpent = w.optInt("minutesSpent", 30)
                        )
                    )
                }
                goals.add(
                    GoalItem(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        title = o.optString("title"),
                        emoji = o.optString("emoji", "🎯"),
                        category = o.optString("category", "Career"),
                        description = o.optString("description", ""),
                        photoUri = remap(o.optString("photoUri", "")),
                        deadlineIso = o.optString("deadlineIso", LocalDate.now().plusDays(30).toString()),
                        targetValue = o.optDouble("targetValue", 100.0).toFloat(),
                        currentValue = o.optDouble("currentValue", 0.0).toFloat(),
                        unit = o.optString("unit", "%"),
                        colorHex = o.optLong("colorHex", 0xFF38BDF8),
                        dailyLogs = workLogs,
                        createdAt = o.optString("createdAt", LocalDate.now().toString())
                    )
                )
            }

            journals.clear()
            val jArr = root.optJSONArray("journals") ?: JSONArray()
            for (i in 0 until jArr.length()) {
                val o = jArr.getJSONObject(i)
                val actions = mutableListOf<String>()
                o.optJSONArray("actionItems")?.let { a ->
                    for (k in 0 until a.length()) actions.add(a.optString(k))
                }
                val photos = mutableListOf<String>()
                o.optJSONArray("photoUris")?.let { a ->
                    for (k in 0 until a.length()) photos.add(remap(a.optString(k)))
                }
                val tags = mutableListOf<String>()
                o.optJSONArray("tags")?.let { a ->
                    for (k in 0 until a.length()) tags.add(a.optString(k))
                }
                journals.add(
                    JournalEntry(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        date = o.optString("date"),
                        isoDate = o.optString("isoDate", LocalDate.now().toString()),
                        title = o.optString("title", "Daily Reflection"),
                        moodEmoji = o.optString("moodEmoji", "🌟"),
                        energyScore = o.optInt("energyScore", 8),
                        gratitudeOrWins = o.optString("gratitudeOrWins", ""),
                        dailyStory = o.optString("dailyStory", ""),
                        frictionOrMistakes = o.optString("frictionOrMistakes", ""),
                        actionItems = actions,
                        photoUris = photos,
                        tags = tags
                    )
                )
            }

            notes.clear()
            val nArr = root.optJSONArray("notes") ?: JSONArray()
            for (i in 0 until nArr.length()) {
                val o = nArr.getJSONObject(i)
                val takeaways = mutableListOf<String>()
                o.optJSONArray("keyTakeaways")?.let { a ->
                    for (k in 0 until a.length()) takeaways.add(a.optString(k))
                }
                val flashcards = mutableListOf<FlashcardItem>()
                o.optJSONArray("flashcards")?.let { a ->
                    for (k in 0 until a.length()) {
                        val f = a.getJSONObject(k)
                        flashcards.add(FlashcardItem(f.optString("question"), f.optString("answer")))
                    }
                }
                notes.add(
                    NotebookEntry(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        category = runCatching { NoteCategory.valueOf(o.optString("category")) }
                            .getOrDefault(NoteCategory.BOOK_SUMMARY),
                        title = o.optString("title"),
                        authorOrSubtitle = o.optString("authorOrSubtitle"),
                        rating = o.optInt("rating", 5),
                        readingProgress = o.optInt("readingProgress", 100),
                        isPinned = o.optBoolean("isPinned", false),
                        coverColorHex = o.optLong("coverColorHex", 0xFFA855F7),
                        favoriteQuote = o.optString("favoriteQuote", ""),
                        keyTakeaways = takeaways,
                        detailedNotes = o.optString("detailedNotes", ""),
                        flashcards = flashcards,
                        updatedAt = o.optString("updatedAt", "")
                    )
                )
            }

            refreshCachedMetrics()
            true
        } catch (_: Exception) {
            false
        }
    }

    // ========================================================================
    // 9. XP AWARDS, FOCUS TIMER & CRUD OPERATIONS
    // ========================================================================
    fun awardXpAndCelebrate(
        context: Context,
        title: String,
        subtitle: String,
        xpEarned: Int = 25,
        customSoundUri: String = "",
        playDefaultSound: Boolean = true
    ) {
        val oldStage = cachedCharacterStats.value.stage
        val oldLevel = userLevel
        val combo = cachedCharacterStats.value.comboMultiplier
        val boostedXp = if (xpEarned > 0) (xpEarned * combo).toInt() else 0

        userXp.intValue += boostedXp
        refreshCachedMetrics()

        val newLevel = userLevel
        val newStage = cachedCharacterStats.value.stage
        val leveledUp = newLevel > oldLevel || newStage != oldStage
        if (leveledUp) {
            streakShields.intValue += 1
        }

        celebrationTitle.value = when {
            newStage != oldStage -> "ARMOR EVOLVED: ${newStage.title.uppercase()}"
            newLevel > oldLevel -> "LEVEL $newLevel ACHIEVED"
            else -> title
        }
        celebrationSubtitle.value = when {
            newStage != oldStage -> "Unlocked ${newStage.suitName} • ${newStage.armorUpgradeDetail}"
            newLevel > oldLevel -> "Rank: ${newStage.title} • Earned through discipline"
            else -> subtitle
        }
        celebrationXpEarned.intValue = if (boostedXp == 0) 25 else boostedXp
        showCelebration.value = true

        if (playDefaultSound) {
            CelebrationSoundEngine.playCustomOrDefaultSound(
                context = context,
                customSoundUri = customSoundUri,
                isReminder = false,
                isLevelUp = leveledUp
            )
        }
        persistStateAsync(context)

        viewModelScope.launch {
            delay(2500)
            showCelebration.value = false
        }
    }

    fun startFocusTimer(context: Context, title: String, minutes: Int, habitId: String? = null) {
        timerJob?.cancel()
        activeFocusTitle.value = title
        activeFocusHabitId.value = habitId
        focusTotalSeconds.longValue = minutes * 60L
        focusRemainingSeconds.longValue = minutes * 60L
        isFocusTimerRunning.value = true
        runTimerLoop(context)
    }

    fun togglePauseFocusTimer(context: Context) {
        if (isFocusTimerRunning.value) {
            isFocusTimerRunning.value = false
            timerJob?.cancel()
        } else {
            isFocusTimerRunning.value = true
            runTimerLoop(context)
        }
    }

    fun stopFocusTimer() {
        isFocusTimerRunning.value = false
        timerJob?.cancel()
        focusRemainingSeconds.longValue = focusTotalSeconds.longValue
        setAmbientSound(AmbientSoundMode.OFF)
    }

    private fun runTimerLoop(context: Context) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isFocusTimerRunning.value && focusRemainingSeconds.longValue > 0) {
                delay(1000L)
                focusRemainingSeconds.longValue -= 1L
            }
            if (focusRemainingSeconds.longValue <= 0L) {
                isFocusTimerRunning.value = false
                setAmbientSound(AmbientSoundMode.OFF)
                val mins = (focusTotalSeconds.longValue / 60f).coerceAtLeast(1f)
                var habitCustomSound = ""
                activeFocusHabitId.value?.let { id ->
                    habits.find { it.id == id }?.let { h ->
                        habitCustomSound = h.customSoundUri
                        setHabitMeasurement(context, h, h.valueOn(LocalDate.now()) + mins)
                    }
                }
                awardXpAndCelebrate(
                    context = context,
                    title = "⏱️ Focus Block Complete",
                    subtitle = "${activeFocusTitle.value} finished cleanly!",
                    xpEarned = 45,
                    customSoundUri = habitCustomSound
                )
            }
        }
    }

    fun toggleOrStepHabit(context: Context, habit: Habit, date: LocalDate = selectedDate.value) {
        val index = habits.indexOfFirst { it.id == habit.id }
        if (index == -1) return

        val key = date.toString()
        val currentVal = habit.logs[key] ?: 0f
        val updatedLogs = habit.logs.toMutableMap()
        val updatedMiniDates = habit.miniWinDates.toMutableSet()
        val wasDoneBefore = habit.isFullCompletedOn(date)

        when (habit.type) {
            HabitType.CHECKLIST -> {
                if (currentVal >= habit.targetValue) {
                    updatedLogs.remove(key)
                    updatedMiniDates.remove(key)
                } else {
                    updatedLogs[key] = habit.targetValue
                    updatedMiniDates.remove(key)
                }
            }
            HabitType.MEASUREMENT, HabitType.FOCUS_TIMER -> {
                updatedLogs[key] = currentVal + habit.stepSize
            }
            HabitType.QUIT_SHIELD -> {
                when {
                    currentVal == 0f -> updatedLogs[key] = 1f
                    currentVal > 0f -> updatedLogs[key] = -1f
                    else -> updatedLogs.remove(key)
                }
            }
        }

        val updated = habit.copy(logs = updatedLogs, miniWinDates = updatedMiniDates)
        habits[index] = updated

        if (!wasDoneBefore && updated.isFullCompletedOn(date)) {
            ReminderScheduler.cancelSnoozeAndNudge(context, habit.id)
            checkTopThreeCompletionBonus(context)
            refreshCachedMetrics()
            awardXpAndCelebrate(
                context = context,
                title = "${updated.emoji} ${updated.title} Complete",
                subtitle = "🔥 ${updated.currentStreak()}-day streak • Cortex Vitality boosted!",
                xpEarned = 35,
                customSoundUri = updated.customSoundUri
            )
        } else {
            refreshCachedMetrics()
            persistStateAsync(context)
        }
    }

    fun setHabitMeasurement(
        context: Context,
        habit: Habit,
        newAmount: Float,
        date: LocalDate = selectedDate.value
    ) {
        val index = habits.indexOfFirst { it.id == habit.id }
        if (index == -1) return
        val wasDone = habit.isFullCompletedOn(date)
        val updatedLogs = habit.logs.toMutableMap()

        if (newAmount <= 0f) {
            updatedLogs.remove(date.toString())
        } else {
            updatedLogs[date.toString()] = newAmount
        }

        val updated = habit.copy(logs = updatedLogs)
        habits[index] = updated

        if (!wasDone && updated.isFullCompletedOn(date)) {
            ReminderScheduler.cancelSnoozeAndNudge(context, habit.id)
            checkTopThreeCompletionBonus(context)
            refreshCachedMetrics()
            awardXpAndCelebrate(
                context = context,
                title = "${updated.emoji} Target Reached",
                subtitle = "$newAmount ${updated.unit} logged for ${updated.title}!",
                xpEarned = 35,
                customSoundUri = updated.customSoundUri
            )
        } else {
            refreshCachedMetrics()
            persistStateAsync(context)
        }
    }

    fun updateHabitNotesQuick(context: Context, habitId: String, updatedNotes: String) {
        val idx = habits.indexOfFirst { it.id == habitId }
        if (idx == -1) return
        habits[idx] = habits[idx].copy(notes = updatedNotes.trim())
        persistStateAsync(context)
    }

    fun saveOrUpdateHabit(
        context: Context,
        existingId: String?,
        title: String,
        emoji: String,
        category: String,
        timeOfDay: TimeOfDay,
        cue: String,
        miniVersion: String,
        notes: String = "",
        photoUri: String = "",
        type: HabitType,
        colorHex: Long,
        targetValue: Float,
        unit: String,
        stepSize: Float,
        reminderTime: String,
        customSoundUri: String = ""
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return

        val cachedAudio = if (customSoundUri.isNotBlank()) {
            LocalMediaVault.importAudioToPrivateVault(context, customSoundUri.trim())
        } else {
            ""
        }
        val cachedPhoto = if (photoUri.isNotBlank()) {
            LocalMediaVault.importPhotoToPrivateVault(context, photoUri.trim())
        } else {
            ""
        }

        if (existingId != null) {
            val idx = habits.indexOfFirst { it.id == existingId }
            if (idx != -1) {
                val updated = habits[idx].copy(
                    title = cleanTitle,
                    emoji = emoji.ifBlank { "⚡" },
                    category = category.ifBlank { "Growth" },
                    timeOfDay = timeOfDay,
                    habitStackingCue = cue.trim(),
                    miniVersion = miniVersion.trim(),
                    notes = notes.trim(),
                    photoUri = cachedPhoto,
                    type = type,
                    colorHex = colorHex,
                    targetValue = targetValue.coerceAtLeast(0.1f),
                    unit = unit.ifBlank { "times" },
                    stepSize = stepSize.coerceAtLeast(0.1f),
                    reminderTime = reminderTime.trim(),
                    customSoundUri = cachedAudio
                )
                habits[idx] = updated
                ReminderScheduler.scheduleReminder(
                    context = context,
                    itemId = updated.id,
                    title = updated.title,
                    timeStr = updated.reminderTime,
                    isHabit = true,
                    isRecurring = true,
                    customSoundUri = updated.customSoundUri
                )
                refreshCachedMetrics()
                refreshNotificationHealth(context)
                persistStateAsync(context)
                return
            }
        }

        val newHabit = Habit(
            title = cleanTitle,
            emoji = emoji.ifBlank { "⚡" },
            category = category.ifBlank { "Growth" },
            timeOfDay = timeOfDay,
            habitStackingCue = cue.trim(),
            miniVersion = miniVersion.trim(),
            notes = notes.trim(),
            photoUri = cachedPhoto,
            type = type,
            colorHex = colorHex,
            targetValue = targetValue.coerceAtLeast(0.1f),
            unit = unit.ifBlank { "times" },
            stepSize = stepSize.coerceAtLeast(0.1f),
            reminderTime = reminderTime.trim(),
            customSoundUri = cachedAudio
        )
        habits.add(0, newHabit)
        ReminderScheduler.scheduleReminder(
            context = context,
            itemId = newHabit.id,
            title = newHabit.title,
            timeStr = newHabit.reminderTime,
            isHabit = true,
            isRecurring = true,
            customSoundUri = newHabit.customSoundUri
        )
        refreshCachedMetrics()
        refreshNotificationHealth(context)
        persistStateAsync(context)
    }

    fun deleteHabit(context: Context, habitId: String) {
        ReminderScheduler.cancelReminder(context, habitId)
        habits.removeAll { it.id == habitId }
        topThreeKeys.remove("H:$habitId")
        refreshCachedMetrics()
        refreshNotificationHealth(context)
        persistStateAsync(context)
    }

    fun toggleTodo(context: Context, task: TodoTask) {
        val idx = todos.indexOfFirst { it.id == task.id }
        if (idx == -1) return

        val nowDone = !task.isCompleted
        val todayStr = LocalDate.now().toString()
        val newStreak = if (nowDone) {
            task.renewalStreak + 1
        } else {
            (task.renewalStreak - 1).coerceAtLeast(0)
        }

        todos[idx] = task.copy(
            isCompleted = nowDone,
            lastCompletedDate = if (nowDone) todayStr else task.lastCompletedDate,
            renewalStreak = newStreak
        )

        if (nowDone) {
            ReminderScheduler.cancelSnoozeAndNudge(context, task.id)
            checkTopThreeCompletionBonus(context)
            refreshCachedMetrics()
            val renewNote = if (task.isRecurring) " • 🔄 Auto-renews tomorrow" else ""
            awardXpAndCelebrate(
                context = context,
                title = "🎯 Mission Complete",
                subtitle = "\"${task.title}\"$renewNote",
                xpEarned = task.priority.xpReward,
                customSoundUri = task.customSoundUri
            )
        } else {
            refreshCachedMetrics()
            persistStateAsync(context)
        }
    }

    fun toggleSubTask(context: Context, task: TodoTask, subTaskId: String) {
        val idx = todos.indexOfFirst { it.id == task.id }
        if (idx == -1) return

        val updatedSubs = task.subTasks.map { sub ->
            if (sub.id == subTaskId) sub.copy(isDone = !sub.isDone) else sub
        }
        val allDone = updatedSubs.isNotEmpty() && updatedSubs.all { it.isDone }
        val wasDone = task.isCompleted
        val todayStr = LocalDate.now().toString()

        todos[idx] = task.copy(
            subTasks = updatedSubs,
            isCompleted = allDone,
            lastCompletedDate = if (allDone) todayStr else task.lastCompletedDate,
            renewalStreak = if (!wasDone && allDone) task.renewalStreak + 1 else task.renewalStreak
        )

        if (!wasDone && allDone) {
            ReminderScheduler.cancelSnoozeAndNudge(context, task.id)
            checkTopThreeCompletionBonus(context)
            refreshCachedMetrics()
            awardXpAndCelebrate(
                context = context,
                title = "✅ All Subtasks Complete",
                subtitle = task.title,
                xpEarned = task.priority.xpReward,
                customSoundUri = task.customSoundUri
            )
        } else {
            refreshCachedMetrics()
            persistStateAsync(context)
        }
    }

    fun saveOrUpdateTodoTask(
        context: Context,
        existingId: String?,
        title: String,
        nextTinyStep: String,
        category: String,
        priority: TodoPriority,
        reminderTime: String,
        estimatedMinutes: Int,
        subTaskTitles: List<String>,
        isRecurring: Boolean,
        customSoundUri: String = ""
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return

        val cachedAudio = if (customSoundUri.isNotBlank()) {
            LocalMediaVault.importAudioToPrivateVault(context, customSoundUri.trim())
        } else {
            ""
        }

        if (existingId != null) {
            val idx = todos.indexOfFirst { it.id == existingId }
            if (idx != -1) {
                val oldSubs = todos[idx].subTasks.associateBy { it.title }
                val mergedSubs = subTaskTitles
                    .filter { it.isNotBlank() }
                    .map { line ->
                        val t = line.trim()
                        oldSubs[t] ?: SubTask(title = t)
                    }
                val updated = todos[idx].copy(
                    title = cleanTitle,
                    nextTinyStep = nextTinyStep.trim(),
                    category = category.ifBlank { "Personal" },
                    priority = priority,
                    reminderTime = reminderTime.trim(),
                    customSoundUri = cachedAudio,
                    estimatedMinutes = estimatedMinutes,
                    subTasks = mergedSubs,
                    isRecurring = isRecurring
                )
                todos[idx] = updated
                ReminderScheduler.scheduleReminder(
                    context = context,
                    itemId = updated.id,
                    title = updated.title,
                    timeStr = updated.reminderTime,
                    isHabit = false,
                    isRecurring = updated.isRecurring,
                    customSoundUri = updated.customSoundUri
                )
                refreshCachedMetrics()
                refreshNotificationHealth(context)
                persistStateAsync(context)
                return
            }
        }

        val newTask = TodoTask(
            title = cleanTitle,
            nextTinyStep = nextTinyStep.trim(),
            category = category.ifBlank { "Personal" },
            priority = priority,
            reminderTime = reminderTime.trim(),
            customSoundUri = cachedAudio,
            estimatedMinutes = estimatedMinutes,
            subTasks = subTaskTitles.filter { it.isNotBlank() }.map { SubTask(title = it.trim()) },
            isRecurring = isRecurring
        )
        todos.add(0, newTask)
        ReminderScheduler.scheduleReminder(
            context = context,
            itemId = newTask.id,
            title = newTask.title,
            timeStr = newTask.reminderTime,
            isHabit = false,
            isRecurring = newTask.isRecurring,
            customSoundUri = newTask.customSoundUri
        )
        refreshCachedMetrics()
        refreshNotificationHealth(context)
        persistStateAsync(context)
    }

    fun deleteTodoTask(context: Context, id: String) {
        ReminderScheduler.cancelReminder(context, id)
        todos.removeAll { it.id == id }
        topThreeKeys.remove("T:$id")
        refreshCachedMetrics()
        refreshNotificationHealth(context)
        persistStateAsync(context)
    }

    fun saveOrUpdateJournalEntry(
        context: Context,
        existingId: String?,
        title: String,
        moodEmoji: String,
        energyScore: Int,
        wins: String,
        story: String,
        mistakes: String,
        actions: List<String>,
        photos: List<String>,
        tags: List<String>,
        pushActionsToTodo: Boolean
    ) {
        val cachedPhotos = photos.map { uriStr ->
            LocalMediaVault.importPhotoToPrivateVault(context, uriStr)
        }

        if (existingId != null) {
            val idx = journals.indexOfFirst { it.id == existingId }
            if (idx != -1) {
                journals[idx] = journals[idx].copy(
                    title = title.ifBlank { "Daily Reflection" },
                    moodEmoji = moodEmoji,
                    energyScore = energyScore,
                    gratitudeOrWins = wins,
                    dailyStory = story,
                    frictionOrMistakes = mistakes,
                    actionItems = actions,
                    photoUris = cachedPhotos,
                    tags = tags
                )
                refreshCachedMetrics()
                persistStateAsync(context)
                return
            }
        }

        journals.add(
            0,
            JournalEntry(
                title = title.ifBlank { "Daily Reflection" },
                moodEmoji = moodEmoji,
                energyScore = energyScore,
                gratitudeOrWins = wins,
                dailyStory = story,
                frictionOrMistakes = mistakes,
                actionItems = actions,
                photoUris = cachedPhotos,
                tags = tags
            )
        )

        if (pushActionsToTodo) {
            actions.filter { it.isNotBlank() }.forEach { act ->
                todos.add(
                    0,
                    TodoTask(
                        title = act.trim(),
                        category = "Reflection Action",
                        priority = TodoPriority.P1_CRITICAL
                    )
                )
            }
        }

        refreshCachedMetrics()
        awardXpAndCelebrate(
            context = context,
            title = "📓 Reflection Logged",
            subtitle = "Clarity strengthens daily execution!",
            xpEarned = 35
        )
    }

    fun deleteJournalEntry(context: Context, id: String) {
        journals.removeAll { it.id == id }
        refreshCachedMetrics()
        persistStateAsync(context)
    }

    fun saveOrUpdateNotebookEntry(
        context: Context,
        existingId: String?,
        entry: NotebookEntry
    ) {
        if (existingId != null) {
            val idx = notes.indexOfFirst { it.id == existingId }
            if (idx != -1) {
                notes[idx] = entry.copy(id = existingId)
                refreshCachedMetrics()
                persistStateAsync(context)
                return
            }
        }
        notes.add(0, entry)
        refreshCachedMetrics()
        awardXpAndCelebrate(
            context = context,
            title = "🧠 Saved to Vault",
            subtitle = "\"${entry.title}\" indexed",
            xpEarned = 35
        )
    }

    fun togglePinNote(context: Context, id: String) {
        val idx = notes.indexOfFirst { it.id == id }
        if (idx != -1) {
            notes[idx] = notes[idx].copy(isPinned = !notes[idx].isPinned)
            persistStateAsync(context)
        }
    }

    fun deleteNotebookEntry(context: Context, id: String) {
        notes.removeAll { it.id == id }
        refreshCachedMetrics()
        persistStateAsync(context)
    }

    fun syncToGoogleCloud(context: Context) {
        syncNowToLinkedBackup(context)
    }

    // ========================================================================
    // 10. STARTER TEMPLATES FOR FIRST-TIME INSTALLS
    // ========================================================================
    private fun seedStarterIfThenRules() {
        ifThenRules.addAll(
            listOf(
                IfThenRule(
                    ifTrigger = "I feel the urge to scroll reels/shorts",
                    thenAction = "Put phone face down & launch a 2-Min Ignition sprint"
                ),
                IfThenRule(
                    ifTrigger = "I feel too tired for a full workout or study block",
                    thenAction = "Do the 2-Minute Mini-Win version instead of skipping"
                ),
                IfThenRule(
                    ifTrigger = "A task feels overwhelming or too big to start",
                    thenAction = "Write the single 60-second first step and press Ignite"
                )
            )
        )
    }

    private fun seedStarterGoals() {
        val today = LocalDate.now()
        goals.addAll(
            listOf(
                GoalItem(
                    title = "Master Cloud Architecture & Portfolio",
                    emoji = "☁️",
                    category = "Career",
                    description = "Build production labs, sharpen hands-on projects, and hit target interview readiness.",
                    deadlineIso = today.plusDays(45).toString(),
                    targetValue = 60f,
                    currentValue = 18f,
                    unit = "hrs",
                    colorHex = 0xFF38BDF8,
                    dailyLogs = listOf(
                        GoalWorkLog(
                            date = today.minusDays(1).toString(),
                            workSummary = "Configured multi-tier network architecture & documented diagrams",
                            progressDelta = 2f,
                            minutesSpent = 120
                        )
                    )
                ),
                GoalItem(
                    title = "Lean Athletic Conditioning Target",
                    emoji = "🏋️",
                    category = "Fitness",
                    description = "Consistent heavy strength sessions + sprint conditioning.",
                    deadlineIso = today.plusDays(60).toString(),
                    targetValue = 40f,
                    currentValue = 12f,
                    unit = "sessions",
                    colorHex = 0xFF34D399,
                    dailyLogs = listOf(
                        GoalWorkLog(
                            date = today.minusDays(1).toString(),
                            workSummary = "Upper body pressing progression + 15m sprint intervals",
                            progressDelta = 1f,
                            minutesSpent = 65
                        )
                    )
                )
            )
        )
    }

    private fun seedStarterTemplates() {
        val today = LocalDate.now()
        val todayStr = today.toString()

        val deepWorkLogs = mutableMapOf<String, Float>()
        for (i in 1..14) {
            if (i % 4 != 0) deepWorkLogs[today.minusDays(i.toLong()).toString()] = 90f
        }
        val h1 = Habit(
            title = "Deep Focus Sprint",
            emoji = "🚀",
            category = "Career",
            timeOfDay = TimeOfDay.MORNING,
            habitStackingCue = "After morning hydration",
            miniVersion = "Open workspace & focus for 5 mins",
            notes = "1. Phone on Do Not Disturb in another room\n2. Close all extra browser tabs\n3. Work strictly on top milestone for 45 mins",
            type = HabitType.FOCUS_TIMER,
            colorHex = 0xFF34D399,
            targetValue = 90f,
            unit = "mins",
            stepSize = 30f,
            reminderTime = "08:00",
            logs = deepWorkLogs
        )
        habits.add(h1)

        val strengthLogs = mutableMapOf<String, Float>()
        for (i in 1..14) {
            if (i % 2 == 1) strengthLogs[today.minusDays(i.toLong()).toString()] = 1f
        }
        val h2 = Habit(
            title = "Strength & Conditioning",
            emoji = "🏋️",
            category = "Fitness",
            timeOfDay = TimeOfDay.EVENING,
            habitStackingCue = "6:00 PM training ritual",
            miniVersion = "15 pushups or 5-min mobility stretch",
            notes = "• Warm-up: 5m dynamic shoulder & hip mobility\n• Heavy compound presses + rows (4 sets)\n• Finisher: 10m sprint intervals",
            type = HabitType.CHECKLIST,
            colorHex = 0xFFA855F7,
            targetValue = 1f,
            unit = "session",
            stepSize = 1f,
            reminderTime = "18:00",
            logs = strengthLogs
        )
        habits.add(h2)

        val waterLogs = mutableMapOf<String, Float>()
        for (i in 1..10) {
            waterLogs[today.minusDays(i.toLong()).toString()] = 3.0f
        }
        waterLogs[todayStr] = 1.5f
        habits.add(
            Habit(
                title = "Hydration Protocol",
                emoji = "💧",
                category = "Health",
                timeOfDay = TimeOfDay.ALL,
                habitStackingCue = "Keep 1L bottle on desk",
                miniVersion = "Drink 1 full glass of water right now",
                notes = "Keep 1L bottle filled before starting desk work and finish 3 full refills before 8 PM.",
                type = HabitType.MEASUREMENT,
                colorHex = 0xFF38BDF8,
                targetValue = 3.0f,
                unit = "Liters",
                stepSize = 0.5f,
                reminderTime = "11:00",
                logs = waterLogs
            )
        )

        val t1 = TodoTask(
            title = "Plan Top 3 High-Impact Outcomes",
            nextTinyStep = "Pin 3 items in the Execute tab",
            category = "Daily Ritual",
            priority = TodoPriority.P1_CRITICAL,
            reminderTime = "08:30",
            isRecurring = true,
            renewalStreak = 7,
            estimatedMinutes = 15,
            subTasks = listOf(
                SubTask(title = "Review goal deadlines", isDone = true),
                SubTask(title = "Protect 90m maker block")
            )
        )
        todos.addAll(
            listOf(
                t1,
                TodoTask(
                    title = "Evening Language & Reading Drill",
                    nextTinyStep = "Read just 1 page or 5 vocabulary cards",
                    category = "Growth",
                    priority = TodoPriority.P2_HIGH,
                    reminderTime = "21:00",
                    isRecurring = true,
                    renewalStreak = 10,
                    estimatedMinutes = 30
                )
            )
        )

        topThreeDate.value = todayStr
        topThreeKeys.addAll(listOf("T:${t1.id}", "H:${h1.id}", "H:${h2.id}"))

        seedStarterGoals()
        seedStarterIfThenRules()

        journals.add(
            JournalEntry(
                title = "Momentum & Daily Clarity",
                moodEmoji = "🔥",
                energyScore = 9,
                gratitudeOrWins = "Locked in a 2-minute start and finished my Top 3 Non-Negotiables.",
                dailyStory = "Keeping my workout and study notes right inside each habit card saves time and gets me moving instantly.",
                frictionOrMistakes = "Checked notifications briefly before lunch.",
                actionItems = listOf("Keep phone on Do Not Disturb during focus sprints")
            )
        )

        notes.add(
            NotebookEntry(
                category = NoteCategory.SECOND_BRAIN,
                title = "Compounding Execution Systems",
                authorOrSubtitle = "Personal Playbook",
                rating = 5,
                readingProgress = 100,
                isPinned = true,
                coverColorHex = 0xFF34D399,
                favoriteQuote = "Consistent systems outlast temporary bursts of willpower.",
                keyTakeaways = listOf(
                    "Shrink any resisted task to a 2-minute Ignition step.",
                    "Never miss twice—use a Mini-Win on low-energy days.",
                    "Win your Top 3 Non-Negotiables before touching low-impact chores."
                ),
                detailedNotes = "Reviewing distilled principles in Sanctuary Mode keeps evening study calm and focused.",
                flashcards = listOf(
                    FlashcardItem(
                        question = "What beats procrastination faster than waiting for motivation?",
                        answer = "Starting a 2-Minute Ignition sprint on the smallest physical step."
                    )
                )
            )
        )
    }
}
