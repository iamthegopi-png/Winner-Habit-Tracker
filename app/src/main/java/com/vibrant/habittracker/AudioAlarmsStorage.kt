package com.vibrant.habittracker

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.database.ContentObserver
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.OpenableColumns
import android.provider.Settings
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

// ============================================================================
// 1. PERMANENT LOCAL MEDIA VAULT (Offline Audio, System Tones & Vision Photos)
// ============================================================================
object LocalMediaVault {

    fun soundsDir(context: Context): File = File(context.filesDir, "custom_sounds").apply { mkdirs() }

    fun photosDir(context: Context): File = File(context.filesDir, "vision_photos").apply { mkdirs() }

    fun getMediaCounts(context: Context): Pair<Int, Int> {
        val sounds = soundsDir(context).listFiles()?.count { it.isFile && it.length() > 0L } ?: 0
        val photos = photosDir(context).listFiles()?.count { it.isFile && it.length() > 0L } ?: 0
        return sounds to photos
    }

    fun isSystemToneUri(uriString: String): Boolean {
        return uriString.startsWith("content://settings/system/") ||
            uriString.startsWith("content://media/internal/")
    }

    fun importAudioToPrivateVault(context: Context, sourceUriString: String): String {
        if (sourceUriString.isBlank()) return ""
        if (isSystemToneUri(sourceUriString)) return sourceUriString

        if (sourceUriString.startsWith("file://")) {
            val existing = File(Uri.parse(sourceUriString).path ?: "")
            if (existing.exists() && existing.length() > 0L) return sourceUriString
        }
        return try {
            val uri = Uri.parse(sourceUriString)
            val originalName = queryDisplayName(context, uri)
                .replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .take(48)
                .ifBlank { "custom_tone.mp3" }

            val destFile = File(soundsDir(context), "${System.currentTimeMillis()}_$originalName")

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                    output.flush()
                }
            }

            if (destFile.exists() && destFile.length() > 0L) {
                Uri.fromFile(destFile).toString()
            } else {
                sourceUriString
            }
        } catch (_: Exception) {
            sourceUriString
        }
    }

    fun importPhotoToPrivateVault(context: Context, sourceUriString: String): String {
        if (sourceUriString.isBlank()) return ""
        if (sourceUriString.startsWith("file://")) {
            val existing = File(Uri.parse(sourceUriString).path ?: "")
            if (existing.exists() && existing.length() > 0L) return sourceUriString
        }
        return try {
            val uri = Uri.parse(sourceUriString)
            val destFile = File(photosDir(context), "vision_${System.currentTimeMillis()}.jpg")

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                    output.flush()
                }
            }

            if (destFile.exists() && destFile.length() > 0L) {
                Uri.fromFile(destFile).toString()
            } else {
                sourceUriString
            }
        } catch (_: Exception) {
            sourceUriString
        }
    }

    /**
     * Re-maps any file:// URI from an older device or reinstall into this device's active vault path.
     */
    fun remapLocalMediaUri(context: Context, uriStr: String): String {
        if (uriStr.isBlank() || isSystemToneUri(uriStr)) return uriStr
        if (!uriStr.startsWith("file://")) return uriStr
        return try {
            val path = Uri.parse(uriStr).path ?: return uriStr
            val fileName = File(path).name
            when {
                path.contains("/custom_sounds/") -> {
                    val target = File(soundsDir(context), fileName)
                    if (target.exists()) Uri.fromFile(target).toString() else uriStr
                }
                path.contains("/vision_photos/") -> {
                    val target = File(photosDir(context), fileName)
                    if (target.exists()) Uri.fromFile(target).toString() else uriStr
                }
                else -> uriStr
            }
        } catch (_: Exception) {
            uriStr
        }
    }

    fun getFriendlyDisplayName(context: Context, uriOrPath: String): String {
        if (uriOrPath.isBlank()) {
            val preset = StudioStorageManager(context).getAudioPrefs().defaultSoundPreset
            return "${preset.emoji} ${preset.label} (Studio Preset)"
        }
        return try {
            if (isSystemToneUri(uriOrPath)) {
                val title = RingtoneManager.getRingtone(context, Uri.parse(uriOrPath))
                    ?.getTitle(context)
                    ?.trim()
                if (!title.isNullOrBlank()) "🔔 $title (System Tone)" else "🔔 System Notification Tone"
            } else if (uriOrPath.startsWith("file://")) {
                val rawName = File(Uri.parse(uriOrPath).path ?: "").name
                val idx = rawName.indexOf('_')
                if (idx in 8..16 && idx + 1 < rawName.length) {
                    rawName.substring(idx + 1)
                } else {
                    rawName.ifBlank { "Imported Audio" }
                }
            } else {
                queryDisplayName(context, Uri.parse(uriOrPath)).ifBlank { "Imported Audio" }
            }
        } catch (_: Exception) {
            "Imported Audio"
        }
    }

    fun queryDisplayName(context: Context, uri: Uri): String {
        var name = ""
        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx != -1 && cursor.moveToFirst()) {
                    name = cursor.getString(idx) ?: ""
                }
            }
        } catch (_: Exception) {
        }
        return name
    }
}

// ============================================================================
// 2. STUDIO SOUND ENGINE (5 Presets, Global Custom Default Tone & Ambience)
// ============================================================================
object CelebrationSoundEngine {

    private var activeMediaPlayer: MediaPlayer? = null
    private var activeLoudnessEnhancer: LoudnessEnhancer? = null
    private var ambientTrack: AudioTrack? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    fun startAmbientSound(mode: AmbientSoundMode) {
        stopAmbientSound()
        if (mode == AmbientSoundMode.OFF) return

        Thread {
            try {
                val sampleRate = 16000
                val seconds = 3
                val numSamples = sampleRate * seconds
                val buffer = ShortArray(numSamples)

                if (mode == AmbientSoundMode.SOFT_RAIN) {
                    var b0 = 0.0
                    var b1 = 0.0
                    var b2 = 0.0
                    val rng = Random(42)
                    for (i in 0 until numSamples) {
                        val white = rng.nextDouble(-1.0, 1.0)
                        b0 = 0.997 * b0 + white * 0.029
                        b1 = 0.985 * b1 + white * 0.032
                        b2 = 0.950 * b2 + white * 0.048
                        val raw = (b0 + b1 + b2 + white * 0.015) * 0.30
                        buffer[i] = (raw.coerceIn(-0.6, 0.6) * Short.MAX_VALUE).toInt().toShort()
                    }
                } else {
                    for (i in 0 until numSamples) {
                        val t = i.toDouble() / sampleRate
                        val wave = 0.14 * sin(2.0 * PI * 216.0 * t) +
                            0.08 * sin(2.0 * PI * 324.0 * t) +
                            0.05 * sin(2.0 * PI * 432.0 * t)
                        buffer[i] = (wave.coerceIn(-0.6, 0.6) * Short.MAX_VALUE).toInt().toShort()
                    }
                }

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(buffer, 0, buffer.size)
                track.setLoopPoints(0, numSamples, -1)
                track.play()
                ambientTrack = track
            } catch (_: Exception) {
            }
        }.start()
    }

