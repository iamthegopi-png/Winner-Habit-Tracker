package com.vibrant.habittracker

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val resumeSignal = mutableIntStateOf(0)
    private val widgetTabRequest = mutableIntStateOf(-1)
    private val widgetIgniteRequestSignal = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = AppColors.BgDeep,
                    surface = AppColors.BgCard,
                    primary = AppColors.MintGlow,
                    secondary = AppColors.CyberCyan,
                    onBackground = AppColors.TextPrimary,
                    onSurface = AppColors.TextPrimary
                )
            ) {
                AlphaMasterpieceStudioApp(
                    resumeTick = resumeSignal.intValue,
                    requestedTab = widgetTabRequest.intValue,
                    igniteRequestSignal = widgetIgniteRequestSignal.intValue,
                    onConsumeTabRequest = { widgetTabRequest.intValue = -1 }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
        resumeSignal.intValue += 1
    }

    override fun onResume() {
        super.onResume()
        resumeSignal.intValue += 1
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            val prefs = StudioStorageManager(this).getAudioPrefs()
            if (prefs.silenceOnHardwareKeys && AlarmSoundForegroundService.isAlarmRinging) {
                AlarmSoundForegroundService.silenceFromHardwareKey(this)
                CelebrationSoundEngine.stopActiveCustomSound()
                val msg = if (prefs.autoSnoozeOnHardwareKey) {
                    "🔇 Silenced & auto-snoozed for ${prefs.hardwareSnoozeMinutes}m"
                } else {
                    "🔇 Alarm silenced"
                }
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onDestroy() {
        CelebrationSoundEngine.stopAmbientSound()
        CelebrationSoundEngine.stopActiveCustomSound()
        super.onDestroy()
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra("EXTRA_SILENCE_ON_OPEN", false)) {
            AlarmSoundForegroundService.stopActiveAlarm(this)
        }
        val tab = intent.getIntExtra("EXTRA_OPEN_TAB", -1)
        if (tab in 0..4) {
            widgetTabRequest.intValue = tab
        }
        if (intent.getBooleanExtra("EXTRA_TRIGGER_IGNITE", false)) {
            widgetIgniteRequestSignal.intValue += 1
        }
    }
}

@Composable
fun AlphaMasterpieceStudioApp(
    resumeTick: Int,
    requestedTab: Int = -1,
    igniteRequestSignal: Int = 0,
    onConsumeTabRequest: () -> Unit = {},
    vm: HabitTrackerViewModel = viewModel()
) {
    val context = LocalContext.current

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        vm.refreshNotificationHealth(context)
    }

    // 0 = Habits, 1 = Goals, 2 = Tasks, 3 = Execute Cockpit, 4 = Sanctuary
    var currentTab by remember { mutableIntStateOf(0) }
    var showSentinelModal by remember { mutableStateOf(false) }
    var showBrainWidgetStudio by remember { mutableStateOf(false) }
    var showEnvironmentStudio by remember { mutableStateOf(false) }
    var showNotificationShieldModal by remember { mutableStateOf(false) }
    var showAnalyticsSheet by remember { mutableStateOf(false) }
    var showCloudVaultModal by remember { mutableStateOf(false) }
    var showFocusTimerModal by remember { mutableStateOf(false) }
    var showHabitDialog by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<Habit?>(null) }

    LaunchedEffect(Unit) {
        vm.initializeOrRefreshFromDisk(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(resumeTick) {
        if (resumeTick > 0) {
            vm.initializeOrRefreshFromDisk(context)
        }
    }

    LaunchedEffect(requestedTab) {
        if (requestedTab in 0..4) {
            currentTab = requestedTab
            onConsumeTabRequest()
        }
    }

    LaunchedEffect(igniteRequestSignal) {
        if (igniteRequestSignal > 0) {
            vm.initializeOrRefreshFromDisk(context)
            currentTab = 3
            vm.triggerRecommendedIgnition(context)
        }
    }

    var alarmRingingNow by remember { mutableStateOf(AlarmSoundForegroundService.isAlarmRinging) }
    LaunchedEffect(Unit) {
        while (true) {
            alarmRingingNow = AlarmSoundForegroundService.isAlarmRinging
            delay(750L)
        }
    }

    val pendingTopThree = vm.cachedTopThreeSlots.value.count { !it.isDone }
    val rescueAlerts = vm.cachedRescuableHabits.value.size
    val executeBadgeCount = rescueAlerts + pendingTopThree

    Box(modifier = Modifier.fillMaxSize()) {
        LivingEnvironmentBackground(environment = vm.studioEnvironment.value)

        Scaffold(
            containerColor = Color.Transparent,
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
            topBar = {
                AlphaTitaniumTopBar(
                    vm = vm,
                    onOpenSentinelSheet = { showSentinelModal = true },
                    onOpenEnvironmentStudio = { showEnvironmentStudio = true },
                    onOpenNotifShield = {
                        vm.refreshNotificationHealth(context)
                        showNotificationShieldModal = true
                    },
                    onOpenTimer = { showFocusTimerModal = true },
                    onOpenAnalytics = { showAnalyticsSheet = true },
                    onOpenCloud = {
                        vm.refreshBackupStatus(context)
                        showCloudVaultModal = true
                    }
                )
            },
            bottomBar = {
                StudioTitaniumBottomDock(
                    currentTab = currentTab,
                    executeBadgeCount = executeBadgeCount,
                    onSelectTab = { currentTab = it }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                AnimatedVisibility(
                    visible = alarmRingingNow,
                    enter = expandVertically(tween(200)) + fadeIn(tween(200)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(150))
                ) {
                    ActiveAlarmRingingBanner(
                        snoozeMinutes = vm.audioPrefs.value.hardwareSnoozeMinutes,
                        autoSnoozeEnabled = vm.audioPrefs.value.autoSnoozeOnHardwareKey,
                        onSilence = {
                            vm.silenceActiveAlarm(context)
                            alarmRingingNow = false
                        }
                    )
                }

                AnimatedVisibility(
                    visible = vm.isFocusTimerRunning.value,
                    enter = expandVertically(tween(220)) + fadeIn(tween(220)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(150))
                ) {
                    ActiveFocusTimerBanner(
                        vm = vm,
                        onExpand = { showFocusTimerModal = true }
                    )
                }

                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = {
                        (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            scaleIn(initialScale = 0.985f, animationSpec = tween(220))) togetherWith
                            fadeOut(tween(130))
                    },
                    label = "StudioTabTransition"
                ) { tab ->
                    when (tab) {
                        0 -> StudioHabitTrackerSection(
                            vm = vm,
                            onOpenSentinelSheet = { showSentinelModal = true },
                            onOpenBrainStudio = { showBrainWidgetStudio = true },
                            onJumpToExecute = { currentTab = 3 },
                            onNewHabit = {
                                editingHabit = null
                                showHabitDialog = true
                            },
                            onEditHabit = { habit ->
                                editingHabit = habit
                                showHabitDialog = true
                            },
                            onLaunchFocusTimer = { habit ->
                                vm.startFocusTimer(
                                    context = context,
                                    title = "${habit.emoji} ${habit.title}",
                                    minutes = if (habit.type == HabitType.FOCUS_TIMER) {
                                        habit.stepSize.toInt().coerceAtLeast(15)
                                    } else {
                                        25
                                    },
                                    habitId = habit.id
                                )
                                showFocusTimerModal = true
                            }
                        )
                        1 -> StudioGoalsAchievementSection(vm = vm)
                        2 -> StudioTodoMatrixSection(
                            vm = vm,
                            onLaunchTaskTimer = { task ->
                                vm.startFocusTimer(
                                    context = context,
                                    title = "🎯 ${task.title}",
                                    minutes = task.estimatedMinutes.coerceAtLeast(10),
                                    habitId = null
                                )
                                showFocusTimerModal = true
                            }
                        )
                        3 -> StudioExecutionCockpitSection(vm = vm)
                        else -> StudioSanctuaryHubSection(vm = vm)
                    }
                }
            }
        }

        if (vm.ignitionState.value.isActive) {
            IgnitionLockInModal(
                vm = vm,
                onOpenFocusStudio = { showFocusTimerModal = true }
            )
        }

        if (showEnvironmentStudio) {
            StudioEnvironmentAndAudioModal(
                vm = vm,
                onDismiss = { showEnvironmentStudio = false }
            )
        }

        if (showBrainWidgetStudio) {
            BrainMoodWidgetStudioModal(
                vm = vm,
                onDismiss = { showBrainWidgetStudio = false }
            )
        }

        if (showNotificationShieldModal) {
            NotificationAndBatteryShieldDialog(
                vm = vm,
                onRequestNotifPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                onDismiss = { showNotificationShieldModal = false }
            )
        }

        if (showSentinelModal) {
            DarkKnightArmoryModal(
                vm = vm,
                onDismiss = { showSentinelModal = false }
            )
        }

        if (showFocusTimerModal) {
            FocusTimerStudioDialog(
                vm = vm,
                onDismiss = { showFocusTimerModal = false }
            )
        }

        if (showAnalyticsSheet) {
            StudioAnalyticsModal(
                vm = vm,
                onDismiss = { showAnalyticsSheet = false }
            )
        }

        if (showCloudVaultModal) {
            GoogleDriveBackupVaultDialog(
                vm = vm,
                onDismiss = { showCloudVaultModal = false }
            )
        }

        if (showHabitDialog) {
            StudioCreateOrEditHabitDialog(
                habitToEdit = editingHabit,
                onDismiss = {
                    CelebrationSoundEngine.stopActiveCustomSound()
                    showHabitDialog = false
                    editingHabit = null
                },
                onSave = { id, title, emoji, cat, tod, cue, miniVersion, notes, photoUri, type, col, target, unit, step, reminder, customSound ->
                    CelebrationSoundEngine.stopActiveCustomSound()
                    vm.saveOrUpdateHabit(
                        context = context,
                        existingId = id,
                        title = title,
                        emoji = emoji,
                        category = cat,
                        timeOfDay = tod,
                        cue = cue,
                        miniVersion = miniVersion,
                        notes = notes,
                        photoUri = photoUri,
                        type = type,
                        colorHex = col,
                        targetValue = target,
                        unit = unit,
                        stepSize = step,
                        reminderTime = reminder,
                        customSoundUri = customSound
                    )
                    showHabitDialog = false
                    editingHabit = null
                }
            )
        }

        AnimatedVisibility(
            visible = vm.showCelebration.value,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(300))
        ) {
            StudioFullScreenCelebrationOverlay(
                stage = vm.cachedCharacterStats.value.stage,
                title = vm.celebrationTitle.value,
                subtitle = vm.celebrationSubtitle.value,
                xpEarned = vm.celebrationXpEarned.intValue,
                level = vm.userLevel,
                rank = vm.userRankTitle,
                onDismiss = {
                    CelebrationSoundEngine.stopActiveCustomSound()
                    vm.showCelebration.value = false
                }
            )
        }
    }
}
