package com.iamlay.folio.core.motion

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import com.iamlay.folio.core.storage.FolioPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Lightweight procedural 16-bit Mono PCM synthesizer for subtle cinema thermal printer acoustics:
 * - Exact 1:1 acoustic synthesis matching iOS ThermalPrinterAudioEngine (22,050 Hz, zero bundled files)
 * - Respects Android ringer/silent mode and mixes gently without stealing audio focus from music
 */
object ThermalPrinterAudioEngine {
    private const val SAMPLE_RATE = 22_050

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var audioManager: AudioManager? = null
    private var isPrepared = false

    private var stepAPcm: ShortArray? = null
    private var stepBPcm: ShortArray? = null
    private var cutterPcm: ShortArray? = null
    private var tearPcm: ShortArray? = null
    private var buttonPcm: ShortArray? = null
    private var stampPcm: ShortArray? = null
    private var pocketPcm: ShortArray? = null

    fun init(context: Context) {
        audioManager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    fun prepareIfNeeded() {
        if (!FolioPreferences.isPrinterSoundEnabled || isPrepared) return
        stepAPcm = makeStepperPCM(baseFreq = 680.0, duration = 0.026, gain = 0.18, volume = 0.40)
        stepBPcm = makeStepperPCM(baseFreq = 745.0, duration = 0.024, gain = 0.16, volume = 0.36)
        cutterPcm = makeCutterPCM(volume = 0.54)
        tearPcm = makePaperTearPCM(volume = 0.62)
        buttonPcm = makeButtonClickPCM(volume = 0.45)
        stampPcm = makeStampThudPCM(volume = 0.65)
        pocketPcm = makePocketTuckPCM(volume = 0.48)
        isPrepared = true
    }

    fun playButtonClick() = playClip { buttonPcm }
    fun playStampThud() = playClip { stampPcm }
    fun playPocketTuck() = playClip { pocketPcm }
    fun playStep(index: Int) = playClip { if (index % 2 == 0) stepAPcm else stepBPcm }
    fun playCutterSnap() = playClip { cutterPcm }
    fun playPaperTear() = playClip { tearPcm }

    private fun playClip(provider: () -> ShortArray?) {
        if (!FolioPreferences.isPrinterSoundEnabled) return
        val ringerMode = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
        if (ringerMode != AudioManager.RINGER_MODE_NORMAL) return

        prepareIfNeeded()
        val samples = provider() ?: return
        scope.launch {
            playPcmOneShot(samples)
        }
    }

    private fun playPcmOneShot(samples: ShortArray) {
        runCatching {
            val byteSize = samples.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(max(byteSize, 2048))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(samples, 0, samples.size)
            track.play()
            val durationMs = (samples.size * 1000L / SAMPLE_RATE) + 45L
            Thread.sleep(durationMs)
            runCatching { track.stop() }
            track.release()
        }
    }

    private fun makeStepperPCM(baseFreq: Double, duration: Double, gain: Double, volume: Double): ShortArray {
        val count = (SAMPLE_RATE * duration).toInt()
        val samples = ShortArray(count)
        var noiseState = 0x1357_9BDFu
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / max(1, count)
            val env = exp(-progress * 6.5) * min(1.0, progress * 16.0)
            val freq = baseFreq * 0.24.pow(progress)
            val tone = sin(2.0 * PI * freq * t)

            noiseState = noiseState * 1664525u + 1013904223u
            val white = ((noiseState and 0xFFFFu).toDouble() / 32768.0) - 1.0
            samples[i] = clampToShort((tone * 0.68 + white * 0.32) * env * gain * volume)
        }
        return samples
    }

    private fun makeCutterPCM(volume: Double): ShortArray {
        val duration = 0.085
        val count = (SAMPLE_RATE * duration).toInt()
        val samples = ShortArray(count)
        var noiseState = 0x2468_ACE1u
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            noiseState = noiseState * 1664525u + 1013904223u
            val white = ((noiseState and 0xFFFFu).toDouble() / 32768.0) - 1.0

            val env1 = exp(-t * 95.0)
            val hit1 = (sin(2.0 * PI * 1380.0 * t) * 0.55 + white * 0.45) * env1 * 0.28

            val t2 = t - 0.034
            val hit2 = if (t2 >= 0) {
                val env2 = exp(-t2 * 78.0)
                (sin(2.0 * PI * 520.0 * t2) * 0.6 + white * 0.4) * env2 * 0.22
            } else 0.0

            samples[i] = clampToShort((hit1 + hit2) * volume)
        }
        return samples
    }

    private fun makePaperTearPCM(volume: Double): ShortArray {
        val duration = 0.18
        val count = (SAMPLE_RATE * duration).toInt()
        val samples = ShortArray(count)
        var noiseState = 0x9E37_79B9u
        var prev1 = 0.0
        var prev2 = 0.0
        for (i in 0 until count) {
            val progress = i.toDouble() / max(1, count)
            noiseState = noiseState * 1664525u + 1013904223u
            val white = ((noiseState and 0xFFFFu).toDouble() / 32768.0) - 1.0

            val highPassed = white - prev1 * 0.72
            val bandPassed = highPassed * 0.62 + prev2 * 0.38
            prev1 = white
            prev2 = bandPassed

            val attack = min(1.0, progress / 0.08)
            val decay = exp(-max(0.0, progress - 0.12) * 3.8)
            val fiberRipple = 0.78 + 0.22 * sin(progress * 48.0)
            samples[i] = clampToShort(bandPassed * attack * decay * fiberRipple * 0.30 * volume)
        }
        return samples
    }

    private fun makeButtonClickPCM(volume: Double): ShortArray {
        val duration = 0.022
        val count = (SAMPLE_RATE * duration).toInt()
        val samples = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / max(1, count)
            val env = exp(-progress * 11.0)
            val tone = sin(2.0 * PI * (1100.0 * 0.35.pow(progress)) * t)
            samples[i] = clampToShort(tone * env * 0.24 * volume)
        }
        return samples
    }

    private fun makeStampThudPCM(volume: Double): ShortArray {
        val duration = 0.095
        val count = (SAMPLE_RATE * duration).toInt()
        val samples = ShortArray(count)
        var noiseState = 0x55AA_33CCu
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / max(1, count)
            val env = exp(-progress * 7.2) * min(1.0, progress * 24.0)
            val lowThump = sin(2.0 * PI * (155.0 * 0.45.pow(progress)) * t)
            noiseState = noiseState * 1664525u + 1013904223u
            val white = ((noiseState and 0xFFFFu).toDouble() / 32768.0) - 1.0
            val mixed = (lowThump * 0.82 + white * 0.18 * exp(-progress * 16.0)) * env * 0.36
            samples[i] = clampToShort(mixed * volume)
        }
        return samples
    }

    private fun makePocketTuckPCM(volume: Double): ShortArray {
        val duration = 0.14
        val count = (SAMPLE_RATE * duration).toInt()
        val samples = ShortArray(count)
        var noiseState = 0x7711_8822u
        var lp = 0.0
        for (i in 0 until count) {
            val progress = i.toDouble() / max(1, count)
            noiseState = noiseState * 1664525u + 1013904223u
            val white = ((noiseState and 0xFFFFu).toDouble() / 32768.0) - 1.0
            lp = lp * 0.84 + white * 0.16
            val env = sin(PI * progress) * exp(-progress * 1.4)
            samples[i] = clampToShort(lp * env * 0.34 * volume)
        }
        return samples
    }

    private fun clampToShort(value: Double): Short {
        val clamped = value.coerceIn(-0.98, 0.98)
        return (clamped * 32767.0).toInt().toShort()
    }
}
