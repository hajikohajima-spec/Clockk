package com.example.alarm

import android.content.Context
import android.database.Cursor
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.OpenableColumns
import com.example.data.VibrationPattern

data class RingtoneOption(
    val uri: String,
    val title: String,
    val isCustom: Boolean = false
)

object RingtoneHelper {

    private var previewPlayer: MediaPlayer? = null

    fun listSystemRingtones(context: Context): List<RingtoneOption> {
        val options = mutableListOf<RingtoneOption>()
        val defaultAlarm = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        options.add(
            RingtoneOption(
                uri = defaultAlarm?.toString().orEmpty(),
                title = "Default Alarm"
            )
        )

        val seenUris = mutableSetOf<String>()
        if (defaultAlarm != null) seenUris.add(defaultAlarm.toString())

        val types = listOf(RingtoneManager.TYPE_ALARM, RingtoneManager.TYPE_RINGTONE, RingtoneManager.TYPE_NOTIFICATION)
        for (type in types) {
            runCatching {
                val manager = RingtoneManager(context).apply { setType(type) }
                val cursor: Cursor = manager.cursor
                while (cursor.moveToNext() && options.size < 20) {
                    val uri = manager.getRingtoneUri(cursor.position)?.toString() ?: continue
                    if (seenUris.add(uri)) {
                        val title = cursor.getString(RingtoneManager.TITLE_COLUMN_INDEX)
                            ?.takeIf { it.isNotBlank() } ?: "Tone ${options.size}"
                        options.add(RingtoneOption(uri = uri, title = title))
                    }
                }
            }
        }
        return options
    }

    fun resolveDisplayName(context: Context, uri: Uri): String {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return@runCatching name.substringBeforeLast('.')
                    }
                }
            }
            uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: "Custom Audio"
        }.getOrDefault("Custom Audio")
    }

    fun resolveAlarmUri(uriString: String): Uri? {
        if (uriString.isNotBlank()) return runCatching { Uri.parse(uriString) }.getOrNull()
        return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    }

    fun startPreview(
        context: Context,
        uriString: String,
        volumePercent: Int,
        looping: Boolean = false
    ) {
        stopPreview()
        val uri = resolveAlarmUri(uriString) ?: return
        val scaled = (volumePercent.coerceIn(0, 100) / 100f)
        runCatching {
            previewPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, uri)
                setVolume(scaled, scaled)
                isLooping = looping
                prepare()
                start()
            }
        }.onFailure {
            // Fallback to system default alarm URI if custom file became unreachable
            if (uriString.isNotBlank()) {
                val fallback = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) ?: return
                runCatching {
                    previewPlayer = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ALARM)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build()
                        )
                        setDataSource(context, fallback)
                        setVolume(scaled, scaled)
                        isLooping = looping
                        prepare()
                        start()
                    }
                }
            }
        }
    }

    fun updatePreviewVolume(volumePercent: Int) {
        val scaled = (volumePercent.coerceIn(0, 100) / 100f)
        runCatching { previewPlayer?.setVolume(scaled, scaled) }
    }

    fun stopPreview() {
        runCatching {
            previewPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        previewPlayer = null
    }

    fun requestPauseBackgroundAudio(context: Context) {
        runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val focusRequest = android.media.AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .build()
                am.requestAudioFocus(focusRequest)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
            }
        }
    }

    fun vibratePattern(context: Context, pattern: VibrationPattern, repeat: Boolean) {
        val timings = when (pattern) {
            VibrationPattern.PULSE -> longArrayOf(0, 450, 450)
            VibrationPattern.STEADY -> longArrayOf(0, 900, 300)
            VibrationPattern.ESCALATING -> longArrayOf(0, 200, 250, 350, 250, 600, 400)
        }
        val vibrator = getVibrator(context) ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, if (repeat) 0 else -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(timings, if (repeat) 0 else -1)
            }
        }
    }

    fun cancelVibration(context: Context) {
        runCatching { getVibrator(context)?.cancel() }
    }

    private fun getVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}