    fun stopAmbientSound() {
        try {
            ambientTrack?.let { track ->
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.stop()
                }
                track.release()
            }
        } catch (_: Exception) {
        } finally {
            ambientTrack = null
        }
    }

    fun getAudioFileName(context: Context, uriString: String): String {
        if (uriString.isBlank()) return "Use Global Default Tone"
        return LocalMediaVault.getFriendlyDisplayName(context, uriString)
    }

    fun playDefaultGeneralSound(context: Context) {
        val prefs = StudioStorageManager(context).getAudioPrefs()
        if (prefs.defaultSoundUri.isNotBlank()) {
            playCustomOrDefaultSound(context, prefs.defaultSoundUri, isReminder = true)
        } else {
            playPresetPreview(context, prefs.defaultSoundPreset)
        }
    }

    fun playPresetPreview(context: Context, preset: StudioSoundPreset) {
        stopActiveCustomSound()
        triggerHaptics(context, isStrong = true)
        Thread {
            var track: AudioTrack? = null
            try {
                val sampleRate = 22050
                val pcm = buildPresetAlarmPcm(preset, sampleRate = sampleRate, durationSeconds = 1.9)
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep(2000L)
            } catch (_: Exception) {
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Exception) {
                }
            }
        }.start()
    }

    fun playCustomOrDefaultSound(
        context: Context,
        customSoundUri: String,
        isReminder: Boolean = false,
        isLevelUp: Boolean = false
    ) {
        val audioPrefs = StudioStorageManager(context).getAudioPrefs()
        val effectiveUri = when {
            customSoundUri.isNotBlank() -> customSoundUri
            isReminder && audioPrefs.defaultSoundUri.isNotBlank() -> audioPrefs.defaultSoundUri
            else -> ""
        }

        if (effectiveUri.isNotBlank()) {
            try {
                stopActiveCustomSound()
                triggerHaptics(context, isStrong = true)

                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(
                                if (isReminder) AudioAttributes.USAGE_ALARM
                                else AudioAttributes.USAGE_MEDIA
                            )
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    val uri = Uri.parse(effectiveUri)
                    if (uri.scheme == "file" && uri.path != null) {
                        setDataSource(uri.path)
                    } else {
                        setDataSource(context, uri)
                    }
                    setVolume(1.0f, 1.0f)
                    prepare()
                    if (audioPrefs.loudBoostEnabled) {
                        try {
                            activeLoudnessEnhancer = LoudnessEnhancer(audioSessionId).apply {
                                setTargetGain(700)
                                enabled = true
                            }
                        } catch (_: Exception) {
                        }
                    }
                    start()
                    setOnCompletionListener { mp ->
                        try {
                            activeLoudnessEnhancer?.release()
                            activeLoudnessEnhancer = null
                            mp.release()
                        } catch (_: Exception) {
                        }
                    }
                }
                activeMediaPlayer = player

                mainHandler.postDelayed({
                    try {
                        if (activeMediaPlayer === player) {
                            stopActiveCustomSound()
                        }
                    } catch (_: Exception) {
                    }
                }, 12_000L)
                return
            } catch (_: Exception) {
            }
        }

        if (isReminder) {
            playPresetPreview(context, audioPrefs.defaultSoundPreset)
        } else {
            playCelebrationFanfare(context, isLevelUp = isLevelUp)
        }
    }

    fun stopActiveCustomSound() {
        try {
            activeLoudnessEnhancer?.release()
        } catch (_: Exception) {
        } finally {
            activeLoudnessEnhancer = null
        }
        try {
            activeMediaPlayer?.let { player ->
                if (player.isPlaying) {
                    player.stop()
                }
                player.release()
            }
        } catch (_: Exception) {
        } finally {
            activeMediaPlayer = null
        }
    }

    fun playCelebrationFanfare(context: Context, isLevelUp: Boolean = false) {
        triggerHaptics(context, isStrong = isLevelUp)
        val notes = if (isLevelUp) {
            listOf(
                Triple(523.25, 0.00, 0.36),
                Triple(659.25, 0.07, 0.36),
                Triple(783.99, 0.14, 0.42),
                Triple(1046.50, 0.21, 0.60),
                Triple(1318.51, 0.30, 0.70)
            )
        } else {
            listOf(
                Triple(587.33, 0.00, 0.30),
                Triple(739.99, 0.07, 0.35),
                Triple(880.00, 0.14, 0.40),
                Triple(1174.66, 0.21, 0.65)
            )
        }
        playSynthesizedSequence(
            notes = notes,
            durationSeconds = if (isLevelUp) 1.15 else 0.90,
            useAlarmUsage = false
        )
    }

    fun playMotivationalReminderSound(context: Context) {
        playDefaultGeneralSound(context)
    }

    fun playIgnitionStartSound(context: Context) {
        triggerHaptics(context, isStrong = false)
        val notes = listOf(
            Triple(392.00, 0.00, 0.20),
            Triple(523.25, 0.06, 0.26),
            Triple(783.99, 0.13, 0.36)
        )
        playSynthesizedSequence(notes = notes, durationSeconds = 0.55, useAlarmUsage = false)
    }

    fun playIgnitionCompleteSound(context: Context) {
        triggerHaptics(context, isStrong = true)
        val notes = listOf(
            Triple(523.25, 0.00, 0.28),
            Triple(659.25, 0.07, 0.32),
            Triple(783.99, 0.14, 0.38),
            Triple(1046.50, 0.22, 0.65)
        )
        playSynthesizedSequence(notes = notes, durationSeconds = 0.95, useAlarmUsage = false)
    }

    fun playMiniWinSound(context: Context) {
        triggerHaptics(context, isStrong = false)
        val notes = listOf(
            Triple(587.33, 0.00, 0.24),
            Triple(880.00, 0.08, 0.40)
        )
        playSynthesizedSequence(notes = notes, durationSeconds = 0.52, useAlarmUsage = false)
    }

    fun playStreakRescueSound(context: Context) {
        triggerHaptics(context, isStrong = true)
        val notes = listOf(
            Triple(440.00, 0.00, 0.25),
            Triple(554.37, 0.08, 0.30),
            Triple(659.25, 0.16, 0.36),
            Triple(880.00, 0.24, 0.62)
        )
        playSynthesizedSequence(notes = notes, durationSeconds = 0.92, useAlarmUsage = false)
    }

    fun buildPresetAlarmPcm(
        preset: StudioSoundPreset,
        sampleRate: Int = 22050,
        durationSeconds: Double = 2.4
    ): ShortArray {
        val notes: List<Triple<Double, Double, Double>> = when (preset) {
            StudioSoundPreset.AURORA_CRYSTAL -> listOf(
                Triple(523.25, 0.00, 0.42),
                Triple(659.25, 0.09, 0.44),
                Triple(783.99, 0.18, 0.48),
                Triple(1046.50, 0.29, 0.68),
                Triple(783.99, 1.12, 0.38),
                Triple(1046.50, 1.22, 0.45),
                Triple(1318.51, 1.33, 0.85)
            )
            StudioSoundPreset.TITANIUM_PULSE -> listOf(
                Triple(880.00, 0.00, 0.18),
                Triple(1174.66, 0.16, 0.22),
                Triple(880.00, 0.48, 0.18),
                Triple(1174.66, 0.64, 0.26),
                Triple(1318.51, 1.10, 0.22),
                Triple(1567.98, 1.28, 0.55)
            )
            StudioSoundPreset.ZEN_BOWL -> listOf(
                Triple(528.00, 0.00, 1.45),
                Triple(264.00, 0.02, 1.55),
                Triple(792.00, 0.18, 1.25),
                Triple(528.00, 1.25, 1.05)
            )
            StudioSoundPreset.APEX_FANFARE -> listOf(
                Triple(440.00, 0.00, 0.28),
                Triple(554.37, 0.10, 0.30),
                Triple(659.25, 0.20, 0.34),
                Triple(880.00, 0.32, 0.62),
                Triple(659.25, 1.08, 0.26),
                Triple(880.00, 1.20, 0.34),
                Triple(1108.73, 1.34, 0.85)
            )
            StudioSoundPreset.SOFT_HORIZON -> listOf(
                Triple(392.00, 0.00, 0.55),
                Triple(493.88, 0.16, 0.58),
                Triple(587.33, 0.32, 0.68),
                Triple(783.99, 0.52, 0.90),
                Triple(587.33, 1.30, 0.70)
            )
        }

        val decayRate = when (preset) {
            StudioSoundPreset.ZEN_BOWL -> 1.65
            StudioSoundPreset.SOFT_HORIZON -> 2.15
            StudioSoundPreset.TITANIUM_PULSE -> 4.20
            else -> 2.85
        }
        val harmonic2 = if (preset == StudioSoundPreset.ZEN_BOWL) 0.18 else 0.34
        val harmonic3 = if (preset == StudioSoundPreset.TITANIUM_PULSE) 0.22 else 0.12

        val numSamples = (sampleRate * durationSeconds).toInt()
        val buffer = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            var sample = 0.0
            for ((freq, start, dur) in notes) {
                if (t >= start && t <= start + dur) {
                    val localT = t - start
                    val attack = (localT / 0.012).coerceAtMost(1.0)
                    val decay = exp(-decayRate * localT)
                    val wave = sin(2.0 * PI * freq * localT) +
                        harmonic2 * sin(2.0 * PI * freq * 2.0 * localT) +
                        harmonic3 * sin(2.0 * PI * freq * 3.0 * localT)
                    sample += wave * attack * decay * 0.44
                }
            }
            buffer[i] = (sample.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
        }
        return buffer
    }

    private fun playSynthesizedSequence(
        notes: List<Triple<Double, Double, Double>>,
        durationSeconds: Double,
        useAlarmUsage: Boolean
    ) {
        Thread {
            var track: AudioTrack? = null
            try {
                val sampleRate = 22050
                val numSamples = (sampleRate * durationSeconds).toInt()
                val buffer = ShortArray(numSamples)
                val gain = if (useAlarmUsage) 0.42 else 0.28

                for (i in 0 until numSamples) {
                    val t = i.toDouble() / sampleRate
                    var sample = 0.0
                    for ((freq, start, dur) in notes) {
                        if (t >= start && t <= start + dur) {
                            val localT = t - start
                            val attack = (localT / 0.012).coerceAtMost(1.0)
                            val decay = exp(-3.4 * localT)
                            val wave = sin(2.0 * PI * freq * localT) +
                                0.32 * sin(2.0 * PI * freq * 2.0 * localT)
                            sample += wave * attack * decay * gain
                        }
                    }
                    buffer[i] = (sample.coerceIn(-0.96, 0.96) * Short.MAX_VALUE).toInt().toShort()
                }

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(
                                if (useAlarmUsage) AudioAttributes.USAGE_ALARM
                                else AudioAttributes.USAGE_MEDIA
                            )
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(buffer, 0, buffer.size)
                track.play()
                Thread.sleep((durationSeconds * 1000).toLong() + 80)
            } catch (_: Exception) {
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Exception) {
                }
            }
        }.start()
    }

    private fun triggerHaptics(context: Context, isStrong: Boolean) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                manager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            val timings = if (isStrong) {
                longArrayOf(0, 35, 30, 55, 30, 90)
            } else {
                longArrayOf(0, 28, 30, 50)
            }
            val amps = if (isStrong) {
                intArrayOf(0, 175, 0, 210, 0, 255)
            } else {
                intArrayOf(0, 145, 0, 220)
            }
            vibrator.vibrate(VibrationEffect.createWaveform(timings, amps, -1))
        } catch (_: Exception) {
        }
    }
}

// ============================================================================
// 3. STUDIO FOREGROUND ALARM SERVICE (Power/Volume Auto-Snooze + Zero Merging)
// ============================================================================
class AlarmSoundForegroundService : Service() {

    companion object {
        const val CHANNEL_ID_SILENT_ALARM = "alpha_studio_silent_host_v10"
        const val ACTION_START_ALARM = "com.vibrant.habittracker.ACTION_START_ALARM"
        const val ACTION_STOP_ALARM = "com.vibrant.habittracker.ACTION_STOP_ALARM"
        const val ACTION_HARDWARE_KEY_SILENCE_SNOOZE = "com.vibrant.habittracker.ACTION_HW_SILENCE_SNOOZE"

        @Volatile
        var isAlarmRinging: Boolean = false
            private set

        fun stopActiveAlarm(context: Context) {
            try {
                val stopIntent = Intent(context, AlarmSoundForegroundService::class.java).apply {
                    action = ACTION_STOP_ALARM
                }
                context.startService(stopIntent)
            } catch (_: Exception) {
                try {
                    context.stopService(Intent(context, AlarmSoundForegroundService::class.java))
                } catch (_: Exception) {
                }
            }
        }

        fun silenceFromHardwareKey(context: Context) {
            try {
                val intent = Intent(context, AlarmSoundForegroundService::class.java).apply {
                    action = ACTION_HARDWARE_KEY_SILENCE_SNOOZE
                }
                context.startService(intent)
            } catch (_: Exception) {
                stopActiveAlarm(context)
            }
        }
    }

    private var mediaPlayer: MediaPlayer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var synthTrack: AudioTrack? = null
    private var vibrator: Vibrator? = null
    private var audioManager: AudioManager? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private var hardwareSilenceReceiver: BroadcastReceiver? = null
    private var volumeObserver: ContentObserver? = null
    private var initialAlarmVol: Int = -1
    private var initialMusicVol: Int = -1
    private var initialRingVol: Int = -1
    private var startedAtMillis: Long = 0L

    // Active alarm context for Power/Volume Auto-Snooze
    private var activeNotifId: Int = 1001
    private var activeItemId: String = ""
    private var activeTitle: String = ""
    private var activeIsHabit: Boolean = true
    private var activeCustomSoundUri: String = ""
    @Volatile
    private var hardwareKeyHandled: Boolean = false

    private val handler = Handler(Looper.getMainLooper())
    private val autoTimeoutRunnable = Runnable {
        stopAudioAndService(dismissNotification = false)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_ALARM -> {
                stopAudioAndService(dismissNotification = true)
                return START_NOT_STICKY
            }
            ACTION_HARDWARE_KEY_SILENCE_SNOOZE -> {
                handleHardwareKeySilenceAndSnooze()
                return START_NOT_STICKY
            }
        }

        val itemId = intent?.getStringExtra("EXTRA_ID") ?: UUID.randomUUID().toString()
        val title = intent?.getStringExtra("EXTRA_TITLE") ?: "Time to Execute!"
        val quote = intent?.getStringExtra("EXTRA_QUOTE") ?: "Start with just 2 minutes right now."
        val itemCustomSoundUri = intent?.getStringExtra("EXTRA_SOUND_URI") ?: ""
        val isHabit = intent?.getBooleanExtra("EXTRA_IS_HABIT", true) ?: true
        val isNudge = intent?.getBooleanExtra("EXTRA_IS_NUDGE", false) ?: false

        releasePlaybackOnly()
        handler.removeCallbacks(autoTimeoutRunnable)

        val audioPrefs = StudioStorageManager(this).getAudioPrefs()
        val notifId = itemId.hashCode().let { if (it == 0) 1001 else it }

        activeNotifId = notifId
        activeItemId = itemId
        activeTitle = title
        activeIsHabit = isHabit
        activeCustomSoundUri = itemCustomSoundUri
        hardwareKeyHandled = false

