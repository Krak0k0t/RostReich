package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.game.AndroidPersistenceStore
import com.example.game.AudioSettings
import com.example.game.SimEventType
import com.example.game.TrackOverrideMode
import com.example.game.clampf
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sin
import kotlin.random.Random

enum class MusicMode { MENU, DAY, NIGHT, COMBAT }

private enum class WaveShape { SINE, TRIANGLE, SAWTOOTH, SQUARE }

private data class SynthVoice(
    val startFreq: Float,
    val endFreq: Float,
    val totalSamples: Int,
    var elapsedSamples: Int,
    val wave: WaveShape,
    val gain: Float,
    val isMusic: Boolean,
    var phase: Float = 0f,
)

class SoundEngine(private val store: AndroidPersistenceStore? = null) {
    private val sampleRate = 22050
    private val voices = ArrayList<SynthVoice>(32)
    private val lock = Any()

    @Volatile
    var muted: Boolean = false
        private set

    @Volatile
    var musicMuted: Boolean = false
        private set

    @Volatile
    var volume: Float = 0.72f
        private set

    @Volatile
    var trackOverride: TrackOverrideMode = TrackOverrideMode.AUTO
        private set

    @Volatile
    private var contextMusicMode: MusicMode = MusicMode.MENU

    @Volatile
    private var running = false
    private var audioThread: Thread? = null
    private var audioTrack: AudioTrack? = null
    private var stepIdx = 0
    private var samplesUntilNextBeat = 0
    private var lastRustleMs = 0L

    // Pink noise ambient state
    private var b0 = 0f
    private var b1 = 0f
    private var b2 = 0f
    private var ambFilter = 0f

    init {
        store?.loadAudioSettings()?.let { saved ->
            volume = saved.volume
            muted = saved.muted
            musicMuted = saved.musicPaused || saved.muted
            trackOverride = saved.trackMode
        }
    }

    fun getEffectiveMusicMode(): MusicMode = when (trackOverride) {
        TrackOverrideMode.AUTO -> contextMusicMode
        TrackOverrideMode.MENU -> MusicMode.MENU
        TrackOverrideMode.DAY -> MusicMode.DAY
        TrackOverrideMode.NIGHT -> MusicMode.NIGHT
        TrackOverrideMode.COMBAT -> MusicMode.COMBAT
    }

    private fun persistState() {
        store?.saveAudioSettings(
            AudioSettings(
                volume = volume,
                muted = muted,
                musicPaused = musicMuted,
                trackMode = trackOverride,
            )
        )
    }

    fun unlock() {
        if (running) return
        synchronized(this) {
            if (running) return
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
            if (minBuf <= 0) return
            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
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
                    .setBufferSizeInBytes(minBuf.coerceAtLeast(2048))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return

            audioTrack = track
            running = true
            runCatching { track.play() }
            audioThread = Thread({ renderLoop() }, "EisenkroneAudio").apply {
                isDaemon = true
                start()
            }
        }
    }

    fun release() {
        running = false
        audioThread?.interrupt()
        audioThread = null
        runCatching {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        }
        audioTrack = null
        synchronized(lock) { voices.clear() }
    }

    fun setVolume(nextVol: Float) {
        volume = clampf(nextVol, 0f, 1f)
        persistState()
    }

    fun setTrackOverride(mode: TrackOverrideMode) {
        trackOverride = mode
        persistState()
    }

    fun cycleTrack(): TrackOverrideMode {
        val order = TrackOverrideMode.entries
        val next = order[(order.indexOf(trackOverride) + 1) % order.size]
        setTrackOverride(next)
        playUiClick()
        return next
    }

    fun setMusicMode(mode: MusicMode) {
        contextMusicMode = mode
    }

    fun setMuted(next: Boolean) {
        muted = next
        persistState()
    }

    fun setMusicMuted(next: Boolean) {
        musicMuted = next
        if (!next) unlock()
        persistState()
    }

