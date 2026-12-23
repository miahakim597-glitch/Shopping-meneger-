package com.example.utils

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.os.Build
import java.util.concurrent.Executors

/**
 * Unified, zero-permission sound effect engine for HAKIM SHOP MANAGER.
 * Runs off the UI thread and safely falls back to ToneGenerator when
 * system notification ringtones are missing or muted on emulators/devices.
 */
object SoundEffectHelper {

    private val executor = Executors.newSingleThreadExecutor()

    private fun isAudioAllowed(context: Context, forcePreview: Boolean): Boolean {
        if (forcePreview) return true
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return true
        return am.ringerMode == AudioManager.RINGER_MODE_NORMAL
    }

    private fun playToneSequence(
        streamType: Int,
        volume: Int,
        steps: List<Pair<Int, Int>>, // (toneType, durationMs)
        gapMs: Long = 45L,
    ) {
        executor.execute {
            var toneGen: ToneGenerator? = null
            try {
                toneGen = ToneGenerator(streamType, volume.coerceIn(1, 100))
                steps.forEachIndexed { index, (tone, duration) ->
                    toneGen.startTone(tone, duration)
                    Thread.sleep(duration.toLong() + if (index < steps.lastIndex) gapMs else 40L)
                }
            } catch (_: Throwable) {
                // Gracefully ignore devices without audio output hardware
            } finally {
                try {
                    toneGen?.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    /** Subtle ascending welcome chime played when the opening splash screen appears. */
    fun playStartupChime(context: Context, enabled: Boolean) {
        if (!enabled || !isAudioAllowed(context, forcePreview = false)) return
        playToneSequence(
            streamType = AudioManager.STREAM_MUSIC,
            volume = 55,
            steps = listOf(
                ToneGenerator.TONE_PROP_ACK to 110,
                ToneGenerator.TONE_PROP_BEEP2 to 150,
            ),
            gapMs = 55L,
        )
    }

    /** Crisp cash-register / transaction success chime (sale completed, due collected). */
    fun playSuccessChime(context: Context, enabled: Boolean, forcePreview: Boolean = false) {
        if (!enabled && !forcePreview) return
        if (!isAudioAllowed(context, forcePreview)) return
        playToneSequence(
            streamType = AudioManager.STREAM_MUSIC,
            volume = 78,
            steps = listOf(
                ToneGenerator.TONE_PROP_BEEP to 95,
                ToneGenerator.TONE_PROP_ACK to 160,
            ),
            gapMs = 50L,
        )
    }

    /** Authentic sharp POS scanner beep when a barcode is scanned. */
    fun playBarcodeBeep(context: Context, enabled: Boolean = true) {
        if (!enabled || !isAudioAllowed(context, forcePreview = false)) return
        playToneSequence(
            streamType = AudioManager.STREAM_MUSIC,
            volume = 85,
            steps = listOf(ToneGenerator.TONE_PROP_BEEP to 110),
        )
    }

    /** Low alert beep for validation/error states. */
    fun playErrorTone(context: Context, enabled: Boolean) {
        if (!enabled || !isAudioAllowed(context, forcePreview = false)) return
        playToneSequence(
            streamType = AudioManager.STREAM_MUSIC,
            volume = 70,
            steps = listOf(ToneGenerator.TONE_PROP_NACK to 160),
        )
    }

    /**
     * Plays the device notification tone with proper AudioAttributes, falling back to
     * ToneGenerator on devices/emulators without a default notification ringtone.
     */
    fun playAlertTone(context: Context, enabled: Boolean = true, forcePreview: Boolean = false) {
        if (!enabled && !forcePreview) return
        if (!isAudioAllowed(context, forcePreview)) return

        executor.execute {
            var playedViaRingtone = false
            try {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val ringtone = if (uri != null) RingtoneManager.getRingtone(context, uri) else null
                if (ringtone != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                        ringtone.audioAttributes = AudioAttributes.Builder()
                            .setUsage(
                                if (forcePreview) AudioAttributes.USAGE_MEDIA
                                else AudioAttributes.USAGE_NOTIFICATION
                            )
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    }
                    ringtone.play()
                    playedViaRingtone = true
                }
            } catch (_: Throwable) {
                playedViaRingtone = false
            }

            if (!playedViaRingtone || forcePreview) {
                var toneGen: ToneGenerator? = null
                try {
                    toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 80)
                    toneGen.startTone(ToneGenerator.TONE_PROP_ACK, 130)
                    Thread.sleep(170L)
                    toneGen.startTone(ToneGenerator.TONE_PROP_BEEP2, 160)
                    Thread.sleep(200L)
                } catch (_: Throwable) {
                } finally {
                    try {
                        toneGen?.release()
                    } catch (_: Throwable) {
                    }
                }
            }
        }
    }
}