        ensureSilentAlarmChannel()
        val notification = buildStudioAlarmNotification(
            notifId = notifId,
            itemId = itemId,
            title = title,
            quote = quote,
            customSoundUri = itemCustomSoundUri,
            isHabit = isHabit,
            isNudge = isNudge,
            snoozeMinutes = audioPrefs.hardwareSnoozeMinutes,
            autoSnoozeOnHwKey = audioPrefs.autoSnoozeOnHardwareKey
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    notifId,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(notifId, notification)
            }
        } catch (_: Exception) {
            try {
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(notifId, notification)
            } catch (_: Exception) {
            }
        }

        acquireWakeLock()
        startedAtMillis = System.currentTimeMillis()
        isAlarmRinging = true

        if (audioPrefs.silenceOnHardwareKeys) {
            registerHardwareSilenceListeners()
        }

        val resolvedUri = itemCustomSoundUri.ifBlank { audioPrefs.defaultSoundUri }
        startLoudAudioPlayback(
            resolvedUri = resolvedUri,
            fallbackPreset = audioPrefs.defaultSoundPreset,
            loudBoostEnabled = audioPrefs.loudBoostEnabled
        )
        if (audioPrefs.vibrateOnAlarm) {
            startAlarmVibration()
        }

        handler.postDelayed(autoTimeoutRunnable, 40_000L)
        return START_NOT_STICKY
    }

    private fun handleHardwareKeySilenceAndSnooze() {
        if (hardwareKeyHandled) return
        hardwareKeyHandled = true

        val prefs = StudioStorageManager(this).getAudioPrefs()
        val shouldAutoSnooze = prefs.autoSnoozeOnHardwareKey && activeItemId.isNotBlank()
        val snoozeMins = prefs.hardwareSnoozeMinutes.coerceIn(1, 120)

        // Immediately silence sound & vibration
        val savedItemId = activeItemId
        val savedTitle = activeTitle
        val savedIsHabit = activeIsHabit
        val savedSound = activeCustomSoundUri
        val savedNotifId = activeNotifId

        stopAudioAndService(dismissNotification = shouldAutoSnooze)

        if (shouldAutoSnooze) {
            ReminderScheduler.scheduleSnoozeMinutes(
                context = applicationContext,
                itemId = savedItemId,
                title = savedTitle,
                isHabit = savedIsHabit,
                customSoundUri = savedSound,
                minutes = snoozeMins
            )
            postSilentSnoozedStatusNotification(
                notifId = savedNotifId,
                itemId = savedItemId,
                title = savedTitle,
                isHabit = savedIsHabit,
                snoozeMins = snoozeMins
            )
        }
    }

    private fun postSilentSnoozedStatusNotification(
        notifId: Int,
        itemId: String,
        title: String,
        isHabit: Boolean,
        snoozeMins: Int
    ) {
        try {
            ensureSilentAlarmChannel()
            val nextTime = LocalTime.now().plusMinutes(snoozeMins.toLong())
                .format(DateTimeFormatter.ofPattern("hh:mm a"))

            val openAppPending = PendingIntent.getActivity(
                this,
                notifId + 410,
                Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val markDonePending = PendingIntent.getBroadcast(
                this,
                notifId + 420,
                Intent(this, AlarmControlReceiver::class.java).apply {
                    action = AlarmControlReceiver.ACTION_MARK_DONE
                    putExtra("EXTRA_ID", itemId)
                    putExtra("EXTRA_TITLE", title)
                    putExtra("EXTRA_IS_HABIT", isHabit)
                    putExtra("EXTRA_NOTIF_ID", notifId)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val cancelSnoozePending = PendingIntent.getBroadcast(
                this,
                notifId + 430,
                Intent(this, AlarmControlReceiver::class.java).apply {
                    action = AlarmControlReceiver.ACTION_CANCEL_SNOOZE
                    putExtra("EXTRA_ID", itemId)
                    putExtra("EXTRA_NOTIF_ID", notifId)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val builder = NotificationCompat.Builder(this, CHANNEL_ID_SILENT_ALARM)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("⏰ Snoozed (${snoozeMins}m): $title")
                .setContentText("Silenced. Will ring again at $nextTime unless completed.")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setSound(null)
                .setVibrate(longArrayOf(0L))
                .setSilent(true)
                .setAutoCancel(true)
                .setContentIntent(openAppPending)
                .addAction(0, "✕ Cancel Snooze", cancelSnoozePending)

            if (itemId != "alpha_test_alarm") {
                builder.addAction(0, "✓ Mark Done", markDonePending)
            }

            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(notifId, builder.build())
        } catch (_: Exception) {
        }
    }

    private fun ensureSilentAlarmChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = nm.getNotificationChannel(CHANNEL_ID_SILENT_ALARM)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID_SILENT_ALARM,
                    "Alpha Studio Alarms (Managed Audio)",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Silent OS channel so your custom habit & task audio plays cleanly without merging with system sounds"
                    setSound(null, null)
                    enableVibration(false)
                    setBypassDnd(true)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    private fun buildStudioAlarmNotification(
        notifId: Int,
        itemId: String,
        title: String,
        quote: String,
        customSoundUri: String,
        isHabit: Boolean,
        isNudge: Boolean,
        snoozeMinutes: Int,
        autoSnoozeOnHwKey: Boolean
    ): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("EXTRA_SILENCE_ON_OPEN", true)
        }
        val contentPending = PendingIntent.getActivity(
            this,
            notifId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val swipeSilenceIntent = Intent(this, AlarmControlReceiver::class.java).apply {
            action = AlarmControlReceiver.ACTION_SILENCE
            putExtra("EXTRA_NOTIF_ID", notifId)
        }
        val swipeSilencePending = PendingIntent.getBroadcast(
            this,
            notifId + 101,
            swipeSilenceIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markDoneIntent = Intent(this, AlarmControlReceiver::class.java).apply {
            action = AlarmControlReceiver.ACTION_MARK_DONE
            putExtra("EXTRA_ID", itemId)
            putExtra("EXTRA_TITLE", title)
            putExtra("EXTRA_IS_HABIT", isHabit)
            putExtra("EXTRA_NOTIF_ID", notifId)
        }
        val markDonePending = PendingIntent.getBroadcast(
            this,
            notifId + 202,
            markDoneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(this, AlarmControlReceiver::class.java).apply {
            action = AlarmControlReceiver.ACTION_SNOOZE
            putExtra("EXTRA_ID", itemId)
            putExtra("EXTRA_TITLE", title)
            putExtra("EXTRA_IS_HABIT", isHabit)
            putExtra("EXTRA_SOUND_URI", customSoundUri)
            putExtra("EXTRA_SNOOZE_MINS", snoozeMinutes)
            putExtra("EXTRA_NOTIF_ID", notifId)
        }
        val snoozePending = PendingIntent.getBroadcast(
            this,
            notifId + 303,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prefix = when {
            isNudge -> "🔥 Snoozed / Follow-Up"
            isHabit -> "⚡ Alpha Habit"
            else -> "🎯 Alpha Mission"
        }

        val hwHint = if (autoSnoozeOnHwKey) {
            "Press Volume / Power to silence & auto-snooze ${snoozeMinutes}m, or swipe to dismiss."
        } else {
            "Press Volume / Power button or swipe to silence."
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_ID_SILENT_ALARM)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("$prefix: $title")
            .setContentText(quote)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$quote\n$hwHint")
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(null)
            .setVibrate(longArrayOf(0L))
            .setSilent(true)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .setDeleteIntent(swipeSilencePending)
            .addAction(0, "🔇 Silence", swipeSilencePending)
            .addAction(0, "⏰ ${snoozeMinutes}m", snoozePending)

        if (itemId != "alpha_test_alarm") {
            builder.addAction(0, "✓ Done", markDonePending)
        }

        return builder.build()
    }

    private fun startLoudAudioPlayback(
        resolvedUri: String,
        fallbackPreset: StudioSoundPreset,
        loudBoostEnabled: Boolean
    ) {
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        requestAlarmAudioFocus()

        if (resolvedUri.isNotBlank()) {
            try {
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    val uri = Uri.parse(resolvedUri)
                    if (uri.scheme == "file" && uri.path != null) {
                        setDataSource(uri.path)
                    } else {
                        setDataSource(this@AlarmSoundForegroundService, uri)
                    }
                    isLooping = true
                    setVolume(1.0f, 1.0f)
                    prepare()
                    if (loudBoostEnabled) {
                        try {
                            loudnessEnhancer = LoudnessEnhancer(audioSessionId).apply {
                                setTargetGain(700)
                                enabled = true
                            }
                        } catch (_: Exception) {
                        }
                    }
                    start()
                }
                mediaPlayer = player
                return
            } catch (_: Exception) {
            }
        }

        Thread {
            try {
                val sampleRate = 22050
                val pcm = CelebrationSoundEngine.buildPresetAlarmPcm(
                    preset = fallbackPreset,
                    sampleRate = sampleRate,
                    durationSeconds = 2.4
                )
                if (!isAlarmRinging) return@Thread

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.setLoopPoints(0, pcm.size, -1)
                if (loudBoostEnabled) {
                    try {
                        loudnessEnhancer = LoudnessEnhancer(track.audioSessionId).apply {
                            setTargetGain(650)
                            enabled = true
                        }
                    } catch (_: Exception) {
                    }
                }
                if (isAlarmRinging) {
                    track.play()
                    synthTrack = track
                } else {
                    track.release()
                }
            } catch (_: Exception) {
            }
        }.start()
    }

    private fun requestAlarmAudioFocus() {
        try {
            val am = audioManager ?: return
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                .setAudioAttributes(attrs)
                .setAcceptsDelayedFocusGain(false)
                .setWillPauseWhenDucked(false)
                .build()
            audioFocusRequest = req
            am.requestAudioFocus(req)
        } catch (_: Exception) {
        }
    }

    private fun startAlarmVibration() {
        try {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            val pattern = longArrayOf(0, 320, 240, 320, 620)
            val amps = intArrayOf(0, 230, 0, 255, 0)
            vibrator?.vibrate(VibrationEffect.createWaveform(pattern, amps, 0))
        } catch (_: Exception) {
        }
    }

    private fun registerHardwareSilenceListeners() {
        unregisterHardwareSilenceListeners()
        val am = audioManager ?: (getSystemService(Context.AUDIO_SERVICE) as AudioManager)
        initialAlarmVol = am.getStreamVolume(AudioManager.STREAM_ALARM)
        initialMusicVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        initialRingVol = am.getStreamVolume(AudioManager.STREAM_RING)

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (System.currentTimeMillis() - startedAtMillis < 380L) return
                when (intent.action) {
                    Intent.ACTION_SCREEN_OFF,
                    "android.media.VOLUME_CHANGED_ACTION" -> {
                        handleHardwareKeySilenceAndSnooze()
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction("android.media.VOLUME_CHANGED_ACTION")
        }
        try {
            ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
            hardwareSilenceReceiver = receiver
        } catch (_: Exception) {
        }

        val observer = object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean) {
                if (System.currentTimeMillis() - startedAtMillis < 400L) return
                try {
                    val curAlarm = am.getStreamVolume(AudioManager.STREAM_ALARM)
                    val curMusic = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                    val curRing = am.getStreamVolume(AudioManager.STREAM_RING)
                    if (curAlarm != initialAlarmVol || curMusic != initialMusicVol || curRing != initialRingVol) {
                        handleHardwareKeySilenceAndSnooze()
                    }
                } catch (_: Exception) {
                }
            }
        }
        try {
            contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, observer)
            volumeObserver = observer
        } catch (_: Exception) {
        }
    }

    private fun unregisterHardwareSilenceListeners() {
        hardwareSilenceReceiver?.let {
            try {
                unregisterReceiver(it)
            } catch (_: Exception) {
            }
        }
        hardwareSilenceReceiver = null

        volumeObserver?.let {
            try {
                contentResolver.unregisterContentObserver(it)
            } catch (_: Exception) {
            }
        }
        volumeObserver = null
    }

    private fun acquireWakeLock() {
        try {
            releaseWakeLock()
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AlphaStudio:AlarmPlayWakeLock")
            wakeLock?.acquire(45_000L)
        } catch (_: Exception) {
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {
        } finally {
            wakeLock = null
        }
    }

    private fun releasePlaybackOnly() {
        isAlarmRinging = false
        try {
            loudnessEnhancer?.release()
        } catch (_: Exception) {
        } finally {
            loudnessEnhancer = null
        }
        try {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }
        try {
            synthTrack?.let {
                if (it.playState == AudioTrack.PLAYSTATE_PLAYING) it.stop()
                it.release()
            }
        } catch (_: Exception) {
        } finally {
            synthTrack = null
        }
        try {
            vibrator?.cancel()
        } catch (_: Exception) {
        }
        try {
            audioFocusRequest?.let { audioManager?.abandonAudioFocusRequest(it) }
        } catch (_: Exception) {
        } finally {
            audioFocusRequest = null
        }
    }

    private fun stopAudioAndService(dismissNotification: Boolean) {
        handler.removeCallbacks(autoTimeoutRunnable)
        unregisterHardwareSilenceListeners()
        releasePlaybackOnly()
        releaseWakeLock()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(
                    if (dismissNotification) STOP_FOREGROUND_REMOVE else STOP_FOREGROUND_DETACH
                )
            } else {
                @Suppress("DEPRECATION")
                stopForeground(dismissNotification)
            }
        } catch (_: Exception) {
        }
        stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacks(autoTimeoutRunnable)
        unregisterHardwareSilenceListeners()
        releasePlaybackOnly()
        releaseWakeLock()
        super.onDestroy()
    }
}

// ============================================================================
// 4. NOTIFICATION ACTION, SNOOZE & SWIPE-TO-SILENCE RECEIVER
// ============================================================================
class AlarmControlReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_SILENCE = "com.vibrant.habittracker.ACTION_ALARM_SILENCE"
        const val ACTION_SNOOZE = "com.vibrant.habittracker.ACTION_ALARM_SNOOZE"
        const val ACTION_CANCEL_SNOOZE = "com.vibrant.habittracker.ACTION_ALARM_CANCEL_SNOOZE"
        const val ACTION_MARK_DONE = "com.vibrant.habittracker.ACTION_ALARM_MARK_DONE"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val notifId = intent.getIntExtra("EXTRA_NOTIF_ID", -1)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        when (intent.action) {
            ACTION_SILENCE -> {
                AlarmSoundForegroundService.stopActiveAlarm(context)
                if (notifId != -1) nm.cancel(notifId)
            }

            ACTION_CANCEL_SNOOZE -> {
                val itemId = intent.getStringExtra("EXTRA_ID") ?: ""
                if (itemId.isNotBlank()) {
                    ReminderScheduler.cancelSnoozeAndNudge(context, itemId)
                }
                if (notifId != -1) nm.cancel(notifId)
                Toast.makeText(context, "✕ Snooze cancelled", Toast.LENGTH_SHORT).show()
            }

            ACTION_SNOOZE -> {
                AlarmSoundForegroundService.stopActiveAlarm(context)
                if (notifId != -1) nm.cancel(notifId)
                val itemId = intent.getStringExtra("EXTRA_ID") ?: return
                val title = intent.getStringExtra("EXTRA_TITLE") ?: "Reminder"
                val isHabit = intent.getBooleanExtra("EXTRA_IS_HABIT", true)
                val soundUri = intent.getStringExtra("EXTRA_SOUND_URI") ?: ""
                val defaultMins = StudioStorageManager(context).getAudioPrefs().hardwareSnoozeMinutes
                val mins = intent.getIntExtra("EXTRA_SNOOZE_MINS", defaultMins).coerceIn(1, 120)
                ReminderScheduler.scheduleSnoozeMinutes(context, itemId, title, isHabit, soundUri, minutes = mins)
                Toast.makeText(context, "⏰ Snoozed \"$title\" for ${mins} mins", Toast.LENGTH_SHORT).show()
            }

            ACTION_MARK_DONE -> {
                AlarmSoundForegroundService.stopActiveAlarm(context)
                if (notifId != -1) nm.cancel(notifId)
                val itemId = intent.getStringExtra("EXTRA_ID") ?: return
                val title = intent.getStringExtra("EXTRA_TITLE") ?: "Item"
                val isHabit = intent.getBooleanExtra("EXTRA_IS_HABIT", true)
                ReminderScheduler.cancelSnoozeAndNudge(context, itemId)

                val storage = StudioStorageManager(context)
                val ok = if (isHabit) {
                    storage.markHabitCompletedFromNotification(itemId)
                } else {
                    storage.markTaskCompletedFromNotification(itemId)
                }
                if (ok) {
                    ProWidgetPinHelper.updateAllAppWidgets(context)
                    CelebrationSoundEngine.playMiniWinSound(context)
                    Toast.makeText(context, "✓ Completed \"$title\"!", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}

// ============================================================================
// 5. DOZE-PROOF ALARM SCHEDULER, SNOOZE ENGINE & BOOT AUTO-RECOVERY
// ============================================================================
object ReminderScheduler {

    private val motivationalQuotes = listOf(
        "Don't negotiate—start a 2-Minute Ignition right now.",
        "Low energy? Do the 2-Minute Mini-Win version to keep your streak unbroken.",
        "Finish your Top 3 Non-Negotiables first. Everything else is a bonus.",
        "Action creates motivation. Knock out the first 120 seconds now."
    )

    fun scheduleReminder(
        context: Context,
        itemId: String,
        title: String,
        timeStr: String,
        isHabit: Boolean,
        isRecurring: Boolean = isHabit,
        customSoundUri: String = ""
    ) {
        if (timeStr.isBlank() || !timeStr.contains(":")) {
            cancelReminder(context, itemId)
            return
        }
        try {
            val parts = timeStr.split(":")
            val hour = parts[0].trim().toInt().coerceIn(0, 23)
            val minute = parts[1].trim().toInt().coerceIn(0, 59)

            var targetDateTime = LocalDateTime.of(LocalDate.now(), LocalTime.of(hour, minute))
            if (!targetDateTime.isAfter(LocalDateTime.now())) {
                targetDateTime = targetDateTime.plusDays(1)
            }
            val triggerMillis = targetDateTime
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()

            scheduleExactMillis(
                context = context,
                requestCode = itemId.hashCode(),
                itemId = itemId,
                title = title,
                timeStr = timeStr,
                isHabit = isHabit,
                isRecurring = isRecurring,
                isNudge = false,
                customSoundUri = customSoundUri,
                triggerMillis = triggerMillis
            )
        } catch (_: Exception) {
        }
    }

    fun scheduleSnoozeMinutes(
        context: Context,
        itemId: String,
        title: String,
        isHabit: Boolean,
        customSoundUri: String,
        minutes: Int = 15
    ) {
        val triggerMillis = System.currentTimeMillis() + (minutes.coerceIn(1, 120) * 60_000L)
        scheduleExactMillis(
            context = context,
            requestCode = ("snooze_$itemId").hashCode(),
            itemId = itemId,
            title = title,
            timeStr = "",
            isHabit = isHabit,
            isRecurring = false,
            isNudge = true,
            customSoundUri = customSoundUri,
            triggerMillis = triggerMillis
        )
    }

    fun scheduleFollowUpNudge(
        context: Context,
        itemId: String,
        title: String,
        isHabit: Boolean,
        customSoundUri: String,
        minutesLater: Int = 15
    ) {
        val triggerMillis = System.currentTimeMillis() + (minutesLater * 60_000L)
        scheduleExactMillis(
            context = context,
            requestCode = ("nudge_$itemId").hashCode(),
            itemId = itemId,
            title = title,
            timeStr = "",
            isHabit = isHabit,
            isRecurring = false,
            isNudge = true,
            customSoundUri = customSoundUri,
            triggerMillis = triggerMillis
        )
    }

    fun cancelFollowUpNudge(context: Context, itemId: String) {
        cancelSnoozeAndNudge(context, itemId)
    }

    fun cancelSnoozeAndNudge(context: Context, itemId: String) {
        try {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            listOf("nudge_$itemId", "snooze_$itemId").forEach { key ->
                val pi = PendingIntent.getBroadcast(
                    context,
                    key.hashCode(),
                    Intent(context, MotivationReminderReceiver::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                am.cancel(pi)
            }
        } catch (_: Exception) {
        }
    }

    fun scheduleTestNotificationInSeconds(
        context: Context,
        seconds: Int = 5,
        customSoundUri: String = ""
    ) {
        val triggerMillis = System.currentTimeMillis() + (seconds * 1000L)
        scheduleExactMillis(
            context = context,
            requestCode = "alpha_test_alarm".hashCode(),
            itemId = "alpha_test_alarm",
            title = "Studio Alarm & Auto-Snooze Test",
            timeStr = "",
            isHabit = true,
            isRecurring = false,
            isNudge = false,
            customSoundUri = customSoundUri,
            triggerMillis = triggerMillis
        )
    }

    private fun scheduleExactMillis(
        context: Context,
        requestCode: Int,
        itemId: String,
        title: String,
        timeStr: String,
        isHabit: Boolean,
        isRecurring: Boolean,
        isNudge: Boolean,
        customSoundUri: String,
        triggerMillis: Long
    ) {
        val intent = Intent(context, MotivationReminderReceiver::class.java).apply {
            putExtra("EXTRA_ID", itemId)
            putExtra("EXTRA_TITLE", title)
            putExtra("EXTRA_TIME", timeStr)
            putExtra("EXTRA_IS_HABIT", isHabit)
            putExtra("EXTRA_IS_RECURRING", isRecurring)
            putExtra("EXTRA_IS_NUDGE", isNudge)
            putExtra("EXTRA_SOUND_URI", customSoundUri)
            putExtra("EXTRA_QUOTE", motivationalQuotes.random())
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showAppIntent = PendingIntent.getActivity(
            context,
            requestCode + 7,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

        try {
            if (canExact) {
                val info = AlarmManager.AlarmClockInfo(triggerMillis, showAppIntent)
                alarmManager.setAlarmClock(info, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
        } catch (_: Exception) {
        }
    }

    fun rescheduleAllSavedAlarms(context: Context): Int {
        val storage = StudioStorageManager(context)
        var count = 0

        storage.loadHabitsOnly().forEach { habit ->
            if (habit.reminderTime.isNotBlank()) {
                scheduleReminder(
                    context = context,
                    itemId = habit.id,
                    title = habit.title,
                    timeStr = habit.reminderTime,
                    isHabit = true,
                    isRecurring = true,
                    customSoundUri = habit.customSoundUri
                )
                count++
            }
        }

        storage.loadTasksOnly().forEach { task ->
            if (task.reminderTime.isNotBlank() && (!task.isCompleted || task.isRecurring)) {
                scheduleReminder(
                    context = context,
                    itemId = task.id,
                    title = task.title,
                    timeStr = task.reminderTime,
                    isHabit = false,
                    isRecurring = task.isRecurring,
                    customSoundUri = task.customSoundUri
                )
                count++
            }
        }
        return count
    }

    fun cancelReminder(context: Context, itemId: String) {
        try {
            val intent = Intent(context, MotivationReminderReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                itemId.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pendingIntent)
            cancelSnoozeAndNudge(context, itemId)
        } catch (_: Exception) {
        }
    }

    fun checkHealth(context: Context): NotificationHealthStatus {
        val notifOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val exactOk = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val batteryOk = powerManager.isIgnoringBatteryOptimizations(context.packageName)

        val storage = StudioStorageManager(context)
        val habitReminders = storage.loadHabitsOnly().count { it.reminderTime.isNotBlank() }
        val taskReminders = storage.loadTasksOnly().count {
            it.reminderTime.isNotBlank() && (!it.isCompleted || it.isRecurring)
        }

        return NotificationHealthStatus(
            notificationsGranted = notifOk,
            exactAlarmsGranted = exactOk,
            batteryUnrestricted = batteryOk,
            scheduledRemindersCount = habitReminders + taskReminders
        )
    }
}

class MotivationReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()

        Thread {
            var wakeLock: PowerManager.WakeLock? = null
            try {
                val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AlphaHabit:ReminderDispatch")
                wakeLock.acquire(10_000L)

                val id = intent.getStringExtra("EXTRA_ID") ?: UUID.randomUUID().toString()
                val title = intent.getStringExtra("EXTRA_TITLE") ?: "Time to Execute!"
                val quote = intent.getStringExtra("EXTRA_QUOTE") ?: "Start with just 2 minutes right now."
                val timeStr = intent.getStringExtra("EXTRA_TIME") ?: ""
                val customSoundUri = intent.getStringExtra("EXTRA_SOUND_URI") ?: ""
                val isHabit = intent.getBooleanExtra("EXTRA_IS_HABIT", true)
                val isRecurring = intent.getBooleanExtra("EXTRA_IS_RECURRING", isHabit)
                val isNudge = intent.getBooleanExtra("EXTRA_IS_NUDGE", false)

                val storage = StudioStorageManager(context)

                // If snoozed or follow-up nudge fires AFTER the user already finished the item, stay quiet!
                if (isNudge && id != "alpha_test_alarm" && storage.isItemCompletedToday(id, isHabit)) {
                    return@Thread
                }

                val serviceIntent = Intent(context, AlarmSoundForegroundService::class.java).apply {
                    action = AlarmSoundForegroundService.ACTION_START_ALARM
                    putExtra("EXTRA_ID", id)
                    putExtra("EXTRA_TITLE", title)
                    putExtra("EXTRA_QUOTE", quote)
                    putExtra("EXTRA_SOUND_URI", customSoundUri)
                    putExtra("EXTRA_IS_HABIT", isHabit)
                    putExtra("EXTRA_IS_NUDGE", isNudge)
                }

                try {
                    ContextCompat.startForegroundService(context, serviceIntent)
                } catch (_: Exception) {
                    CelebrationSoundEngine.playCustomOrDefaultSound(context, customSoundUri, isReminder = true)
                }

                val audioPrefs = storage.getAudioPrefs()
                if (!isNudge && id != "alpha_test_alarm" && audioPrefs.followUpNudgeEnabled) {
                    ReminderScheduler.scheduleFollowUpNudge(
                        context = context,
                        itemId = id,
                        title = title,
                        isHabit = isHabit,
                        customSoundUri = customSoundUri,
                        minutesLater = audioPrefs.hardwareSnoozeMinutes
                    )
                }

                BrainMoodWidgetProvider.updateAllBrainWidgets(context)

                if (isRecurring && timeStr.isNotBlank()) {
                    ReminderScheduler.scheduleReminder(
                        context = context,
                        itemId = id,
                        title = title,
                        timeStr = timeStr,
                        isHabit = isHabit,
                        isRecurring = true,
                        customSoundUri = customSoundUri
                    )
                }
            } catch (_: Exception) {
            } finally {
                try {
                    if (wakeLock?.isHeld == true) wakeLock.release()
                } catch (_: Exception) {
                }
                pendingResult.finish()
            }
        }.start()
    }
}

class BootAndAlarmRescheduleReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        Thread {
            try {
                ReminderScheduler.rescheduleAllSavedAlarms(context)
                ProWidgetPinHelper.updateAllAppWidgets(context)
            } catch (_: Exception) {
            } finally {
                pendingResult.finish()
            }
        }.start()
    }
}

// ============================================================================
// 6. FULL MEDIA-BUNDLED (.ZIP) AUTOMATIC BACKUP, SNAPSHOTS & ATOMIC DATA CENTER
// ============================================================================
data class RestoredBundleResult(
    val jsonContent: String,
    val restoredSoundsCount: Int,
    val restoredPhotosCount: Int
)

class StudioStorageManager(private val context: Context) {

    private val prefs = context.getSharedPreferences("aura_studio_vault_v2", Context.MODE_PRIVATE)
    private val primaryVaultFile = File(context.filesDir, "alpha_studio_vault_v10.json")
    private val backupVaultFile = File(context.filesDir, "alpha_studio_vault_v10.bak")
    private val tempVaultFile = File(context.filesDir, "alpha_studio_vault_v10.tmp")
    private val snapshotsDir = File(context.filesDir, "auto_snapshots")

    private val legacyV9File = File(context.filesDir, "alpha_studio_vault_v9.json")
    private val legacyV9Bak = File(context.filesDir, "alpha_studio_vault_v9.bak")
    private val legacyV8File = File(context.filesDir, "alpha_studio_vault_v8.json")

    companion object {
        private val fileIoLock = Any()
    }

    fun saveFullState(
        xp: Int,
        streakShields: Int,
        claimedQuests: Set<String> = emptySet(),
        unlockedTrophyIds: Set<String> = emptySet(),
        topThreeDate: String = LocalDate.now().toString(),
        topThreeKeys: List<String> = emptyList(),
        ignitionCompletionsTotal: Int = 0,
        perfectTopThreeDays: Int = 0,
        frictionLogs: List<FrictionLog> = emptyList(),
        ifThenRules: List<IfThenRule> = emptyList(),
        studioEnvironment: StudioEnvironment = StudioEnvironment.AUTO_LIVING_SKY,
        audioPrefs: StudioAudioPrefs = StudioAudioPrefs(),
        googleEmail: String?,
        autoBackup: Boolean,
        readingTheme: SanctuaryReadingTheme = SanctuaryReadingTheme.WARM_SEPIA,
        readingFontScale: Float = 1.0f,
        brainWidgetColorPref: BrainWidgetColorPref = BrainWidgetColorPref.AUTO_DYNAMIC,
        widgetSurfaceStyle: WidgetSurfaceStyle = WidgetSurfaceStyle.VIVID_STUDIO,
        habits: List<Habit>,
        todos: List<TodoTask>,
        goals: List<GoalItem>,
        journals: List<JournalEntry>,
        notes: List<NotebookEntry>
    ): String {
        val root = serializeToJson(
            xp = xp,
            streakShields = streakShields,
            claimedQuests = claimedQuests,
            unlockedTrophyIds = unlockedTrophyIds,
            topThreeDate = topThreeDate,
            topThreeKeys = topThreeKeys,
            ignitionCompletionsTotal = ignitionCompletionsTotal,
            perfectTopThreeDays = perfectTopThreeDays,
            frictionLogs = frictionLogs,
            ifThenRules = ifThenRules,
            habits = habits,
            todos = todos,
            goals = goals,
            journals = journals,
            notes = notes
        )

        val compactJson = root.toString()
        writeJsonAtomically(compactJson)

        val nowFormatted = LocalDateTime.now()
            .format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a"))

        prefs.edit()
            .putString("google_email", googleEmail)
            .putBoolean("auto_backup", autoBackup)
            .putString("reading_theme", readingTheme.name)
            .putFloat("reading_font_scale", readingFontScale)
            .putString("brain_widget_color_pref", brainWidgetColorPref.name)
            .putString("widget_surface_style", widgetSurfaceStyle.name)
            .putString("studio_environment", studioEnvironment.name)
            .putBoolean("audio_loud_boost", audioPrefs.loudBoostEnabled)
            .putBoolean("audio_hw_silence", audioPrefs.silenceOnHardwareKeys)
            .putBoolean("audio_hw_auto_snooze", audioPrefs.autoSnoozeOnHardwareKey)
            .putInt("audio_hw_snooze_mins", audioPrefs.hardwareSnoozeMinutes)
            .putBoolean("audio_followup_nudge", audioPrefs.followUpNudgeEnabled)
            .putBoolean("audio_vibrate_alarm", audioPrefs.vibrateOnAlarm)
            .putString("audio_default_uri", audioPrefs.defaultSoundUri)
            .putString("audio_default_preset", audioPrefs.defaultSoundPreset.name)
            .putString("last_saved_time", nowFormatted)
            .apply()

        // 1. Automatic Daily Local Media-Bundled .ZIP Snapshot
        saveLocalSnapshot(compactJson, forceManual = false, isPreRestoreSafety = false)

        // 2. Smooth Automated Background Sync to Linked Google Drive / Local .ZIP File
        if (autoBackup && !getLinkedAutoBackupUri().isNullOrBlank()) {
            syncToLinkedBackupFile(compactJson)
        }

        ProWidgetPinHelper.updateAllAppWidgets(context)
        return compactJson
    }

    // --- MEDIA-BUNDLED .ZIP EXPORT & RESTORE ENGINE (SOUNDS + PHOTOS + PREFS + DATA) ---
    private fun serializeStudioPrefsJson(): String {
        val audio = getAudioPrefs()
        return JSONObject().apply {
            put("reading_theme", getReadingTheme().name)
            put("reading_font_scale", getReadingFontScale().toDouble())
            put("brain_widget_color_pref", getBrainWidgetColorPref().name)
            put("widget_surface_style", getWidgetSurfaceStyle().name)
            put("studio_environment", getStudioEnvironment().name)
            put("audio_loud_boost", audio.loudBoostEnabled)
            put("audio_hw_silence", audio.silenceOnHardwareKeys)
            put("audio_hw_auto_snooze", audio.autoSnoozeOnHardwareKey)
            put("audio_hw_snooze_mins", audio.hardwareSnoozeMinutes)
            put("audio_followup_nudge", audio.followUpNudgeEnabled)
            put("audio_vibrate_alarm", audio.vibrateOnAlarm)
            put("audio_default_uri", audio.defaultSoundUri)
            put("audio_default_preset", audio.defaultSoundPreset.name)
        }.toString()
    }

    private fun applyRestoredStudioPrefsJson(prefsJson: String) {
        try {
            val o = JSONObject(prefsJson)
            val rawDefaultAudio = o.optString("audio_default_uri", "")
            val remappedDefaultAudio = LocalMediaVault.remapLocalMediaUri(context, rawDefaultAudio)
            prefs.edit()
                .putString("reading_theme", o.optString("reading_theme", "WARM_SEPIA"))
                .putFloat("reading_font_scale", o.optDouble("reading_font_scale", 1.0).toFloat())
                .putString("brain_widget_color_pref", o.optString("brain_widget_color_pref", "AUTO_DYNAMIC"))
                .putString("widget_surface_style", o.optString("widget_surface_style", "VIVID_STUDIO"))
                .putString("studio_environment", o.optString("studio_environment", "AUTO_LIVING_SKY"))
                .putBoolean("audio_loud_boost", o.optBoolean("audio_loud_boost", true))
                .putBoolean("audio_hw_silence", o.optBoolean("audio_hw_silence", true))
                .putBoolean("audio_hw_auto_snooze", o.optBoolean("audio_hw_auto_snooze", true))
                .putInt("audio_hw_snooze_mins", o.optInt("audio_hw_snooze_mins", 15))
                .putBoolean("audio_followup_nudge", o.optBoolean("audio_followup_nudge", true))
                .putBoolean("audio_vibrate_alarm", o.optBoolean("audio_vibrate_alarm", true))
                .putString("audio_default_uri", remappedDefaultAudio)
                .putString("audio_default_preset", o.optString("audio_default_preset", "AURORA_CRYSTAL"))
                .apply()
        } catch (_: Exception) {
        }
    }

    fun writeMediaBundleZipToFile(destFile: File, jsonContent: String): Boolean {
        synchronized(fileIoLock) {
            return try {
                val tmpZip = File(context.cacheDir, "staging_backup_${System.currentTimeMillis()}.zip")
                FileOutputStream(tmpZip).use { fos ->
                    ZipOutputStream(BufferedOutputStream(fos)).use { zos ->
                        writeBundleEntriesToZip(zos, jsonContent)
                    }
                }
                Files.move(tmpZip.toPath(), destFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun exportFullMediaBundleToUri(uri: Uri, jsonContent: String): Boolean {
        synchronized(fileIoLock) {
            val tmpZip = File(context.cacheDir, "export_bundle_${System.currentTimeMillis()}.zip")
            return try {
                FileOutputStream(tmpZip).use { fos ->
                    ZipOutputStream(BufferedOutputStream(fos)).use { zos ->
                        writeBundleEntriesToZip(zos, jsonContent)
                    }
                }
                val stream = try {
                    context.contentResolver.openOutputStream(uri, "wt")
                } catch (_: Exception) {
                    context.contentResolver.openOutputStream(uri)
                } ?: return false

                stream.use { out ->
                    if (out is FileOutputStream) {
                        try {
                            out.channel.truncate(0L)
                        } catch (_: Exception) {
                        }
                    }
                    FileInputStream(tmpZip).use { input ->
                        input.copyTo(out)
                    }
                    out.flush()
                }
                true
            } catch (_: Exception) {
                false
            } finally {
                try {
                    tmpZip.delete()
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun writeBundleEntriesToZip(zos: ZipOutputStream, jsonContent: String) {
        // 1. Core vault_state.json
        zos.putNextEntry(ZipEntry("vault_state.json"))
        zos.write(jsonContent.toByteArray(Charsets.UTF_8))
        zos.closeEntry()

        // 2. App preferences (themes, default tone, auto-snooze minutes, widget style)
        zos.putNextEntry(ZipEntry("studio_prefs.json"))
        zos.write(serializeStudioPrefsJson().toByteArray(Charsets.UTF_8))
        zos.closeEntry()

        // 3. All uploaded notification audio files
        LocalMediaVault.soundsDir(context).listFiles()
            ?.filter { it.isFile && it.length() > 0L }
            ?.forEach { audioFile ->
                try {
                    zos.putNextEntry(ZipEntry("media/custom_sounds/${audioFile.name}"))
                    FileInputStream(audioFile).use { it.copyTo(zos) }
                    zos.closeEntry()
                } catch (_: Exception) {
                }
            }

        // 4. All uploaded Habit, Goal & Journal photos
        LocalMediaVault.photosDir(context).listFiles()
            ?.filter { it.isFile && it.length() > 0L }
            ?.forEach { photoFile ->
                try {
                    zos.putNextEntry(ZipEntry("media/vision_photos/${photoFile.name}"))
                    FileInputStream(photoFile).use { it.copyTo(zos) }
                    zos.closeEntry()
                } catch (_: Exception) {
                }
            }
    }

    fun restoreBundleFromUri(uri: Uri): RestoredBundleResult? {
        val tempFile = File(context.cacheDir, "restore_incoming_${System.currentTimeMillis()}.bin")
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                    output.flush()
                }
            } ?: return null
            restoreBundleFromFile(tempFile)
        } catch (_: Exception) {
            null
        } finally {
            try {
                tempFile.delete()
            } catch (_: Exception) {
            }
        }
    }

    fun restoreBundleFromFile(sourceFile: File): RestoredBundleResult? {
        if (!sourceFile.exists() || sourceFile.length() < 2L) return null
        return try {
            val header = ByteArray(2)
            FileInputStream(sourceFile).use { it.read(header) }
            val isZip = header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()

            if (!isZip) {
                // Backward-compatible restore for legacy .json backups
                val text = sourceFile.readText(Charsets.UTF_8)
                JSONObject(text)
                return RestoredBundleResult(text, restoredSoundsCount = 0, restoredPhotosCount = 0)
            }

            var vaultJson: String? = null
            var prefsJson: String? = null
            var soundsRestored = 0
            var photosRestored = 0

            val soundsFolder = LocalMediaVault.soundsDir(context)
            val photosFolder = LocalMediaVault.photosDir(context)

            ZipInputStream(BufferedInputStream(FileInputStream(sourceFile))).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val name = entry.name
                    if (!entry.isDirectory) {
                        when {
                            name == "vault_state.json" -> {
                                vaultJson = readZipEntryText(zis)
                            }
                            name == "studio_prefs.json" -> {
                                prefsJson = readZipEntryText(zis)
                            }
                            name.startsWith("media/custom_sounds/") -> {
                                val safeName = File(name).name
                                if (safeName.isNotBlank() && !safeName.contains("..")) {
                                    val dest = File(soundsFolder, safeName)
                                    FileOutputStream(dest).use { out ->
                                        zis.copyTo(out)
                                        out.flush()
                                    }
                                    soundsRestored++
                                }
                            }
                            name.startsWith("media/vision_photos/") -> {
                                val safeName = File(name).name
                                if (safeName.isNotBlank() && !safeName.contains("..")) {
                                    val dest = File(photosFolder, safeName)
                                    FileOutputStream(dest).use { out ->
                                        zis.copyTo(out)
                                        out.flush()
                                    }
                                    photosRestored++
                                }
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            val finalJson = vaultJson ?: return null
            JSONObject(finalJson)
            prefsJson?.let { applyRestoredStudioPrefsJson(it) }

            RestoredBundleResult(
                jsonContent = finalJson,
                restoredSoundsCount = soundsRestored,
                restoredPhotosCount = photosRestored
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun readZipEntryText(zis: ZipInputStream): String {
        val baos = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var read: Int
        while (zis.read(buf).also { read = it } != -1) {
            baos.write(buf, 0, read)
        }
        return baos.toString(Charsets.UTF_8.name())
    }

    // --- SMOOTH AUTOMATED LINKED BACKUP (GOOGLE DRIVE / DOCUMENTS .ZIP PERSISTENT URI) ---
    fun getLinkedAutoBackupUri(): String? = prefs.getString("linked_auto_backup_uri", null)

    fun getLinkedAutoBackupName(): String =
        prefs.getString("linked_auto_backup_name", "Not linked yet") ?: "Not linked yet"

    fun getLastAutoSyncStatus(): String =
        prefs.getString("last_auto_sync_status", "Local Atomic Vault Active") ?: "Local Atomic Vault Active"

    fun setLinkedAutoBackupUri(uri: Uri?): Boolean {
        if (uri == null) {
            prefs.edit()
                .remove("linked_auto_backup_uri")
                .putString("linked_auto_backup_name", "Not linked yet")
                .putString("last_auto_sync_status", "Unlinked • Local Media Snapshots Active")
                .apply()
            return true
        }
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (_: Exception) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
        }
        val displayName = LocalMediaVault.queryDisplayName(context, uri)
            .ifBlank { "AlphaStudio_FullBackup.zip" }

        prefs.edit()
            .putString("linked_auto_backup_uri", uri.toString())
            .putString("linked_auto_backup_name", displayName)
            .apply()
        return true
    }

    fun syncToLinkedBackupFile(jsonContent: String): Boolean {
        val uriStr = getLinkedAutoBackupUri() ?: return false
        val uri = Uri.parse(uriStr)
        val ok = exportFullMediaBundleToUri(uri, jsonContent)
        val nowTime = LocalTime.now().format(DateTimeFormatter.ofPattern("hh:mm a"))
        val (sCount, pCount) = LocalMediaVault.getMediaCounts(context)
        val status = if (ok) {
            "✓ Auto-Synced at $nowTime ($sCount sounds, $pCount photos)"
        } else {
            "⚠️ Linked file unavailable — tap Re-Link"
        }
        prefs.edit().putString("last_auto_sync_status", status).apply()
        return ok
    }

    fun restoreFromLinkedBackupFile(): RestoredBundleResult? {
        val uriStr = getLinkedAutoBackupUri() ?: return null
        return restoreBundleFromUri(Uri.parse(uriStr))
    }

    // --- AUTOMATIC 7-DAY ROLLING LOCAL .ZIP SNAPSHOTS (WITH SOUNDS + PHOTOS) ---
    fun saveLocalSnapshot(
        jsonContent: String,
        forceManual: Boolean = false,
        isPreRestoreSafety: Boolean = false
    ): Boolean {
        synchronized(fileIoLock) {
            return try {
                snapshotsDir.mkdirs()
                val todayTag = LocalDate.now().toString()
                val existingToday = snapshotsDir.listFiles()
                    ?.any { it.name.startsWith("daily_$todayTag") } == true

                if (!forceManual && !isPreRestoreSafety && existingToday) {
                    return true
                }

                val prefix = when {
                    isPreRestoreSafety -> "safety"
                    forceManual -> "manual"
                    else -> "daily"
                }
                val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss"))
                val outFile = File(snapshotsDir, "${prefix}_${stamp}.zip")
                val ok = writeMediaBundleZipToFile(outFile, jsonContent)
                if (!ok) return false

                val allFiles = snapshotsDir.listFiles()
                    ?.filter { it.isFile && (it.name.endsWith(".zip") || it.name.endsWith(".json")) }
                    ?.sortedByDescending { it.lastModified() }
                    ?: emptyList()
                allFiles.drop(7).forEach { old ->
                    try {
                        old.delete()
                    } catch (_: Exception) {
                    }
                }
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun listLocalSnapshots(): List<BackupSnapshotInfo> {
        synchronized(fileIoLock) {
            if (!snapshotsDir.exists()) return emptyList()
            val files = snapshotsDir.listFiles()
                ?.filter { it.isFile && (it.name.endsWith(".zip") || it.name.endsWith(".json")) }
                ?.sortedByDescending { it.lastModified() }
                ?: return emptyList()

            val fmt = DateTimeFormatter.ofPattern("dd MMM, hh:mm a")
            return files.mapNotNull { file ->
                try {
                    val (jsonText, mediaCount) = if (file.name.endsWith(".zip")) {
                        inspectZipSnapshotMetadata(file)
                    } else {
                        file.readText(Charsets.UTF_8) to 0
                    }
                    if (jsonText.isNullOrBlank()) return@mapNotNull null

                    val root = JSONObject(jsonText)
                    val hCount = root.optJSONArray("habits")?.length() ?: 0
                    val tCount = root.optJSONArray("todos")?.length() ?: 0
                    val gCount = root.optJSONArray("goals")?.length() ?: 0
                    val dt = Instant.ofEpochMilli(file.lastModified())
                        .atZone(ZoneId.systemDefault())
                        .toLocalDateTime()
                    val labelPrefix = when {
                        file.name.startsWith("safety_") -> "🛡️ Pre-Restore • "
                        file.name.startsWith("manual_") -> "📌 Snapshot • "
                        else -> "✨ Auto Daily • "
                    }
                    val sizeStr = if (file.length() >= 1024L * 1024L) {
                        String.format(Locale.US, "%.1f MB", file.length() / (1024f * 1024f))
                    } else {
                        String.format(Locale.US, "%.1f KB", file.length() / 1024f)
                    }
                    val mediaSuffix = if (mediaCount > 0) " • 🎵🖼️ $mediaCount Media" else ""
                    BackupSnapshotInfo(
                        fileName = file.name,
                        timestampLabel = "$labelPrefix${dt.format(fmt)}",
                        summary = "$hCount Habits • $tCount Tasks • $gCount Goals$mediaSuffix",
                        sizeKb = sizeStr,
                        mediaCount = mediaCount,
                        isPreRestoreSafety = file.name.startsWith("safety_")
                    )
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    private fun inspectZipSnapshotMetadata(zipFile: File): Pair<String?, Int> {
        var json: String? = null
        var mediaFiles = 0
        try {
            ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        when {
                            entry.name == "vault_state.json" -> json = readZipEntryText(zis)
                            entry.name.startsWith("media/") -> mediaFiles++
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        } catch (_: Exception) {
        }
        return json to mediaFiles
    }

    fun restoreLocalSnapshot(fileName: String): RestoredBundleResult? {
        synchronized(fileIoLock) {
            return restoreBundleFromFile(File(snapshotsDir, fileName))
        }
    }

    fun deleteLocalSnapshot(fileName: String) {
        synchronized(fileIoLock) {
            try {
                File(snapshotsDir, fileName).delete()
            } catch (_: Exception) {
            }
        }
    }

    // --- ATOMIC FILE IO CORE ---
    private fun writeJsonAtomically(jsonContent: String) {
        synchronized(fileIoLock) {
            try {
                FileOutputStream(tempVaultFile).use { fos ->
                    fos.write(jsonContent.toByteArray(Charsets.UTF_8))
                    fos.flush()
                    fos.fd.sync()
                }
                if (primaryVaultFile.exists() && primaryVaultFile.length() > 2L) {
                    try {
                        Files.copy(
                            primaryVaultFile.toPath(),
                            backupVaultFile.toPath(),
                            StandardCopyOption.REPLACE_EXISTING
                        )
                    } catch (_: Exception) {
                    }
                }
                try {
                    Files.move(
                        tempVaultFile.toPath(),
                        primaryVaultFile.toPath(),
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE
                    )
                } catch (_: Exception) {
                    Files.move(
                        tempVaultFile.toPath(),
                        primaryVaultFile.toPath(),
                        StandardCopyOption.REPLACE_EXISTING
                    )
                }
            } catch (_: Exception) {
                prefs.edit().putString("master_state_json", jsonContent).apply()
            }
        }
    }

    fun getSavedJson(): String? {
        synchronized(fileIoLock) {
            readValidatedFile(primaryVaultFile)?.let { return it }
            readValidatedFile(backupVaultFile)?.let { recovered ->
                writeJsonAtomically(recovered)
                return recovered
            }
            readValidatedFile(legacyV9File)?.let { migratedV9 ->
                writeJsonAtomically(migratedV9)
                return migratedV9
            }
            readValidatedFile(legacyV9Bak)?.let { migratedV9Bak ->
                writeJsonAtomically(migratedV9Bak)
                return migratedV9Bak
            }
            readValidatedFile(legacyV8File)?.let { migratedV8 ->
                writeJsonAtomically(migratedV8)
                return migratedV8
            }
            val legacyJson = prefs.getString("master_state_json", null)
            if (!legacyJson.isNullOrBlank()) {
                try {
                    JSONObject(legacyJson)
                    writeJsonAtomically(legacyJson)
                    return legacyJson
                } catch (_: Exception) {
                }
            }
            return null
        }
    }

    private fun readValidatedFile(file: File): String? {
        if (!file.exists() || file.length() <= 2L) return null
        return try {
            val content = file.readText(Charsets.UTF_8)
            JSONObject(content)
            content
        } catch (_: Exception) {
            null
        }
    }

    fun getStorageHealthSummary(): String {
        val (sCount, pCount) = LocalMediaVault.getMediaCounts(context)
        val snapCount = listLocalSnapshots().size
        return "Full Media Vault ($sCount Sounds, $pCount Photos) • $snapCount Snapshots ✓"
    }

    fun getGoogleEmail(): String? = prefs.getString("google_email", null)

    fun getLastBackupTime(): String =
        prefs.getString("last_saved_time", "Synced just now") ?: "Synced just now"

    fun isAutoBackup(): Boolean = prefs.getBoolean("auto_backup", true)

    fun getReadingTheme(): SanctuaryReadingTheme {
        val raw = prefs.getString("reading_theme", "WARM_SEPIA") ?: "WARM_SEPIA"
        return runCatching { SanctuaryReadingTheme.valueOf(raw) }
            .getOrDefault(SanctuaryReadingTheme.WARM_SEPIA)
    }

    fun getReadingFontScale(): Float = prefs.getFloat("reading_font_scale", 1.0f)

    fun getBrainWidgetColorPref(): BrainWidgetColorPref {
        val raw = prefs.getString("brain_widget_color_pref", "AUTO_DYNAMIC") ?: "AUTO_DYNAMIC"
        return runCatching { BrainWidgetColorPref.valueOf(raw) }
            .getOrDefault(BrainWidgetColorPref.AUTO_DYNAMIC)
    }

    fun getWidgetSurfaceStyle(): WidgetSurfaceStyle {
        val raw = prefs.getString("widget_surface_style", "VIVID_STUDIO") ?: "VIVID_STUDIO"
        return runCatching { WidgetSurfaceStyle.valueOf(raw) }
            .getOrDefault(WidgetSurfaceStyle.VIVID_STUDIO)
    }

    fun getStudioEnvironment(): StudioEnvironment {
        val raw = prefs.getString("studio_environment", "AUTO_LIVING_SKY") ?: "AUTO_LIVING_SKY"
        return runCatching { StudioEnvironment.valueOf(raw) }
            .getOrDefault(StudioEnvironment.AUTO_LIVING_SKY)
    }

    fun getAudioPrefs(): StudioAudioPrefs {
        val presetRaw = prefs.getString("audio_default_preset", "AURORA_CRYSTAL") ?: "AURORA_CRYSTAL"
        val preset = runCatching { StudioSoundPreset.valueOf(presetRaw) }
            .getOrDefault(StudioSoundPreset.AURORA_CRYSTAL)
        return StudioAudioPrefs(
            loudBoostEnabled = prefs.getBoolean("audio_loud_boost", true),
            silenceOnHardwareKeys = prefs.getBoolean("audio_hw_silence", true),
            autoSnoozeOnHardwareKey = prefs.getBoolean("audio_hw_auto_snooze", true),
            hardwareSnoozeMinutes = prefs.getInt("audio_hw_snooze_mins", 15).coerceIn(1, 120),
            followUpNudgeEnabled = prefs.getBoolean("audio_followup_nudge", true),
            vibrateOnAlarm = prefs.getBoolean("audio_vibrate_alarm", true),
            defaultSoundUri = prefs.getString("audio_default_uri", "") ?: "",
            defaultSoundPreset = preset
        )
    }

    fun isItemCompletedToday(itemId: String, isHabit: Boolean): Boolean {
        val today = LocalDate.now()
        return if (isHabit) {
            loadHabitsOnly().find { it.id == itemId }?.isCompletedOn(today) == true
        } else {
            loadTasksOnly().find { it.id == itemId }?.isCompleted == true
        }
    }

    fun markHabitCompletedFromNotification(habitId: String): Boolean {
        val jsonStr = getSavedJson() ?: return false
        return try {
            val root = JSONObject(jsonStr)
            val todayKey = LocalDate.now().toString()
            val habitsArr = root.optJSONArray("habits") ?: return false
            var found = false
            for (i in 0 until habitsArr.length()) {
                val o = habitsArr.getJSONObject(i)
                if (o.optString("id") == habitId) {
                    val target = o.optDouble("targetValue", 1.0)
                    val logsObj = o.optJSONObject("logs") ?: JSONObject()
                    logsObj.put(todayKey, target)
                    o.put("logs", logsObj)
                    found = true
                    break
                }
            }
            if (found) {
                root.put("xp", root.optInt("xp", 520) + 35)
                writeJsonAtomically(root.toString())
            }
            found
        } catch (_: Exception) {
            false
        }
    }

    fun markTaskCompletedFromNotification(taskId: String): Boolean {
        val jsonStr = getSavedJson() ?: return false
        return try {
            val root = JSONObject(jsonStr)
            val todayStr = LocalDate.now().toString()
            val todosArr = root.optJSONArray("todos") ?: return false
            var found = false
            for (i in 0 until todosArr.length()) {
                val o = todosArr.getJSONObject(i)
                if (o.optString("id") == taskId) {
                    o.put("isCompleted", true)
                    o.put("lastCompletedDate", todayStr)
                    o.put("renewalStreak", o.optInt("renewalStreak", 0) + 1)
                    found = true
                    break
                }
            }
            if (found) {
                root.put("xp", root.optInt("xp", 520) + 25)
                writeJsonAtomically(root.toString())
            }
            found
        } catch (_: Exception) {
            false
        }
    }

    // --- KINETIC WIDGET HANDLERS: FULL COMPLETE/STOP & MINI-WIN ---
    fun completeOrResetHabitFromWidget(habitId: String): Triple<String, String, Boolean>? {
        val jsonStr = getSavedJson() ?: return null
        try {
            val root = JSONObject(jsonStr)
            val todayKey = LocalDate.now().toString()
            val habitsArr = root.optJSONArray("habits") ?: return null
            var title = ""
            var soundUri = ""
            var isNowFullDone = false

            for (i in 0 until habitsArr.length()) {
                val o = habitsArr.getJSONObject(i)
                if (o.optString("id") == habitId) {
                    title = o.optString("title")
                    soundUri = o.optString("customSoundUri", "")
                    val target = o.optDouble("targetValue", 1.0)
                    val logsObj = o.optJSONObject("logs") ?: JSONObject()
                    val currentVal = logsObj.optDouble(todayKey, 0.0)

                    if (currentVal >= target) {
                        logsObj.remove(todayKey)
                        isNowFullDone = false
                    } else {
                        logsObj.put(todayKey, target)
                        isNowFullDone = true
                    }
                    o.put("logs", logsObj)

                    val miniArr = o.optJSONArray("miniWinDates")
                    if (miniArr != null) {
                        val cleaned = JSONArray()
                        for (k in 0 until miniArr.length()) {
                            val d = miniArr.optString(k)
                            if (d != todayKey) cleaned.put(d)
                        }
                        o.put("miniWinDates", cleaned)
                    }
                    break
                }
            }

            if (title.isBlank()) return null

            if (isNowFullDone) {
                root.put("xp", root.optInt("xp", 520) + 35)
                ReminderScheduler.cancelSnoozeAndNudge(context, habitId)
                AlarmSoundForegroundService.stopActiveAlarm(context)
            }
            writeJsonAtomically(root.toString())
            return Triple(title, soundUri, isNowFullDone)
        } catch (_: Exception) {
            return null
        }
    }

    fun miniWinHabitFromWidget(habitId: String): Pair<String, Boolean>? {
        val jsonStr = getSavedJson() ?: return null
        try {
            val root = JSONObject(jsonStr)
            val todayKey = LocalDate.now().toString()
            val habitsArr = root.optJSONArray("habits") ?: return null
            var title = ""
            var isMiniNow = false

            for (i in 0 until habitsArr.length()) {
                val o = habitsArr.getJSONObject(i)
                if (o.optString("id") == habitId) {
                    title = o.optString("title")
                    val miniSet = mutableSetOf<String>()
                    o.optJSONArray("miniWinDates")?.let { arr ->
                        for (k in 0 until arr.length()) miniSet.add(arr.optString(k))
                    }
                    if (miniSet.contains(todayKey)) {
                        miniSet.remove(todayKey)
                        isMiniNow = false
                    } else {
                        miniSet.add(todayKey)
                        isMiniNow = true
                    }
                    o.put("miniWinDates", JSONArray(miniSet.toList()))
                    break
                }
            }

            if (title.isBlank()) return null

            if (isMiniNow) {
                root.put("xp", root.optInt("xp", 520) + 20)
                ReminderScheduler.cancelSnoozeAndNudge(context, habitId)
                AlarmSoundForegroundService.stopActiveAlarm(context)
            }
            writeJsonAtomically(root.toString())
            return title to isMiniNow
        } catch (_: Exception) {
            return null
        }
    }

    fun loadHabitsOnly(): List<Habit> {
        val jsonStr = getSavedJson() ?: return emptyList()
        val result = mutableListOf<Habit>()
        try {
            val root = JSONObject(jsonStr)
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
                result.add(
                    Habit(
                        id = o.optString("id"),
                        title = o.optString("title"),
                        emoji = o.optString("emoji", "⚡"),
                        category = o.optString("category", "Growth"),
                        timeOfDay = runCatching { TimeOfDay.valueOf(o.optString("timeOfDay")) }
                            .getOrDefault(TimeOfDay.ANYTIME),
                        habitStackingCue = o.optString("habitStackingCue", ""),
                        miniVersion = o.optString("miniVersion", ""),
                        notes = o.optString("notes", ""),
                        photoUri = LocalMediaVault.remapLocalMediaUri(context, o.optString("photoUri", "")),
                        type = runCatching { HabitType.valueOf(o.optString("type")) }
                            .getOrDefault(HabitType.CHECKLIST),
                        colorHex = o.optLong("colorHex", 0xFF34D399),
                        targetValue = o.optDouble("targetValue", 1.0).toFloat(),
                        unit = o.optString("unit", "times"),
                        stepSize = o.optDouble("stepSize", 1.0).toFloat(),
                        reminderTime = o.optString("reminderTime", ""),
                        customSoundUri = LocalMediaVault.remapLocalMediaUri(context, o.optString("customSoundUri", "")),
                        logs = logsMap,
                        miniWinDates = miniDates
                    )
                )
            }
        } catch (_: Exception) {
        }
        return result
    }

    fun loadTasksOnly(): List<TodoTask> {
        val jsonStr = getSavedJson() ?: return emptyList()
        val result = mutableListOf<TodoTask>()
        val todayStr = LocalDate.now().toString()
        try {
            val root = JSONObject(jsonStr)
            val todosArr = root.optJSONArray("todos") ?: JSONArray()
            for (i in 0 until todosArr.length()) {
                val o = todosArr.getJSONObject(i)
                val isRec = o.optBoolean("isRecurring", false)
                val lastDate = o.optString("lastCompletedDate", "")
                val rawCompleted = o.optBoolean("isCompleted", false)
                val effectiveCompleted = if (
                    isRec && rawCompleted && lastDate.isNotBlank() && lastDate != todayStr
                ) {
                    false
                } else {
                    rawCompleted
                }
                result.add(
                    TodoTask(
                        id = o.optString("id"),
                        title = o.optString("title"),
                        nextTinyStep = o.optString("nextTinyStep", ""),
                        category = o.optString("category", "Personal"),
                        priority = runCatching { TodoPriority.valueOf(o.optString("priority")) }
                            .getOrDefault(TodoPriority.P2_HIGH),
                        date = o.optString("date", todayStr),
                        reminderTime = o.optString("reminderTime", ""),
                        customSoundUri = LocalMediaVault.remapLocalMediaUri(context, o.optString("customSoundUri", "")),
                        isCompleted = effectiveCompleted,
                        isRecurring = isRec,
                        lastCompletedDate = lastDate,
                        renewalStreak = o.optInt("renewalStreak", 0)
                    )
                )
            }
        } catch (_: Exception) {
        }
        return result
    }

    fun toggleTaskDirectlyFromWidget(taskId: String): Pair<String, String>? {
        val jsonStr = getSavedJson() ?: return null
        try {
            val root = JSONObject(jsonStr)
            val todosArr = root.optJSONArray("todos") ?: return null
            val todayStr = LocalDate.now().toString()
            var newlyCompletedTitle: String? = null
            var soundUri = ""

            for (i in 0 until todosArr.length()) {
                val o = todosArr.getJSONObject(i)
                if (o.optString("id") == taskId) {
                    val nowDone = !o.optBoolean("isCompleted", false)
                    soundUri = o.optString("customSoundUri", "")
                    o.put("isCompleted", nowDone)
                    if (nowDone) {
                        o.put("lastCompletedDate", todayStr)
                        o.put("renewalStreak", o.optInt("renewalStreak", 0) + 1)
                        newlyCompletedTitle = o.optString("title")
                    }
                    break
                }
            }

            if (newlyCompletedTitle != null) {
                root.put("xp", root.optInt("xp", 520) + 25)
                ReminderScheduler.cancelSnoozeAndNudge(context, taskId)
                AlarmSoundForegroundService.stopActiveAlarm(context)
            }
            writeJsonAtomically(root.toString())
            return newlyCompletedTitle?.let { it to soundUri }
        } catch (_: Exception) {
            return null
        }
    }

    fun serializeToJson(
        xp: Int,
        streakShields: Int,
        claimedQuests: Set<String>,
        unlockedTrophyIds: Set<String>,
        topThreeDate: String,
        topThreeKeys: List<String>,
        ignitionCompletionsTotal: Int,
        perfectTopThreeDays: Int,
        frictionLogs: List<FrictionLog>,
        ifThenRules: List<IfThenRule>,
        habits: List<Habit>,
        todos: List<TodoTask>,
        goals: List<GoalItem>,
        journals: List<JournalEntry>,
        notes: List<NotebookEntry>
    ): JSONObject {
        val root = JSONObject()
        root.put("schemaVersion", 14)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("xp", xp)
        root.put("streakShields", streakShields)
        root.put("claimedQuests", JSONArray(claimedQuests.toList()))
        root.put("unlockedTrophyIds", JSONArray(unlockedTrophyIds.toList()))
        root.put("topThreeDate", topThreeDate)
        root.put("topThreeKeys", JSONArray(topThreeKeys))
        root.put("ignitionCompletionsTotal", ignitionCompletionsTotal)
        root.put("perfectTopThreeDays", perfectTopThreeDays)

        val frictionArr = JSONArray()
        frictionLogs.take(60).forEach { fl ->
            frictionArr.put(
                JSONObject().apply {
                    put("id", fl.id)
                    put("date", fl.date)
                    put("itemTitle", fl.itemTitle)
                    put("obstacle", fl.obstacle.name)
                    put("note", fl.note)
                }
            )
        }
        root.put("frictionLogs", frictionArr)

        val rulesArr = JSONArray()
        ifThenRules.forEach { rule ->
            rulesArr.put(
                JSONObject().apply {
                    put("id", rule.id)
                    put("ifTrigger", rule.ifTrigger)
                    put("thenAction", rule.thenAction)
                    put("timesTriggered", rule.timesTriggered)
                }
            )
        }
        root.put("ifThenRules", rulesArr)

        val habitsArr = JSONArray()
        habits.forEach { h ->
            habitsArr.put(
                JSONObject().apply {
                    put("id", h.id)
                    put("title", h.title)
                    put("emoji", h.emoji)
                    put("category", h.category)
                    put("timeOfDay", h.timeOfDay.name)
                    put("habitStackingCue", h.habitStackingCue)
                    put("miniVersion", h.miniVersion)
                    put("notes", h.notes)
                    put("photoUri", h.photoUri)
                    put("type", h.type.name)
                    put("colorHex", h.colorHex)
                    put("targetValue", h.targetValue.toDouble())
                    put("unit", h.unit)
                    put("stepSize", h.stepSize.toDouble())
                    put("reminderTime", h.reminderTime)
                    put("customSoundUri", h.customSoundUri)
                    put("miniWinDates", JSONArray(h.miniWinDates.toList()))
                    val logsObj = JSONObject()
                    h.logs.forEach { (k, v) -> logsObj.put(k, v.toDouble()) }
                    put("logs", logsObj)
                }
            )
        }
        root.put("habits", habitsArr)

        val todosArr = JSONArray()
        todos.forEach { t ->
            val subArr = JSONArray()
            t.subTasks.forEach { s ->
                subArr.put(
                    JSONObject().apply {
                        put("id", s.id)
                        put("title", s.title)
                        put("isDone", s.isDone)
                    }
                )
            }
            todosArr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("nextTinyStep", t.nextTinyStep)
                    put("category", t.category)
                    put("priority", t.priority.name)
                    put("date", t.date)
                    put("timeBlock", t.timeBlock)
                    put("reminderTime", t.reminderTime)
                    put("customSoundUri", t.customSoundUri)
                    put("isCompleted", t.isCompleted)
                    put("isRecurring", t.isRecurring)
                    put("lastCompletedDate", t.lastCompletedDate)
                    put("renewalStreak", t.renewalStreak)
                    put("estimatedMinutes", t.estimatedMinutes)
                    put("subTasks", subArr)
                    put("notes", t.notes)
                }
            )
        }
        root.put("todos", todosArr)

        val goalsArr = JSONArray()
        goals.forEach { g ->
            val workArr = JSONArray()
            g.dailyLogs.forEach { wl ->
                workArr.put(
                    JSONObject().apply {
                        put("id", wl.id)
                        put("date", wl.date)
                        put("workSummary", wl.workSummary)
                        put("progressDelta", wl.progressDelta.toDouble())
                        put("minutesSpent", wl.minutesSpent)
                    }
                )
            }
            goalsArr.put(
                JSONObject().apply {
                    put("id", g.id)
                    put("title", g.title)
                    put("emoji", g.emoji)
                    put("category", g.category)
                    put("description", g.description)
                    put("photoUri", g.photoUri)
                    put("deadlineIso", g.deadlineIso)
                    put("targetValue", g.targetValue.toDouble())
                    put("currentValue", g.currentValue.toDouble())
                    put("unit", g.unit)
                    put("colorHex", g.colorHex)
                    put("dailyLogs", workArr)
                    put("createdAt", g.createdAt)
                }
            )
        }
        root.put("goals", goalsArr)

        val journalsArr = JSONArray()
        journals.forEach { j ->
            journalsArr.put(
                JSONObject().apply {
                    put("id", j.id)
                    put("date", j.date)
                    put("isoDate", j.isoDate)
                    put("title", j.title)
                    put("moodEmoji", j.moodEmoji)
                    put("energyScore", j.energyScore)
                    put("gratitudeOrWins", j.gratitudeOrWins)
                    put("dailyStory", j.dailyStory)
                    put("frictionOrMistakes", j.frictionOrMistakes)
                    put("actionItems", JSONArray(j.actionItems))
                    put("photoUris", JSONArray(j.photoUris))
                    put("tags", JSONArray(j.tags))
                }
            )
        }
        root.put("journals", journalsArr)

        val notesArr = JSONArray()
        notes.forEach { n ->
            val fcArr = JSONArray()
            n.flashcards.forEach { f ->
                fcArr.put(
                    JSONObject().apply {
                        put("question", f.question)
                        put("answer", f.answer)
                    }
                )
            }
            notesArr.put(
                JSONObject().apply {
                    put("id", n.id)
                    put("category", n.category.name)
                    put("title", n.title)
                    put("authorOrSubtitle", n.authorOrSubtitle)
                    put("rating", n.rating)
                    put("readingProgress", n.readingProgress)
                    put("isPinned", n.isPinned)
                    put("coverColorHex", n.coverColorHex)
                    put("favoriteQuote", n.favoriteQuote)
                    put("keyTakeaways", JSONArray(n.keyTakeaways))
                    put("detailedNotes", n.detailedNotes)
                    put("flashcards", fcArr)
                    put("updatedAt", n.updatedAt)
                }
            )
        }
        root.put("notes", notesArr)

        return root
    }
}