    private fun renderLoop() {
        val chunkFrames = 512
        val pcm = ShortArray(chunkFrames)
        val beatSamples = (sampleRate * 0.42f).toInt()
        val expDecay = 0.08f
        while (running) {
            val track = audioTrack ?: break
            if (samplesUntilNextBeat <= 0) {
                samplesUntilNextBeat = beatSamples
                if (!muted && !musicMuted) {
                    scheduleMusicBeat(getEffectiveMusicMode(), stepIdx++ % 16)
                }
            }
            samplesUntilNextBeat -= chunkFrames

            val masterVol = if (muted) 0f else volume
            for (i in 0 until chunkFrames) {
                var mix = 0f
                // Subtle woodland wind ambient
                if (masterVol > 0f) {
                    val white = Random.nextFloat() * 2f - 1f
                    b0 = 0.99765f * b0 + white * 0.099046f
                    b1 = 0.963f * b1 + white * 0.2965164f
                    b2 = 0.57f * b2 + white * 1.0526913f
                    val pink = (b0 + b1 + b2 + white * 0.1848f) * 0.018f
                    ambFilter += (pink - ambFilter) * expDecay
                    mix += ambFilter * 0.35f
                }

                synchronized(lock) {
                    var idx = voices.size - 1
                    while (idx >= 0) {
                        val v = voices[idx]
                        if (v.elapsedSamples >= v.totalSamples || (v.isMusic && musicMuted)) {
                            voices.removeAt(idx)
                            idx--
                            continue
                        }
                        val t = v.elapsedSamples.toFloat() / v.totalSamples
                        val freq = v.startFreq * exp(ln((v.endFreq / v.startFreq).coerceAtLeast(0.05f)) * t)
                        v.phase += (freq / sampleRate)
                        if (v.phase >= 1f) v.phase -= 1f
                        val rawSample = when (v.wave) {
                            WaveShape.SINE -> sin(v.phase * 2.0 * PI).toFloat()
                            WaveShape.TRIANGLE -> 1f - 4f * kotlin.math.abs(v.phase - 0.5f)
                            WaveShape.SAWTOOTH -> (v.phase * 2f - 1f) * 0.72f
                            WaveShape.SQUARE -> if (v.phase < 0.5f) 0.6f else -0.6f
                        }
                        val env = (1f - t) * (1f - t)
                        mix += rawSample * v.gain * env
                        v.elapsedSamples++
                        idx--
                    }
                }

                val sampleVal = clampf(mix * masterVol, -0.95f, 0.95f)
                pcm[i] = (sampleVal * Short.MAX_VALUE).toInt().toShort()
            }
            val res = runCatching { track.write(pcm, 0, pcm.size) }.getOrDefault(-1)
            if (res < 0) break
        }
    }

    private fun scheduleMusicBeat(mode: MusicMode, step: Int) {
        val dayScale = floatArrayOf(146.83f, 174.61f, 220f, 261.63f, 293.66f, 329.63f, 349.23f, 440f)
        val nightScale = floatArrayOf(146.83f, 155.56f, 196f, 220f, 233.08f, 293.66f, 311.13f, 392f)
        val combatBass = floatArrayOf(73.42f, 73.42f, 87.31f, 98f, 73.42f, 73.42f, 110f, 82.41f)

        when (mode) {
            MusicMode.COMBAT -> {
                if (step % 2 == 0) {
                    addVoice(if (step % 4 == 0) 115f else 88f, 38f, 0.18f, WaveShape.TRIANGLE, if (step % 4 == 0) 0.08f else 0.045f, true)
                }
                addVoice(combatBass[step % combatBass.size], combatBass[step % combatBass.size] * 0.95f, 0.34f, WaveShape.SAWTOOTH, 0.035f, true)
            }
            MusicMode.NIGHT -> {
                if (step % 8 == 0) {
                    addVoice(if (step == 0) 73.42f else 65.41f, if (step == 0) 73.42f else 65.41f, 2.6f, WaveShape.SINE, 0.045f, true)
                }
                if (step % 3 == 0 || step == 11) {
                    val f = nightScale[(step * 3) % nightScale.size] * 1.5f
                    addVoice(f, f * 0.99f, 0.9f, WaveShape.SINE, 0.03f, true)
                }
            }
            MusicMode.DAY, MusicMode.MENU -> {
                if (step % 8 == 0) {
                    addVoice(if (step == 0) 146.83f else 130.81f, if (step == 0) 146.83f else 130.81f, 2.3f, WaveShape.TRIANGLE, 0.035f, true)
                }
                if (step % 2 == 0 || step == 7 || step == 13) {
                    val pat = if (mode == MusicMode.MENU) intArrayOf(0, 2, 4, 7, 5, 4, 2, 0) else intArrayOf(0, 2, 4, 5, 4, 3, 2, 1)
                    val f = dayScale[pat[(step shr 1) % pat.size]]
                    addVoice(f, f * 0.995f, 0.55f, WaveShape.TRIANGLE, 0.035f, true)
                }
            }
        }
    }

