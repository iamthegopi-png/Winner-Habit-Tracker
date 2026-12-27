package com.vibrant.habittracker

import android.annotation.SuppressLint
import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

// ============================================================================
// 1. HARDWARE-KEY AUTO-SNOOZE & DEFAULT GENERAL NOTIFICATION TONE CARDS
// ============================================================================
@Composable
fun HardwareAutoSnoozeControlCard(vm: HabitTrackerViewModel) {
    val context = LocalContext.current
    val prefs = vm.audioPrefs.value
    val snoozeChoices = listOf(5, 10, 15, 20, 30)

    StudioGlassCard(
        cornerRadius = 22.dp,
        accentColor = AppColors.CyberCyan,
        accentAlpha = 0.62f,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.Snooze, contentDescription = null, tint = AppColors.CyberCyan, modifier = Modifier.size(18.dp))
                Text(
                    text = "POWER / VOLUME SILENCE & AUTO-SNOOZE",
                    color = AppColors.CyberCyan,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.7.sp
                )
            }

            AudioToggleSettingRow(
                title = "🔇 Silence on Power / Volume Button",
                subtitle = "Pressing Power or Volume Up/Down instantly mutes ringing audio & vibration",
                checked = prefs.silenceOnHardwareKeys,
                onCheckedChange = {
                    vm.updateAudioPrefs(context, prefs.copy(silenceOnHardwareKeys = it))
                }
            )

            AudioToggleSettingRow(
                title = "⏰ Auto-Snooze on Power / Volume Press",
                subtitle = "Silences and rings again in ${prefs.hardwareSnoozeMinutes} mins unless you finish the item",
                checked = prefs.autoSnoozeOnHardwareKey,
                onCheckedChange = {
                    vm.updateAudioPrefs(context, prefs.copy(autoSnoozeOnHardwareKey = it))
                }
            )

            if (prefs.autoSnoozeOnHardwareKey) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "SNOOZE INTERVAL (RINGS AGAIN AFTER)",
                        color = AppColors.TextSecondary,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        snoozeChoices.forEach { mins ->
                            val selected = prefs.hardwareSnoozeMinutes == mins
                            Surface(
                                color = if (selected) AppColors.CyberCyan else AppColors.BgSurface,
                                shape = RoundedCornerShape(11.dp),
                                border = BorderStroke(
                                    width = if (selected) 1.2.dp else 0.8.dp,
                                    color = if (selected) AppColors.CyberCyan else AppColors.BorderSubtle
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .studioBounceClick {
                                        vm.setHardwareSnoozeMinutes(context, mins)
                                    }
                            ) {
                                Text(
                                    text = "${mins}m",
                                    color = if (selected) Color.Black else AppColors.TextPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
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
fun DefaultGeneralNotificationToneCard(vm: HabitTrackerViewModel) {
    val context = LocalContext.current
    val prefs = vm.audioPrefs.value
    val activeName = remember(prefs.defaultSoundUri, prefs.defaultSoundPreset) {
        LocalMediaVault.getFriendlyDisplayName(context, prefs.defaultSoundUri)
    }

    val importPhoneToneLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            vm.setDefaultGeneralSoundUri(context, it.toString())
            Toast.makeText(context, "🎵 Custom default tone saved offline!", Toast.LENGTH_SHORT).show()
        }
    }

    val systemRingtoneLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val pickedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            if (pickedUri != null) {
                vm.setDefaultGeneralSoundUri(context, pickedUri.toString())
                Toast.makeText(context, "🔔 System notification tone applied!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    StudioGlassCard(
        cornerRadius = 22.dp,
        accentColor = AppColors.ElectricViolet,
        accentAlpha = 0.65f,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = AppColors.ElectricViolet, modifier = Modifier.size(18.dp))
                    Text(
                        text = "DEFAULT GENERAL NOTIFICATION TONE",
                        color = AppColors.ElectricViolet,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.7.sp
                    )
                }

                if (prefs.defaultSoundUri.isNotBlank()) {
                    Text(
                        text = "Reset",
                        color = AppColors.CrimsonRose,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                vm.setDefaultGeneralSoundPreset(context, prefs.defaultSoundPreset)
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .background(AppColors.BgSurface)
                    .border(0.8.dp, AppColors.ElectricViolet.copy(alpha = 0.45f), RoundedCornerShape(13.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Text(
                        text = "ACTIVE GENERAL TONE",
                        color = AppColors.TextSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = activeName,
                        color = AppColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = { CelebrationSoundEngine.playDefaultGeneralSound(context) },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.ElectricViolet),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text("▶️ Play", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                }
            }

            Text(
                text = "STUDIO BUILT-IN PRESETS (TAP TO PREVIEW)",
                color = AppColors.TextSecondary,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StudioSoundPreset.entries) { preset ->
                    val active = prefs.defaultSoundUri.isBlank() && prefs.defaultSoundPreset == preset
                    Surface(
                        color = if (active) AppColors.ElectricViolet.copy(alpha = 0.24f) else AppColors.BgSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = if (active) 1.2.dp else 0.8.dp,
                            color = if (active) AppColors.ElectricViolet else AppColors.BorderSubtle
                        ),
                        modifier = Modifier.studioBounceClick {
                            vm.setDefaultGeneralSoundPreset(context, preset)
                        }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "${preset.emoji} ${preset.label}",
                                color = if (active) Color.White else AppColors.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp
                            )
                            Text(
                                text = preset.subtitle,
                                color = if (active) AppColors.ElectricViolet else AppColors.TextMuted,
                                fontSize = 9.5.sp
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { importPhoneToneLauncher.launch(arrayOf("audio/*")) },
                    border = BorderStroke(1.dp, AppColors.CyberCyan),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("🎵 Phone Audio", color = AppColors.CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        try {
                            val pickerIntent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALL)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Select General Notification Tone")
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                if (prefs.defaultSoundUri.isNotBlank()) {
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(prefs.defaultSoundUri))
                                }
                            }
                            systemRingtoneLauncher.launch(pickerIntent)
                        } catch (_: Exception) {
                            Toast.makeText(context, "Use 'Phone Audio' to pick any MP3/OGG file", Toast.LENGTH_SHORT).show()
                        }
                    },
                    border = BorderStroke(1.dp, AppColors.MintGlow),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("🔔 System Tone", color = AppColors.MintGlow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ============================================================================
// 2. STUDIO ENVIRONMENT & ALARM AUDIO CONTROL PANEL
// ============================================================================
@Composable
fun StudioEnvironmentAndAudioModal(
    vm: HabitTrackerViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val currentEnv = vm.studioEnvironment.value
    val prefs = vm.audioPrefs.value

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = AppColors.BgDeep,
            shape = RoundedCornerShape(30.dp),
            border = BorderStroke(1.2.dp, Color(currentEnv.orbPrimaryHex).copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = Color(currentEnv.orbPrimaryHex),
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "STUDIO ENVIRONMENT & AUDIO",
                                color = AppColors.TextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = "Atmospheres, default tone & hardware auto-snooze",
                                color = AppColors.TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = AppColors.TextSecondary)
                    }
                }

                // 1. Hardware Button Silence & Auto-Snooze (5/10/15/20/30m)
                HardwareAutoSnoozeControlCard(vm = vm)

                // 2. Customizable Default General Notification Tone
                DefaultGeneralNotificationToneCard(vm = vm)

                // 3. Living Studio Environments
                StudioGlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "LIVING STUDIO ENVIRONMENTS",
                            color = AppColors.TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )

                        StudioEnvironment.entries.forEach { env ->
                            val selected = currentEnv == env
                            val primary = Color(env.orbPrimaryHex)
                            val secondary = Color(env.orbSecondaryHex)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(env.topHex), Color(env.midHex))
                                        )
                                    )
                                    .border(
                                        width = if (selected) 1.5.dp else 0.8.dp,
                                        color = if (selected) primary else AppColors.BorderSubtle,
                                        shape = RoundedCornerShape(15.dp)
                                    )
                                    .clickable { vm.setStudioEnvironment(context, env) }
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(listOf(primary, secondary))),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(env.emoji, fontSize = 16.sp)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = env.label,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = env.description,
                                            color = AppColors.TextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Studio Audio Enhancements & Live Test
                StudioGlassCard(
                    cornerRadius = 22.dp,
                    accentColor = AppColors.MintGlow,
                    accentAlpha = 0.55f,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.VolumeUp, contentDescription = null, tint = AppColors.MintGlow, modifier = Modifier.size(18.dp))
                            Text(
                                text = "PRO AUDIO & ACCOUNTABILITY ENGINE",
                                color = AppColors.MintGlow,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp
                            )
                        }

                        AudioToggleSettingRow(
                            title = "🔊 Loud & Clear Crystal Boost (+7 dB)",
                            subtitle = "Amplifies imported phone tones & studio presets cleanly",
                            checked = prefs.loudBoostEnabled,
                            onCheckedChange = {
                                vm.updateAudioPrefs(context, prefs.copy(loudBoostEnabled = it))
                            }
                        )

                        AudioToggleSettingRow(
                            title = "🔥 Automatic Follow-Up Nudge (${prefs.hardwareSnoozeMinutes}m)",
                            subtitle = "Re-nudges you automatically if you ignore a reminder without finishing",
                            checked = prefs.followUpNudgeEnabled,
                            onCheckedChange = {
                                vm.updateAudioPrefs(context, prefs.copy(followUpNudgeEnabled = it))
                            }
                        )

                        AudioToggleSettingRow(
                            title = "📳 Alarm Tactile Vibration",
                            subtitle = "Rhythmic vibration paired with alarm sound (stops instantly on silence)",
                            checked = prefs.vibrateOnAlarm,
                            onCheckedChange = {
                                vm.updateAudioPrefs(context, prefs.copy(vibrateOnAlarm = it))
                            }
                        )

                        Spacer(Modifier.height(4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    ReminderScheduler.scheduleTestNotificationInSeconds(
                                        context = context,
                                        seconds = 5,
                                        customSoundUri = ""
                                    )
                                    Toast.makeText(
                                        context,
                                        "🔔 5s Alarm armed! Press Power or Volume to test silence + ${prefs.hardwareSnoozeMinutes}m auto-snooze.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AppColors.MintGlow),
                                shape = RoundedCornerShape(13.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("🔔 5s Snooze Test", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            }

                            OutlinedButton(
                                onClick = { vm.silenceActiveAlarm(context) },
                                border = BorderStroke(1.dp, AppColors.CrimsonRose),
                                shape = RoundedCornerShape(13.dp)
                            ) {
                                Text("🔇 Stop", color = AppColors.CrimsonRose, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(AppColors.BgSurface)
            .border(0.8.dp, AppColors.BorderSubtle, RoundedCornerShape(13.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        ) {
            Text(title, color = AppColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
            Text(subtitle, color = AppColors.TextSecondary, fontSize = 10.5.sp, lineHeight = 14.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

// ============================================================================
// 3. EXECUTION ENGINE MODALS (2-Min Ignition, Top-3 Picker, Obstacles, If-Then)
// ============================================================================
@Composable
fun IgnitionLockInModal(
    vm: HabitTrackerViewModel,
    onOpenFocusStudio: () -> Unit
) {
    val context = LocalContext.current
    val state = vm.ignitionState.value
    if (!state.isActive) return

    val total = state.totalSeconds.coerceAtLeast(1)
    val elapsedFraction = ((total - state.remainingSeconds).toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val formatted = String.format(
        Locale.US,
        "%02d:%02d",
        state.remainingSeconds / 60,
        state.remainingSeconds % 60
    )
    val accent = if (state.isCompletedTwoMin) AppColors.MintGlow else AppColors.CyberCyan

    Dialog(
        onDismissRequest = { vm.cancelIgnition() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        StudioGlassCard(
            cornerRadius = 30.dp,
            accentColor = accent,
            accentAlpha = 0.85f,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = if (state.isCompletedTwoMin) {
                                "🚀 MOMENTUM UNLOCKED!"
                            } else {
                                "⚡ 2-MINUTE IGNITION SPRINT"
                            },
                            color = accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(onClick = { vm.cancelIgnition() }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = AppColors.TextSecondary)
                    }
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = state.title,
                    color = AppColors.TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(14.dp))

                Box(
                    modifier = Modifier.size(198.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ExecutionIgnitionOrbCanvas(
                        progress = if (state.isCompletedTwoMin) 1f else elapsedFraction.coerceAtLeast(0.04f),
                        accentColor = accent,
                        isRunning = !state.isCompletedTwoMin,
                        modifier = Modifier.fillMaxSize()
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (state.isCompletedTwoMin) "DONE!" else formatted,
                            color = Color.White,
                            fontSize = if (state.isCompletedTwoMin) 28.sp else 36.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (state.isCompletedTwoMin) "RESISTANCE BROKEN" else "JUST START NOW",
                            color = accent,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Surface(
                    color = AppColors.BgSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(0.8.dp, AppColors.BorderHighlight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "YOUR ONLY JOB FOR 120 SECONDS",
                            color = AppColors.SolarGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.7.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = state.tinyStepHint,
                            color = AppColors.TextPrimary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                if (state.isCompletedTwoMin) {
                    Button(
                        onClick = {
                            vm.rollIgnitionIntoFocus(context, minutes = 15)
                            onOpenFocusStudio()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.CyberCyan),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Icon(Icons.Default.Timer, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Keep Going → 15m Focus Block", color = Color.Black, fontWeight = FontWeight.ExtraBold)
                    }

                    Spacer(Modifier.height(8.dp))

                    Button(
                        onClick = { vm.completeTargetFromIgnition(context, asMiniWin = false) },
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.MintGlow),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Mark Full Complete ✓", color = Color.Black, fontWeight = FontWeight.ExtraBold)
                    }

                    if (state.isHabit && state.targetId != null) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { vm.completeTargetFromIgnition(context, asMiniWin = true) },
                            border = BorderStroke(1.dp, AppColors.SolarGold),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = AppColors.SolarGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Count as 2-Min Mini-Win", color = AppColors.SolarGold, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Button(
                        onClick = { vm.completeTargetFromIgnition(context, asMiniWin = false) },
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.MintGlow),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("I Finished It Early ✓", color = Color.Black, fontWeight = FontWeight.ExtraBold)
                    }

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (state.isHabit && state.targetId != null) {
                            OutlinedButton(
                                onClick = { vm.completeTargetFromIgnition(context, asMiniWin = true) },
                                border = BorderStroke(1.dp, AppColors.SolarGold),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("⚡ Mini-Win", color = AppColors.SolarGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                vm.rollIgnitionIntoFocus(context, minutes = 15)
                                onOpenFocusStudio()
                            },
                            border = BorderStroke(1.dp, AppColors.CyberCyan),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("⏱️ 15m Focus", color = AppColors.CyberCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TopThreePickerDialog(
    vm: HabitTrackerViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val today = remember { LocalDate.now() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        StudioGlassCard(
            cornerRadius = 26.dp,
            accentColor = AppColors.SolarGold,
            accentAlpha = 0.7f,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "📌 Pick Today's Top 3",
                            color = AppColors.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Selected: ${vm.topThreeKeys.size} / 3 Non-Negotiables",
                            color = AppColors.SolarGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = AppColors.TextSecondary)
                    }
                }

                OutlinedButton(
                    onClick = { vm.autoFillTopThree(context) },
                    border = BorderStroke(1.dp, AppColors.CyberCyan),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = AppColors.CyberCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Auto-Pick Smart Top 3", color = AppColors.CyberCyan, fontWeight = FontWeight.Bold)
                }

                if (vm.habits.isNotEmpty()) {
                    Text("HABITS", color = AppColors.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                    vm.habits.forEach { h ->
                        val pinned = vm.isPinnedTopThree(h.id, isHabit = true)
                        TopThreeSelectableRow(
                            emoji = h.emoji,
                            title = h.title,
                            subtitle = if (h.isCompletedOn(today)) "Completed today ✓" else "🔥 ${h.currentStreak(today)}d streak",
                            isSelected = pinned,
                            accent = h.accentColor,
                            onClick = { vm.toggleTopThreePin(context, h.id, isHabit = true) }
                        )
                    }
                }

                if (vm.todos.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text("MISSIONS / TASKS", color = AppColors.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                    vm.todos.sortedBy { it.isCompleted }.forEach { t ->
                        val pinned = vm.isPinnedTopThree(t.id, isHabit = false)
                        TopThreeSelectableRow(
                            emoji = "🎯",
                            title = t.title,
                            subtitle = if (t.isCompleted) "Completed ✓" else "${t.priority.label} • ${t.estimatedMinutes}m",
                            isSelected = pinned,
                            accent = Color(t.priority.colorHex),
                            onClick = { vm.toggleTopThreePin(context, t.id, isHabit = false) }
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.MintGlow),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Lock In Top 3", color = Color.Black, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun TopThreeSelectableRow(
    emoji: String,
    title: String,
    subtitle: String,
    isSelected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(if (isSelected) accent.copy(alpha = 0.16f) else AppColors.BgSurface)
            .border(
                width = 0.9.dp,
                color = if (isSelected) accent else AppColors.BorderSubtle,
                shape = RoundedCornerShape(13.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Text(emoji, fontSize = 18.sp)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    color = AppColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(text = subtitle, color = AppColors.TextSecondary, fontSize = 11.sp)
            }
        }
        Icon(
            imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.Add,
            contentDescription = null,
            tint = if (isSelected) accent else AppColors.TextMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun LogObstacleFrictionDialog(
    defaultItemTitle: String,
    onDismiss: () -> Unit,
    onSave: (String, ObstacleType, String) -> Unit
) {
    var itemTitle by remember { mutableStateOf(defaultItemTitle) }
    var selectedObstacle by remember { mutableStateOf(ObstacleType.PHONE_DISTRACTION) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.BgCard,
        title = {
            Text("🔍 What Stopped You?", color = AppColors.TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = itemTitle,
                    onValueChange = { itemTitle = it },
                    label = { Text("Habit or Task") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Select the real blocker:", color = AppColors.TextSecondary, fontSize = 12.sp)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ObstacleType.entries.forEach { obs ->
                        val active = selectedObstacle == obs
                        val col = Color(obs.colorHex)
                        Surface(
                            color = if (active) col.copy(alpha = 0.20f) else AppColors.BgCardElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (active) col else AppColors.BorderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedObstacle = obs }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "${obs.emoji} ${obs.label}",
                                    color = if (active) col else AppColors.TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                if (active) {
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = "Fix: ${obs.counterStrategy}",
                                        color = AppColors.Platinum,
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Quick note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(itemTitle, selectedObstacle, note) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(selectedObstacle.colorHex))
            ) {
                Text("Log Blocker", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AddIfThenRuleDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var ifTrigger by remember { mutableStateOf("") }
    var thenAction by remember { mutableStateOf("") }

    val presets = listOf(
        "I sit down after work" to "Change into gym clothes immediately",
        "I open YouTube/Instagram" to "Close app & start a 2-Min Ignition",
        "I feel sleepy before study" to "Drink cold water & read 2 pages"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.BgCard,
        title = {
            Text("🧭 New If-Then Rule", color = AppColors.TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Pre-decide your reaction before temptation hits:",
                    color = AppColors.TextSecondary,
                    fontSize = 12.sp
                )

                OutlinedTextField(
                    value = ifTrigger,
                    onValueChange = { ifTrigger = it },
                    label = { Text("IF (Trigger / Distraction / Feeling)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = thenAction,
                    onValueChange = { thenAction = it },
                    label = { Text("THEN (Tiny 2-Minute Action)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Quick Presets (tap to fill):",
                    color = AppColors.SolarGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                presets.forEach { (presetIf, presetThen) ->
                    Surface(
                        color = AppColors.BgCardElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.7.dp, AppColors.BorderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                ifTrigger = presetIf
                                thenAction = presetThen
                            }
                    ) {
                        Text(
                            text = "IF $presetIf → THEN $presetThen",
                            color = AppColors.Platinum,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (ifTrigger.isNotBlank() && thenAction.isNotBlank()) {
                        onSave(ifTrigger, thenAction)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.MintGlow)
            ) {
                Text("Save Rule", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// ============================================================================
// 4. NOTIFICATION, BATTERY, AUTO-SNOOZE & ZERO-MERGE AUDIO SHIELD DIALOG
// ============================================================================
@SuppressLint("BatteryLife")
@Composable
fun NotificationAndBatteryShieldDialog(
    vm: HabitTrackerViewModel,
    onRequestNotifPermission: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val health = vm.notificationHealth.value
    val prefs = vm.audioPrefs.value

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        StudioGlassCard(
            cornerRadius = 26.dp,
            accentColor = if (health.allHealthy) AppColors.MintGlow else AppColors.SolarGold,
            accentAlpha = 0.8f,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🛡️ Notification & Snooze Shield",
                        color = AppColors.TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = AppColors.TextSecondary)
                    }
                }

                // Hardware Button Auto-Snooze (5/10/15/20/30m)
                HardwareAutoSnoozeControlCard(vm = vm)

                // Default General Notification Tone Picker
                DefaultGeneralNotificationToneCard(vm = vm)

                ShieldCheckItemRow(
                    title = "1. Notification Permission",
                    subtitle = if (health.notificationsGranted) "Allowed" else "Tap Fix to allow alerts",
                    isOk = health.notificationsGranted,
                    onFix = {
                        onRequestNotifPermission()
                        try {
                            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            }
                            context.startActivity(intent)
                        } catch (_: Exception) {
                        }
                    }
                )

                ShieldCheckItemRow(
                    title = "2. Exact Doze-Proof Alarms",
                    subtitle = if (health.exactAlarmsGranted) "AlarmClock priority active" else "Tap Fix to allow exact alarms",
                    isOk = health.exactAlarmsGranted,
                    onFix = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            try {
                                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                context.startActivity(intent)
                            } catch (_: Exception) {
                            }
                        }
                    }
                )

                ShieldCheckItemRow(
                    title = "3. Unrestricted Battery",
                    subtitle = if (health.batteryUnrestricted) "Protected from OS sleep" else "Tap Fix & select Unrestricted",
                    isOk = health.batteryUnrestricted,
                    onFix = {
                        try {
                            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            try {
                                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                            } catch (_: Exception) {
                            }
                        }
                    }
                )

                AudioToggleSettingRow(
                    title = "🔊 +7 dB Loudness Boost",
                    subtitle = "Crystal-clear loudness for imported phone sounds",
                    checked = prefs.loudBoostEnabled,
                    onCheckedChange = { vm.updateAudioPrefs(context, prefs.copy(loudBoostEnabled = it)) }
                )

                AudioToggleSettingRow(
                    title = "🔥 Auto Follow-Up Nudge (${prefs.hardwareSnoozeMinutes}m)",
                    subtitle = "Re-reminds you automatically if still unfinished",
                    checked = prefs.followUpNudgeEnabled,
                    onCheckedChange = { vm.updateAudioPrefs(context, prefs.copy(followUpNudgeEnabled = it)) }
                )

                Surface(
                    color = AppColors.BgCardElevated,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Armed Habit & Mission Alarms:", color = AppColors.TextSecondary, fontSize = 12.sp)
                        Text("${health.scheduledRemindersCount} Active", color = AppColors.MintGlow, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val armed = ReminderScheduler.rescheduleAllSavedAlarms(context)
                            vm.refreshNotificationHealth(context)
                            Toast.makeText(context, "🔄 Re-armed $armed alarm(s)!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, AppColors.CyberCyan)
                    ) {
                        Text("Re-Arm All", color = AppColors.CyberCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            ReminderScheduler.scheduleTestNotificationInSeconds(context, 5, "")
                            Toast.makeText(
                                context,
                                "🔔 5s Alarm armed! Press Power/Volume to test silence + ${prefs.hardwareSnoozeMinutes}m snooze.",
                                Toast.LENGTH_LONG
                            ).show()
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.MintGlow)
                    ) {
                        Text("5s Test Alarm", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ShieldCheckItemRow(
    title: String,
    subtitle: String,
    isOk: Boolean,
    onFix: () -> Unit
) {
    Surface(
        color = AppColors.BgCardElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = 0.8.dp,
            color = if (isOk) AppColors.MintGlow.copy(alpha = 0.45f) else AppColors.SolarGold.copy(alpha = 0.55f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (isOk) Icons.Default.CheckCircle else Icons.Default.Warning,
                    contentDescription = null,
                    tint = if (isOk) AppColors.MintGlow else AppColors.SolarGold,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(title, color = AppColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(subtitle, color = AppColors.TextSecondary, fontSize = 11.sp)
                }
            }

            if (!isOk) {
                Button(
                    onClick = onFix,
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.SolarGold),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text("Fix", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                }
            } else {
                Text("OK", color = AppColors.MintGlow, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            }
        }
    }
}

// ============================================================================
// 5. PER-ITEM CUSTOM AUDIO PICKER ROW
// ============================================================================
@Composable
fun CustomAudioPickerRow(
    customSoundUri: String,
    onSoundSelected: (String) -> Unit
) {
    val context = LocalContext.current
    val fileName = remember(customSoundUri) {
        CelebrationSoundEngine.getAudioFileName(context, customSoundUri)
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            val cachedLocalUri = LocalMediaVault.importAudioToPrivateVault(context, it.toString())
            onSoundSelected(cachedLocalUri)
            Toast.makeText(context, "🎵 Saved to Audio Vault & included in .zip backups!", Toast.LENGTH_SHORT).show()
        }
    }

    Surface(
        color = AppColors.ElectricViolet.copy(alpha = 0.12f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.9.dp, AppColors.ElectricViolet.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "🎵 Custom Alarm Sound (Optional Override)",
                        color = AppColors.ElectricViolet,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp
                    )
                    Text(
                        text = fileName,
                        color = AppColors.TextPrimary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (customSoundUri.isNotBlank()) {
                    IconButton(
                        onClick = {
                            CelebrationSoundEngine.stopActiveCustomSound()
                            onSoundSelected("")
                        },
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Reset sound",
                            tint = AppColors.CrimsonRose,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, AppColors.ElectricViolet),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = AppColors.ElectricViolet,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Import from Phone",
                        color = AppColors.ElectricViolet,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = {
                        CelebrationSoundEngine.playCustomOrDefaultSound(
                            context = context,
                            customSoundUri = customSoundUri,
                            isReminder = true
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.ElectricViolet),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("▶️ Test", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ============================================================================
// 6. CREATE / EDIT HABIT, GOAL, TASK, JOURNAL & NOTEBOOK DIALOGS
// ============================================================================
@Composable
fun StudioCreateOrEditHabitDialog(
    habitToEdit: Habit?,
    onDismiss: () -> Unit,
    onSave: (String?, String, String, String, TimeOfDay, String, String, String, String, HabitType, Long, Float, String, Float, String, String) -> Unit
) {
    var title by remember { mutableStateOf(habitToEdit?.title ?: "") }
    var emoji by remember { mutableStateOf(habitToEdit?.emoji ?: "⚡") }
    var category by remember { mutableStateOf(habitToEdit?.category ?: "Growth") }
    var timeOfDay by remember { mutableStateOf(habitToEdit?.timeOfDay ?: TimeOfDay.MORNING) }
    var cue by remember { mutableStateOf(habitToEdit?.habitStackingCue ?: "") }
    var miniVersion by remember { mutableStateOf(habitToEdit?.miniVersion ?: "") }
    var notes by remember { mutableStateOf(habitToEdit?.notes ?: "") }
    var photoUri by remember { mutableStateOf(habitToEdit?.photoUri ?: "") }
    var type by remember { mutableStateOf(habitToEdit?.type ?: HabitType.CHECKLIST) }
    var target by remember { mutableStateOf(habitToEdit?.targetValue?.cleanStr() ?: "1") }
    var unit by remember { mutableStateOf(habitToEdit?.unit ?: "times") }
    var step by remember { mutableStateOf(habitToEdit?.stepSize?.cleanStr() ?: "1") }
    var reminder by remember { mutableStateOf(habitToEdit?.reminderTime ?: "") }
    var customSoundUri by remember { mutableStateOf(habitToEdit?.customSoundUri ?: "") }
    var selectedColor by remember { mutableLongStateOf(habitToEdit?.colorHex ?: 0xFF34D399L) }

    val context = LocalContext.current
    val colorChoices = listOf(0xFF34D399L, 0xFFA855F7L, 0xFF38BDF8L, 0xFFF97316L, 0xFFF59E0BL, 0xFFF43F5EL)

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            photoUri = LocalMediaVault.importPhotoToPrivateVault(context, it.toString())
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.BgCard,
        title = {
            Text(
                text = if (habitToEdit == null) "Design New Habit" else "Edit Habit",
                color = AppColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = emoji,
                        onValueChange = { emoji = it },
                        label = { Text("Icon") },
                        modifier = Modifier.width(70.dp)
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Habit Name") },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("📝 Habit Notes / Routine Checklist") },
                    placeholder = { Text("Visible directly on your habit card in 1 tap") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                if (photoUri.isNotBlank()) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = Uri.parse(photoUri),
                            contentDescription = "Habit Photo Preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, AppColors.BorderHighlight, RoundedCornerShape(14.dp))
                        )
                        IconButton(
                            onClick = { photoUri = "" },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.7f))
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Remove Photo", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, AppColors.MintGlow.copy(alpha = 0.7f))
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, tint = AppColors.MintGlow, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Attach Vision / Reference Photo", color = AppColors.MintGlow, fontSize = 12.sp)
                    }
                }

                OutlinedTextField(
                    value = miniVersion,
                    onValueChange = { miniVersion = it },
                    label = { Text("⚡ 2-Min Mini-Win (Low-energy fallback)") },
                    placeholder = { Text("e.g., 15 pushups or read 1 page") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = cue,
                    onValueChange = { cue = it },
                    label = { Text("🔗 Habit Stacking Cue (Optional)") },
                    placeholder = { Text("e.g., Right after morning tea") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category (Fitness, Career, Health, Growth)") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = {
                        val initH = reminder.split(":").getOrNull(0)?.toIntOrNull() ?: 8
                        val initM = reminder.split(":").getOrNull(1)?.toIntOrNull() ?: 0
                        TimePickerDialog(
                            context,
                            { _, h, m -> reminder = String.format(Locale.US, "%02d:%02d", h, m) },
                            initH,
                            initM,
                            true
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, AppColors.CyberCyan)
                ) {
                    Icon(Icons.Default.Notifications, contentDescription = null, tint = AppColors.CyberCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (reminder.isBlank()) "Set Daily Reminder Time" else "🔔 Reminder Set: $reminder",
                        color = AppColors.CyberCyan,
                        fontSize = 12.sp
                    )
                }

                CustomAudioPickerRow(
                    customSoundUri = customSoundUri,
                    onSoundSelected = { customSoundUri = it }
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(HabitType.entries) { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(t.label, fontSize = 11.sp) }
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TimeOfDay.entries) { tod ->
                        FilterChip(
                            selected = timeOfDay == tod,
                            onClick = { timeOfDay = tod },
                            label = { Text("${tod.icon} ${tod.label}", fontSize = 11.sp) }
                        )
                    }
                }

                if (type == HabitType.MEASUREMENT || type == HabitType.FOCUS_TIMER) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = target,
                            onValueChange = { target = it },
                            label = { Text("Goal") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = step,
                            onValueChange = { step = it },
                            label = { Text("Step") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = unit,
                            onValueChange = { unit = it },
                            label = { Text("Unit") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    colorChoices.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (selectedColor == hex) 2.5.dp else 0.dp,
                                    color = Color.White,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = hex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            habitToEdit?.id,
                            title,
                            emoji,
                            category,
                            timeOfDay,
                            cue,
                            miniVersion,
                            notes,
                            photoUri,
                            type,
                            selectedColor,
                            target.toFloatOrNull() ?: 1f,
                            unit,
                            step.toFloatOrNull() ?: 1f,
                            reminder,
                            customSoundUri
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.MintGlow)
            ) {
                Text("Save Habit", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun CustomMeasurementDialog(
    habit: Habit,
    selectedDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (Float) -> Unit
) {
    var valText by remember { mutableStateOf(habit.valueOn(selectedDate).cleanStr()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.BgCard,
        title = { Text("${habit.emoji} Log ${habit.title}", color = AppColors.TextPrimary) },
        text = {
            OutlinedTextField(
                value = valText,
                onValueChange = { valText = it },
                label = { Text("Amount (${habit.unit})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(valText.toFloatOrNull() ?: 0f) },
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.MintGlow)
            ) {
                Text("Save", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun StudioCreateOrEditGoalDialog(
    goalToEdit: GoalItem?,
    onDismiss: () -> Unit,
    onSave: (String?, String, String, String, String, String, String, Float, String, Long) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(goalToEdit?.title ?: "") }
    var emoji by remember { mutableStateOf(goalToEdit?.emoji ?: "🎯") }
    var category by remember { mutableStateOf(goalToEdit?.category ?: "Career") }
    var description by remember { mutableStateOf(goalToEdit?.description ?: "") }
    var photoUri by remember { mutableStateOf(goalToEdit?.photoUri ?: "") }
    var deadlineIso by remember {
        mutableStateOf(goalToEdit?.deadlineIso ?: LocalDate.now().plusDays(30).toString())
    }
    var target by remember { mutableStateOf(goalToEdit?.targetValue?.cleanStr() ?: "100") }
    var unit by remember { mutableStateOf(goalToEdit?.unit ?: "hrs") }
    var selectedColor by remember { mutableLongStateOf(goalToEdit?.colorHex ?: 0xFF38BDF8L) }

    val colorChoices = listOf(0xFF38BDF8L, 0xFF34D399L, 0xFFA855F7L, 0xFFF97316L, 0xFFFBBF24L, 0xFFF43F5EL)

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            photoUri = LocalMediaVault.importPhotoToPrivateVault(context, it.toString())
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.BgCard,
        title = {
            Text(
                text = if (goalToEdit == null) "Set New Goal" else "Edit Goal",
                color = AppColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = emoji,
                        onValueChange = { emoji = it },
                        label = { Text("Icon") },
                        modifier = Modifier.width(70.dp)
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Goal Title") },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Why this goal matters / Plan") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                if (photoUri.isNotBlank()) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = Uri.parse(photoUri),
                            contentDescription = "Goal Vision Photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, AppColors.BorderHighlight, RoundedCornerShape(14.dp))
                        )
                        IconButton(
                            onClick = { photoUri = "" },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.7f))
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Remove Photo", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, AppColors.MintGlow.copy(alpha = 0.7f))
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, tint = AppColors.MintGlow, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Attach Goal Vision Photo", color = AppColors.MintGlow, fontSize = 12.sp)
                    }
                }

                OutlinedButton(
                    onClick = {
                        val parsed = runCatching { LocalDate.parse(deadlineIso) }
                            .getOrDefault(LocalDate.now().plusDays(30))
                        DatePickerDialog(
                            context,
                            { _, y, m, d -> deadlineIso = LocalDate.of(y, m + 1, d).toString() },
                            parsed.year,
                            parsed.monthValue - 1,
                            parsed.dayOfMonth
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, AppColors.CyberCyan)
                ) {
                    Icon(Icons.Default.DateRange, contentDescription = null, tint = AppColors.CyberCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Deadline: $deadlineIso", color = AppColors.CyberCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = target,
                        onValueChange = { target = it },
                        label = { Text("Target") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unit (hrs, %, km)") },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category (Career, Fitness, Study)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    colorChoices.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (selectedColor == hex) 2.5.dp else 0.dp,
                                    color = Color.White,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = hex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            goalToEdit?.id,
                            title,
                            emoji,
                            category,
                            description,
                            photoUri,
                            deadlineIso,
                            target.toFloatOrNull() ?: 100f,
                            unit,
                            selectedColor
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.MintGlow)
            ) {
                Text("Save Goal", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun LogDailyGoalWorkDialog(
    goal: GoalItem,
    onDismiss: () -> Unit,
    onSave: (String, Float, Int, LocalDate) -> Unit
) {
    val context = LocalContext.current
    var summary by remember { mutableStateOf("") }
    var deltaText by remember { mutableStateOf("1") }
    var minsText by remember { mutableStateOf("45") }
    var logDate by remember { mutableStateOf(LocalDate.now()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.BgCard,
        title = {
            Text("${goal.emoji} Log Daily Work", color = AppColors.TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(goal.title, color = goal.accentColor, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)

                OutlinedButton(
                    onClick = {
                        DatePickerDialog(
                            context,
                            { _, y, m, d -> logDate = LocalDate.of(y, m + 1, d) },
                            logDate.year,
                            logDate.monthValue - 1,
                            logDate.dayOfMonth
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, AppColors.BorderHighlight)
                ) {
                    Icon(Icons.Default.DateRange, contentDescription = null, tint = AppColors.Platinum, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Work Date: $logDate", color = AppColors.Platinum, fontSize = 12.sp)
                }

                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("What concrete work did you finish?") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = deltaText,
                        onValueChange = { deltaText = it },
                        label = { Text("Progress (+${goal.unit})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minsText,
                        onValueChange = { minsText = it },
                        label = { Text("Minutes") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        summary,
                        deltaText.toFloatOrNull() ?: 1f,
                        minsText.toIntOrNull() ?: 30,
                        logDate
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = goal.accentColor)
            ) {
                Text("Log Progress", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun StudioAddOrEditTodoDialog(
    taskToEdit: TodoTask?,
    onDismiss: () -> Unit,
    onSave: (String?, String, String, String, TodoPriority, String, Int, List<String>, Boolean, String) -> Unit
) {
    var title by remember { mutableStateOf(taskToEdit?.title ?: "") }
    var nextTinyStep by remember { mutableStateOf(taskToEdit?.nextTinyStep ?: "") }
    var category by remember { mutableStateOf(taskToEdit?.category ?: "Work") }
    var priority by remember { mutableStateOf(taskToEdit?.priority ?: TodoPriority.P1_CRITICAL) }
    var reminder by remember { mutableStateOf(taskToEdit?.reminderTime ?: "") }
    var customSoundUri by remember { mutableStateOf(taskToEdit?.customSoundUri ?: "") }
    var mins by remember { mutableStateOf(taskToEdit?.estimatedMinutes?.toString() ?: "25") }
    var subtasksRaw by remember {
        mutableStateOf(taskToEdit?.subTasks?.joinToString("\n") { it.title } ?: "")
    }
    var recurring by remember { mutableStateOf(taskToEdit?.isRecurring ?: true) }
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.BgCard,
        title = {
            Text(
                text = if (taskToEdit == null) "Add Mission" else "Edit Mission",
                color = AppColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Mission Title") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = nextTinyStep,
                    onValueChange = { nextTinyStep = it },
                    label = { Text("🚀 First 60-Second Step (Kills Overwhelm)") },
                    placeholder = { Text("e.g., Open file & write 3 bullet points") },
                    modifier = Modifier.fillMaxWidth()
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TodoPriority.entries) { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.label, fontSize = 11.sp) }
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            val initH = reminder.split(":").getOrNull(0)?.toIntOrNull() ?: 9
                            val initM = reminder.split(":").getOrNull(1)?.toIntOrNull() ?: 0
                            TimePickerDialog(
                                context,
                                { _, h, m -> reminder = String.format(Locale.US, "%02d:%02d", h, m) },
                                initH,
                                initM,
                                true
                            ).show()
                        },
                        border = BorderStroke(1.dp, AppColors.CyberCyan)
                    ) {
                        Text(
                            text = if (reminder.isBlank()) "🔔 Set Time" else "🔔 $reminder",
                            color = AppColors.CyberCyan,
                            fontSize = 12.sp
                        )
                    }
                }

                CustomAudioPickerRow(
                    customSoundUri = customSoundUri,
                    onSoundSelected = { customSoundUri = it }
                )

                Surface(
                    color = AppColors.MintGlow.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.9.dp, AppColors.MintGlow.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "🔄 Auto-Renew Every Day",
                                color = AppColors.MintGlow,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "Automatically resets tomorrow after completion",
                                color = AppColors.TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Switch(checked = recurring, onCheckedChange = { recurring = it })
                    }
                }

                OutlinedTextField(
                    value = subtasksRaw,
                    onValueChange = { subtasksRaw = it },
                    label = { Text("Subtasks (one per line)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            taskToEdit?.id,
                            title,
                            nextTinyStep,
                            category,
                            priority,
                            reminder,
                            mins.toIntOrNull() ?: 25,
                            subtasksRaw.lines(),
                            recurring,
                            customSoundUri
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.MintGlow)
            ) {
                Text("Save Mission", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun StudioCreateOrEditJournalDialog(
    entryToEdit: JournalEntry?,
    onDismiss: () -> Unit,
    onSave: (String?, String, String, Int, String, String, String, List<String>, List<String>, List<String>, Boolean) -> Unit
) {
    var title by remember { mutableStateOf(entryToEdit?.title ?: "") }
    var mood by remember { mutableStateOf(entryToEdit?.moodEmoji ?: "🔥") }
    var energy by remember { mutableFloatStateOf(entryToEdit?.energyScore?.toFloat() ?: 8f) }
    var wins by remember { mutableStateOf(entryToEdit?.gratitudeOrWins ?: "") }
    var story by remember { mutableStateOf(entryToEdit?.dailyStory ?: "") }
    var mistakes by remember { mutableStateOf(entryToEdit?.frictionOrMistakes ?: "") }
    var actionsRaw by remember { mutableStateOf(entryToEdit?.actionItems?.joinToString("\n") ?: "") }
    var pushToTodo by remember { mutableStateOf(entryToEdit == null) }
    val photos = remember {
        mutableStateListOf<String>().apply { entryToEdit?.photoUris?.let { addAll(it) } }
    }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 6)
    ) { uris ->
        uris.forEach { photos.add(it.toString()) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        StudioGlassCard(
            cornerRadius = 26.dp,
            accentColor = AppColors.MintGlow,
            accentAlpha = 0.55f,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (entryToEdit == null) "Log Sanctuary Reflection" else "Edit Journal Entry",
                    color = AppColors.TextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("🔥", "🌟", "😊", "🧘", "💪", "🌧️").forEach { e ->
                        FilterChip(
                            selected = mood == e,
                            onClick = { mood = e },
                            label = { Text(e, fontSize = 16.sp) }
                        )
                    }
                }

                Text(
                    text = "Energy Level: ${energy.roundToInt()}/10",
                    color = AppColors.MintGlow,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Slider(value = energy, onValueChange = { energy = it }, valueRange = 1f..10f, steps = 8)

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Headline of the Day") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = wins,
                    onValueChange = { wins = it },
                    label = { Text("Daily Wins & Gratitude") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = story,
                    onValueChange = { story = it },
                    label = { Text("Daily Activities & Reflection Story") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, AppColors.ElectricViolet)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = AppColors.ElectricViolet)
                    Spacer(Modifier.width(8.dp))
                    Text("Attach Memory Photos (${photos.size} attached)", color = AppColors.ElectricViolet)
                }

                OutlinedTextField(
                    value = mistakes,
                    onValueChange = { mistakes = it },
                    label = { Text("What went wrong / Friction?") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = actionsRaw,
                    onValueChange = { actionsRaw = it },
                    label = { Text("Actions I must take (1 per line)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = pushToTodo, onCheckedChange = { pushToTodo = it })
                    Text("Add these actions to my To-Do List", color = AppColors.TextSecondary, fontSize = 12.sp)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSave(
                                entryToEdit?.id,
                                title,
                                mood,
                                energy.roundToInt(),
                                wins,
                                story,
                                mistakes,
                                actionsRaw.lines().filter { it.isNotBlank() },
                                photos.toList(),
                                listOf("Journal"),
                                pushToTodo
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.MintGlow)
                    ) {
                        Text("Save Entry", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun StudioCreateOrEditNoteDialog(
    noteToEdit: NotebookEntry?,
    onDismiss: () -> Unit,
    onSave: (NotebookEntry) -> Unit
) {
    var category by remember { mutableStateOf(noteToEdit?.category ?: NoteCategory.BOOK_SUMMARY) }
    var title by remember { mutableStateOf(noteToEdit?.title ?: "") }
    var author by remember { mutableStateOf(noteToEdit?.authorOrSubtitle ?: "") }
    var progress by remember { mutableStateOf(noteToEdit?.readingProgress?.toString() ?: "100") }
    var quote by remember { mutableStateOf(noteToEdit?.favoriteQuote ?: "") }
    var takeaways by remember { mutableStateOf(noteToEdit?.keyTakeaways?.joinToString("\n") ?: "") }
    var notes by remember { mutableStateOf(noteToEdit?.detailedNotes ?: "") }
    var flashQ by remember { mutableStateOf(noteToEdit?.flashcards?.firstOrNull()?.question ?: "") }
    var flashA by remember { mutableStateOf(noteToEdit?.flashcards?.firstOrNull()?.answer ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.BgCard,
        title = {
            Text(
                text = if (noteToEdit == null) "Add to Vault" else "Edit Vault Note",
                color = AppColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(NoteCategory.entries) { c ->
                        FilterChip(
                            selected = category == c,
                            onClick = { category = c },
                            label = { Text(c.label, fontSize = 11.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") }
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = author,
                        onValueChange = { author = it },
                        label = { Text("Author / Topic") },
                        modifier = Modifier.weight(1f)
                    )
                    if (category == NoteCategory.BOOK_SUMMARY) {
                        OutlinedTextField(
                            value = progress,
                            onValueChange = { progress = it },
                            label = { Text("% Read") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.width(80.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = quote,
                    onValueChange = { quote = it },
                    label = { Text("Key Principle / Quote") }
                )
                OutlinedTextField(
                    value = takeaways,
                    onValueChange = { takeaways = it },
                    label = { Text("Key Takeaways (1 per line)") },
                    minLines = 2
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Detailed Summary / Notes") },
                    minLines = 3
                )
                OutlinedTextField(
                    value = flashQ,
                    onValueChange = { flashQ = it },
                    label = { Text("Flashcard Question") }
                )
                OutlinedTextField(
                    value = flashA,
                    onValueChange = { flashA = it },
                    label = { Text("Flashcard Answer") }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        val fc = if (flashQ.isNotBlank() && flashA.isNotBlank()) {
                            listOf(FlashcardItem(flashQ, flashA))
                        } else {
                            emptyList()
                        }
                        onSave(
                            NotebookEntry(
                                id = noteToEdit?.id ?: UUID.randomUUID().toString(),
                                category = category,
                                title = title,
                                authorOrSubtitle = author,
                                rating = noteToEdit?.rating ?: 5,
                                readingProgress = (progress.toIntOrNull() ?: 100).coerceIn(0, 100),
                                isPinned = noteToEdit?.isPinned ?: false,
                                coverColorHex = noteToEdit?.coverColorHex ?: 0xFFA855F7,
                                favoriteQuote = quote,
                                keyTakeaways = takeaways.lines().filter { it.isNotBlank() },
                                detailedNotes = notes,
                                flashcards = fc
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.ElectricViolet)
            ) {
                Text("Save Note", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// ============================================================================
// 7. SOOTHING FOCUS STUDIO & EXECUTION ANALYTICS
// ============================================================================
@Composable
fun FocusTimerStudioDialog(
    vm: HabitTrackerViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var mode by remember { mutableIntStateOf(0) }

    val rem = vm.focusRemainingSeconds.longValue
    val tot = vm.focusTotalSeconds.longValue.coerceAtLeast(1L)
    val progress = (rem.toFloat() / tot.toFloat()).coerceIn(0f, 1f)
    val formatted = String.format(Locale.US, "%02d:%02d", rem / 60, rem % 60)

    var breathTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(mode) {
        if (mode == 1) {
            while (true) {
                delay(1000L)
                breathTick = (breathTick + 1) % 16
            }
        }
    }

    val phaseIndex = breathTick / 4
    val breathPhase = when (phaseIndex) {
        0 -> "INHALE SLOWLY"
        1 -> "HOLD FULL"
        2 -> "EXHALE GENTLY"
        else -> "HOLD EMPTY"
    }
    val targetOrbScale = if (phaseIndex == 0 || phaseIndex == 1) 1.16f else 0.80f
    val orbScale by animateFloatAsState(
        targetValue = targetOrbScale,
        animationSpec = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
        label = "breathOrb"
    )

    Dialog(onDismissRequest = onDismiss) {
        StudioGlassCard(
            cornerRadius = 28.dp,
            accentColor = AppColors.CyberCyan,
            accentAlpha = 0.78f,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mode == 0,
                        onClick = { mode = 0 },
                        label = { Text("⏱️ Focus Timer") }
                    )
                    FilterChip(
                        selected = mode == 1,
                        onClick = { mode = 1 },
                        label = { Text("🌬️ Box Breathing") }
                    )
                }

                Spacer(Modifier.height(14.dp))

                if (mode == 0) {
                    Text(
                        text = vm.activeFocusTitle.value,
                        color = AppColors.TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(16.dp))

                    Box(modifier = Modifier.size(176.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 10.dp.toPx()
                            drawCircle(color = AppColors.BgCardElevated, style = Stroke(stroke))
                            drawArc(
                                brush = Brush.sweepGradient(
                                    listOf(AppColors.MintGlow, AppColors.CyberCyan, AppColors.ElectricViolet)
                                ),
                                startAngle = -90f,
                                sweepAngle = 360f * progress,
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = formatted,
                                color = AppColors.TextPrimary,
                                fontSize = 35.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (vm.isFocusTimerRunning.value) "FLOW ACTIVE" else "READY",
                                color = AppColors.MintGlow,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 25, 45, 60).forEach { mins ->
                            FilterChip(
                                selected = (tot / 60L) == mins.toLong(),
                                onClick = {
                                    vm.startFocusTimer(context, vm.activeFocusTitle.value, mins, vm.activeFocusHabitId.value)
                                },
                                label = { Text("${mins}m") }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = "SOOTHING AMBIENT AUDIO",
                        color = AppColors.TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AmbientSoundMode.entries.forEach { soundMode ->
                            FilterChip(
                                selected = vm.ambientSoundMode.value == soundMode,
                                onClick = { vm.setAmbientSound(soundMode) },
                                label = { Text("${soundMode.icon} ${soundMode.label}", fontSize = 11.sp) }
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = { vm.stopFocusTimer() }) { Text("Reset") }
                        Button(
                            onClick = { vm.togglePauseFocusTimer(context) },
                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.CyberCyan)
                        ) {
                            Text(
                                text = if (vm.isFocusTimerRunning.value) "Pause" else "Start",
                                color = Color.Black,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Nervous System Reset (4-4-4-4)",
                        color = AppColors.MintGlow,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Spacer(Modifier.height(22.dp))

                    Box(modifier = Modifier.size(185.dp), contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(145.dp)
                                .graphicsLayer {
                                    scaleX = orbScale
                                    scaleY = orbScale
                                }
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            AppColors.CyberCyan.copy(alpha = 0.35f),
                                            AppColors.ElectricViolet.copy(alpha = 0.14f)
                                        )
                                    )
                                )
                                .border(2.dp, AppColors.CyberCyan, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${4 - (breathTick % 4)}s",
                                    color = AppColors.TextPrimary,
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = breathPhase,
                                    color = AppColors.CyberCyan,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AmbientSoundMode.entries.forEach { soundMode ->
                            FilterChip(
                                selected = vm.ambientSoundMode.value == soundMode,
                                onClick = { vm.setAmbientSound(soundMode) },
                                label = { Text("${soundMode.icon} ${soundMode.label}", fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudioAnalyticsModal(
    vm: HabitTrackerViewModel,
    onDismiss: () -> Unit
) {
    val topBlocker = vm.cachedTopBlocker.value

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = AppColors.BgDeep,
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(0.9.dp, AppColors.BorderSubtle),
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📊 Execution Analytics",
                        color = AppColors.TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = AppColors.TextSecondary)
                    }
                }

                val best = remember(vm.habits.toList()) {
                    vm.habits.maxOfOrNull { it.bestStreak() } ?: 0
                }
                val avg = remember(vm.habits.toList()) {
                    if (vm.habits.isEmpty()) 0 else vm.habits.map { it.completionRate30Days() }.average().roundToInt()
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatBox(Modifier.weight(1f), "🔥", "$best d", "Peak Streak", AppColors.SunsetCoral)
                    StatBox(Modifier.weight(1f), "📈", "$avg%", "30d Rate", AppColors.MintGlow)
                    StatBox(
                        Modifier.weight(1f),
                        "🎯",
                        "${vm.goals.count { it.isCompleted }}/${vm.goals.size}",
                        "Goals Hit",
                        AppColors.CyberCyan
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatBox(Modifier.weight(1f), "🚀", "${vm.ignitionCompletionsTotal.intValue}", "Ignitions", AppColors.CyberCyan)
                    StatBox(Modifier.weight(1f), "🏆", "${vm.perfectTopThreeDays.intValue}", "Top-3 Wins", AppColors.SolarGold)
                    StatBox(Modifier.weight(1f), "⚡", "Lv.${vm.userLevel}", "${vm.userXp.intValue} XP", AppColors.ElectricViolet)
                }

                if (topBlocker != null) {
                    val (obs, count) = topBlocker
                    StudioGlassCard(
                        cornerRadius = 18.dp,
                        accentColor = Color(obs.colorHex),
                        accentAlpha = 0.6f,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "PRIMARY FRICTION PATTERN",
                                color = Color(obs.colorHex),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${obs.emoji} ${obs.label} (${count}x logged)",
                                color = AppColors.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(text = obs.counterStrategy, color = AppColors.TextSecondary, fontSize = 12.sp)
                        }
                    }
                }

                vm.habits.forEach { habit ->
                    StudioGlassCard(
                        cornerRadius = 18.dp,
                        accentColor = habit.accentColor,
                        accentAlpha = 0.4f,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${habit.emoji} ${habit.title}",
                                    color = AppColors.TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${habit.completionRate30Days()}% (30d)",
                                    color = habit.accentColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            GpuSixteenWeekHeatmapCanvas(habit)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatBox(
    modifier: Modifier,
    icon: String,
    value: String,
    label: String,
    accent: Color
) {
    StudioGlassCard(
        modifier = modifier,
        cornerRadius = 18.dp,
        accentColor = accent,
        accentAlpha = 0.5f
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(icon, fontSize = 20.sp)
            Spacer(Modifier.height(6.dp))
            Text(value, color = AppColors.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
            Text(label, color = accent, fontSize = 11.sp)
        }
    }
}

// ============================================================================
// 8. FULL MEDIA-BUNDLED (.ZIP) AUTO-SYNC & TIME-MACHINE RESTORE VAULT
// ============================================================================
@Composable
fun GoogleDriveBackupVaultDialog(
    vm: HabitTrackerViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isLinked = !vm.linkedAutoBackupUri.value.isNullOrBlank()
    val snapshots = vm.localSnapshots

    LaunchedEffect(Unit) {
        vm.refreshBackupStatus(context)
    }

    val linkAutoSyncLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        uri?.let { vm.linkAutoSyncBackup(context, it) }
    }

    val manualExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        uri?.let { vm.exportFullBackupToUri(context, it) }
    }

    val manualImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { vm.restoreFromExternalUri(context, it) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = AppColors.BgDeep,
            shape = RoundedCornerShape(30.dp),
            border = BorderStroke(1.2.dp, AppColors.MintGlow.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.CloudSync, contentDescription = null, tint = AppColors.MintGlow, modifier = Modifier.size(24.dp))
                        Column {
                            Text(
                                text = "FULL MEDIA AUTO-SYNC VAULT",
                                color = AppColors.TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = vm.storageHealthText.value,
                                color = AppColors.MintGlow,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = AppColors.TextSecondary)
                    }
                }

                // Live Media Vault Contents Banner
                Surface(
                    color = AppColors.ElectricViolet.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.8.dp, AppColors.ElectricViolet.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "BUNDLED IN EVERY .ZIP BACKUP",
                                color = AppColors.ElectricViolet,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            )
                            Text(
                                text = "Data + Settings + ${vm.mediaVaultSummary.value}",
                                color = AppColors.TextPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text("🎵🖼️", fontSize = 18.sp)
                    }
                }

                // 1. ZERO-FRICTION AUTOMATED CLOUD/FILE .ZIP SYNC CARD
                StudioGlassCard(
                    cornerRadius = 22.dp,
                    accentColor = if (isLinked) AppColors.MintGlow else AppColors.CyberCyan,
                    accentAlpha = 0.72f,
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
                                    text = if (isLinked) "☁️ AUTO-SYNC .ZIP LINKED ✓" else "☁️ LINK AUTOMATIC FULL BACKUP",
                                    color = if (isLinked) AppColors.MintGlow else AppColors.CyberCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.7.sp
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = if (isLinked) vm.linkedAutoBackupName.value else "Link once to Google Drive or Documents",
                                    color = AppColors.TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = vm.autoSyncStatusText.value,
                                    color = AppColors.TextSecondary,
                                    fontSize = 11.sp
                                )
                            }

                            Switch(
                                checked = vm.autoCloudSync.value,
                                onCheckedChange = {
                                    vm.autoCloudSync.value = it
                                    vm.persistStateAsync(context)
                                }
                            )
                        }

                        Text(
                            text = "Silently packs your habits, tasks, notes, preferences, uploaded notification sounds, and uploaded photos into one .zip file on every update.",
                            color = AppColors.TextSecondary,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )

                        if (!isLinked) {
                            Button(
                                onClick = { linkAutoSyncLauncher.launch("AlphaStudio_FullBackup.zip") },
                                colors = ButtonDefaults.buttonColors(containerColor = AppColors.MintGlow),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Link, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Link Auto-Sync .ZIP (Google Drive / Local)", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { vm.syncNowToLinkedBackup(context) },
                                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.MintGlow),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (vm.isSyncingCloud.value) "Syncing..." else "Sync Now",
                                        color = Color.Black,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp
                                    )
                                }
                                OutlinedButton(
                                    onClick = { vm.restoreFromLinkedBackup(context) },
                                    border = BorderStroke(1.dp, AppColors.CyberCyan),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Restore Linked", color = AppColors.CyberCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(onClick = { linkAutoSyncLauncher.launch("AlphaStudio_FullBackup.zip") }) {
                                    Text("Change Linked File", color = AppColors.Platinum, fontSize = 11.sp)
                                }
                                TextButton(onClick = { vm.unlinkAutoSyncBackup(context) }) {
                                    Icon(Icons.Default.LinkOff, contentDescription = null, tint = AppColors.CrimsonRose, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Unlink", color = AppColors.CrimsonRose, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                // 2. AUTOMATIC 7-DAY FULL MEDIA SNAPSHOTS (1-TAP INSTANT RESTORE)
                StudioGlassCard(
                    cornerRadius = 22.dp,
                    accentColor = AppColors.SolarGold,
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.History, contentDescription = null, tint = AppColors.SolarGold, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "1-TAP MEDIA SNAPSHOTS (${snapshots.size}/7)",
                                    color = AppColors.SolarGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Surface(
                                color = AppColors.SolarGold.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(9.dp),
                                border = BorderStroke(0.8.dp, AppColors.SolarGold),
                                modifier = Modifier.studioBounceClick { vm.createLocalSnapshotNow(context) }
                            ) {
                                Text(
                                    text = "+ Save Now",
                                    color = AppColors.SolarGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = "Full .zip archives created automatically each day (and before any restore), including all uploaded sounds & photos.",
                            color = AppColors.TextSecondary,
                            fontSize = 11.sp
                        )

                        if (snapshots.isEmpty()) {
                            Text(
                                text = "Tap '+ Save Now' to create your first instant restore point.",
                                color = AppColors.TextMuted,
                                fontSize = 12.sp
                            )
                        } else {
                            snapshots.forEach { snap ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(AppColors.BgSurface)
                                        .border(
                                            width = 0.8.dp,
                                            color = if (snap.isPreRestoreSafety) AppColors.MintGlow.copy(alpha = 0.45f) else AppColors.BorderSubtle,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp)
                                    ) {
                                        Text(
                                            text = snap.timestampLabel,
                                            color = AppColors.TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp
                                        )
                                        Text(
                                            text = "${snap.summary} • ${snap.sizeKb}",
                                            color = AppColors.TextSecondary,
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            color = AppColors.CyberCyan,
                                            shape = RoundedCornerShape(9.dp),
                                            modifier = Modifier.studioBounceClick {
                                                vm.restoreFromLocalSnapshot(context, snap.fileName)
                                            }
                                        ) {
                                            Text(
                                                text = "Restore",
                                                color = Color.Black,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 11.sp,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { vm.deleteLocalSnapshot(context, snap.fileName) },
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete Snapshot", tint = AppColors.TextMuted, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. MANUAL PORTABLE FULL-MEDIA TRANSFER (NEW DEVICE)
                StudioGlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "PORTABLE ARCHIVE TRANSFER (.ZIP OR LEGACY .JSON)",
                            color = AppColors.TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { manualExportLauncher.launch("AlphaStudio_v12_FullBackup.zip") },
                                border = BorderStroke(1.dp, AppColors.MintGlow),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.CloudUpload, contentDescription = null, tint = AppColors.MintGlow, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Export .ZIP", color = AppColors.MintGlow, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    manualImportLauncher.launch(arrayOf("application/zip", "application/json", "*/*"))
                                },
                                border = BorderStroke(1.dp, AppColors.CyberCyan),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.CloudDownload, contentDescription = null, tint = AppColors.CyberCyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Restore File", color = AppColors.CyberCyan, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