    private fun addVoice(
        freq: Float,
        endFreq: Float,
        duration: Float,
        wave: WaveShape,
        gainVal: Float,
        isMusic: Boolean,
    ) {
        synchronized(lock) {
            if (voices.size >= 28) {
                voices.removeAt(0)
            }
            voices.add(
                SynthVoice(
                    startFreq = freq.coerceAtLeast(30f),
                    endFreq = endFreq.coerceAtLeast(30f),
                    totalSamples = (sampleRate * duration).toInt().coerceAtLeast(120),
                    elapsedSamples = 0,
                    wave = wave,
                    gain = gainVal,
                    isMusic = isMusic,
                )
            )
        }
    }

    private fun playTone(freq: Float, endFreq: Float, duration: Float, wave: WaveShape, gainVal: Float) {
        if (muted) return
        unlock()
        val jitter = 0.94f + Random.nextFloat() * 0.12f
        addVoice(freq * jitter, endFreq * jitter, duration, wave, gainVal, isMusic = false)
    }

    fun playUiClick() = playTone(460f, 310f, 0.055f, WaveShape.TRIANGLE, 0.05f)
    fun playDifficultySwitch() = playTone(310f, 465f, 0.09f, WaveShape.TRIANGLE, 0.06f)

    fun playStartGame() {
        playTone(130.81f, 196.0f, 0.42f, WaveShape.TRIANGLE, 0.10f)
        playTone(261.63f, 392.0f, 0.36f, WaveShape.SINE, 0.065f)
    }

    fun playSliderRustle() {
        if (muted) return
        val now = System.currentTimeMillis()
        if (now - lastRustleMs < 75L) return
        lastRustleMs = now
        playTone(540f, 420f, 0.03f, WaveShape.SINE, 0.025f)
    }

    fun playEvent(type: SimEventType) {
        when (type) {
            SimEventType.SELECT -> playTone(420f, 560f, 0.06f, WaveShape.TRIANGLE, 0.05f)
            SimEventType.ORDER_MOVE -> playTone(320f, 440f, 0.07f, WaveShape.SINE, 0.06f)
            SimEventType.ORDER_ATTACK -> playTone(260f, 180f, 0.09f, WaveShape.SAWTOOTH, 0.07f)
            SimEventType.MELEE_HIT -> playTone(170f, 65f, 0.11f, WaveShape.SQUARE, 0.065f)
            SimEventType.RANGED_SHOT -> playTone(680f, 140f, 0.09f, WaveShape.SAWTOOTH, 0.06f)
            SimEventType.SPELL_LIGHT -> playTone(520f, 880f, 0.24f, WaveShape.TRIANGLE, 0.09f)
            SimEventType.SPELL_SLAM -> playTone(145f, 45f, 0.30f, WaveShape.SAWTOOTH, 0.12f)
            SimEventType.LEAP -> playTone(210f, 480f, 0.16f, WaveShape.TRIANGLE, 0.08f)
            SimEventType.UNIT_KO -> playTone(130f, 50f, 0.22f, WaveShape.TRIANGLE, 0.09f)
            SimEventType.TIME_SHIFT -> playTone(240f, 360f, 0.28f, WaveShape.SINE, 0.05f)
            SimEventType.BUILD_DONE -> playTone(290f, 580f, 0.18f, WaveShape.TRIANGLE, 0.08f)
            SimEventType.HEAL_MEND -> playTone(580f, 760f, 0.14f, WaveShape.SINE, 0.05f)
            SimEventType.THUNDER -> playTone(95f, 40f, 0.55f, WaveShape.SAWTOOTH, 0.10f)
            SimEventType.HORN_ALERT -> playTone(164.8f, 196f, 0.35f, WaveShape.SAWTOOTH, 0.09f)
            SimEventType.UPGRADE_DONE -> playTone(440f, 880f, 0.26f, WaveShape.TRIANGLE, 0.09f)
            SimEventType.PACT_SUMMON -> playTone(130f, 260f, 0.36f, WaveShape.TRIANGLE, 0.10f)
            SimEventType.RANK_UP -> playTone(523.25f, 783.99f, 0.24f, WaveShape.TRIANGLE, 0.08f)
            SimEventType.BOSS_SLAM -> playTone(110f, 40f, 0.42f, WaveShape.SAWTOOTH, 0.13f)
            SimEventType.LEVEL_UP -> {
                playTone(440f, 880f, 0.32f, WaveShape.TRIANGLE, 0.10f)
                playTone(659.25f, 1046.5f, 0.36f, WaveShape.SINE, 0.08f)
            }
            SimEventType.DIVINE_SHIELD -> playTone(587.33f, 1174.66f, 0.35f, WaveShape.SINE, 0.09f)
            SimEventType.LOOT_PICKUP -> playTone(660f, 990f, 0.16f, WaveShape.TRIANGLE, 0.07f)
            SimEventType.BLOODLUST -> playTone(185f, 310f, 0.24f, WaveShape.SAWTOOTH, 0.08f)
            SimEventType.MILITIA_HORN -> playTone(220f, 293.66f, 0.38f, WaveShape.SAWTOOTH, 0.10f)
            SimEventType.BOSS_ENRAGE -> playTone(120f, 52f, 0.48f, WaveShape.SAWTOOTH, 0.12f)
            SimEventType.TIER_UP -> {
                playTone(329.63f, 659.25f, 0.35f, WaveShape.TRIANGLE, 0.10f)
                playTone(493.88f, 987.77f, 0.42f, WaveShape.SINE, 0.08f)
            }
            SimEventType.POLYMORPH -> playTone(720f, 390f, 0.18f, WaveShape.SINE, 0.07f)
            SimEventType.BLIZZARD -> {
                playTone(640f, 220f, 0.45f, WaveShape.SINE, 0.08f)
                playTone(880f, 440f, 0.35f, WaveShape.TRIANGLE, 0.06f)
            }
            SimEventType.TOWN_PORTAL -> {
                playTone(392f, 784f, 0.42f, WaveShape.SINE, 0.09f)
                playTone(523.25f, 1046.5f, 0.48f, WaveShape.TRIANGLE, 0.07f)
            }
            SimEventType.HERO_REVIVE -> {
                playTone(293.66f, 587.33f, 0.38f, WaveShape.TRIANGLE, 0.09f)
                playTone(440f, 880f, 0.45f, WaveShape.SINE, 0.08f)
            }
            SimEventType.QUEST_COMPLETE -> {
                playTone(523.25f, 783.99f, 0.28f, WaveShape.TRIANGLE, 0.09f)
                playTone(659.25f, 1046.5f, 0.42f, WaveShape.SINE, 0.08f)
            }
            SimEventType.WHIRLWIND -> {
                playTone(190f, 420f, 0.22f, WaveShape.SAWTOOTH, 0.10f)
                playTone(360f, 140f, 0.34f, WaveShape.TRIANGLE, 0.08f)
            }
            SimEventType.TOTEM_HEAL -> {
                playTone(392f, 587.33f, 0.28f, WaveShape.SINE, 0.07f)
                playTone(523.25f, 659.25f, 0.36f, WaveShape.TRIANGLE, 0.05f)
            }
            SimEventType.MERC_HIRE -> playTone(330f, 495f, 0.18f, WaveShape.TRIANGLE, 0.08f)
            SimEventType.BOSS_SPOTTED -> playTone(146.83f, 110f, 0.35f, WaveShape.SAWTOOTH, 0.11f)
            SimEventType.SIEGE_BELL -> {
                playTone(196f, 194f, 0.85f, WaveShape.TRIANGLE, 0.10f)
                playTone(293.66f, 291.5f, 0.72f, WaveShape.SINE, 0.08f)
            }
        }
    }
}
