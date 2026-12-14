package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.game.engine.GameSoundEvents
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Rich Electronic Arcade & Casual Puzzle Audio Synthesizer.
 *
 * Includes:
 * - Seamless upbeat relaxing background loop (warm piano, wooden marimba, bells, light percussion)
 * - Electronic arcade SFX suite:
 *   - Punchy bubble launch & crisp combo-pitched pops
 *   - Electrifying Big Clear / Mega Drop synth cascade (sub-bass + sparkling laser arpeggio!)
 *   - Bomb shockwave blast
 *   - Celebratory multi-layered Level Complete victory fanfare
 *   - Distinct dramatic Out-of-Balls / Game Over power-down sound
 *   - Low-Shots tension chime & Extra-Balls power-up sweep
 *   - Sparkling arcade coin reward ding
 */
class PuzzleAudioManager : GameSoundEvents {

    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    var soundEnabled: Boolean = true
        private set

    @Volatile
    var musicEnabled: Boolean = true
        private set

    @Volatile
    var musicVolume: Float = 0.72f
        private set

    @Volatile
    var sfxVolume: Float = 0.85f
        private set

    @Volatile
    private var isAppInForeground: Boolean = true

    @Volatile
    private var musicTrack: AudioTrack? = null

    @Volatile
    private var musicPcm: ShortArray? = null

    private val sfxLock = Any()
    private val activeSfxTracks = mutableListOf<AudioTrack>()

    // Pre-synthesized electronic arcade sound effects (lazy built once on background thread)
    private val shootPcm: ShortArray by lazy { synthShoot() }
    private val swapPcm: ShortArray by lazy { synthSwap() }
    private val rowMovePcm: ShortArray by lazy { synthRowDescend() }
    private val boosterPcm: ShortArray by lazy { synthBooster() }
    private val bigClearPcm: ShortArray by lazy { synthBigClear(mega = false) }
    private val megaDropPcm: ShortArray by lazy { synthBigClear(mega = true) }
    private val bombBlastPcm: ShortArray by lazy { synthBombBlast() }
    private val lowShotsWarningPcm: ShortArray by lazy { synthLowShotsWarning() }
    private val extraBallsPcm: ShortArray by lazy { synthExtraBallsPowerUp() }
    private val coinRewardPcm: ShortArray by lazy { synthCoinReward() }
    private val levelCompletePcm: ShortArray by lazy { synthLevelComplete() }
    private val gameOverPcm: ShortArray by lazy { synthGameOver() }
    private val clickPcm: ShortArray by lazy { synthButtonClick() }

    fun setSoundEnabled(enabled: Boolean) {
        soundEnabled = enabled
    }

    fun setMusicEnabled(enabled: Boolean) {
        musicEnabled = enabled
        if (enabled && isAppInForeground) {
            startBackgroundMusic()
        } else {
            pauseBackgroundMusic()
        }
    }

    fun setMusicVolume(volume: Float) {
        musicVolume = volume.coerceIn(0f, 1f)
        runCatching {
            musicTrack?.setVolume(0.42f * musicVolume)
        }
    }

    fun setSfxVolume(volume: Float) {
        sfxVolume = volume.coerceIn(0f, 1f)
    }

    fun onForeground() {
        isAppInForeground = true
        if (musicEnabled) {
            startBackgroundMusic()
        }
    }

    fun onBackground() {
        isAppInForeground = false
        pauseBackgroundMusic()
    }

    fun startBackgroundMusic() {
        if (!musicEnabled || !isAppInForeground) return
        scope.launch {
            runCatching {
                val existing = musicTrack
                if (existing != null && existing.state == AudioTrack.STATE_INITIALIZED) {
                    if (existing.playState != AudioTrack.PLAYSTATE_PLAYING) {
                        existing.play()
                    }
                    return@launch
                }

                val pcm = musicPcm ?: synthesizeRelaxingPuzzleLoop().also { musicPcm = it }
                val bufferBytes = pcm.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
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
                    .setBufferSizeInBytes(bufferBytes)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.setLoopPoints(0, pcm.size, -1)
                track.setVolume(0.42f * musicVolume)
                musicTrack = track
                if (musicEnabled && isAppInForeground) {
                    track.play()
                }
            }
        }
    }

    fun pauseBackgroundMusic() {
        runCatching {
            musicTrack?.let { track ->
                if (track.state == AudioTrack.STATE_INITIALIZED &&
                    track.playState == AudioTrack.PLAYSTATE_PLAYING
                ) {
                    track.pause()
                }
            }
        }
    }

    fun release() {
        runCatching {
            musicTrack?.stop()
            musicTrack?.release()
            musicTrack = null
        }
        synchronized(sfxLock) {
            activeSfxTracks.forEach { runCatching { it.stop(); it.release() } }
            activeSfxTracks.clear()
        }
        scope.cancel()
    }

    fun playButtonClick() = playSfx(clickPcm, volume = 0.44f)
    fun playCoinReward() = playSfx(coinRewardPcm, volume = 0.72f)
    fun playLowShotsWarning() = playSfx(lowShotsWarningPcm, volume = 0.78f)
    fun playExtraBallsGranted() = playSfx(extraBallsPcm, volume = 0.80f)
    fun playBombBlast() = playSfx(bombBlastPcm, volume = 0.86f)
    fun playBigClear(totalCleared: Int) {
        if (totalCleared >= 10) {
            playSfx(megaDropPcm, volume = 0.90f)
        } else {
            playSfx(bigClearPcm, volume = 0.84f)
        }
    }

    override fun onShoot() = playSfx(shootPcm, volume = 0.58f)
    override fun onPop(comboCount: Int) = playSfx(synthPop(comboCount), volume = 0.68f)
    override fun onSwap() = playSfx(swapPcm, volume = 0.54f)
    override fun onRowDescend() = playSfx(rowMovePcm, volume = 0.52f)
    override fun onBooster() = playSfx(boosterPcm, volume = 0.74f)
    override fun onLevelComplete() = playSfx(levelCompletePcm, volume = 0.86f)
    override fun onGameOver() = playSfx(gameOverPcm, volume = 0.82f)

    private fun playSfx(pcm: ShortArray, volume: Float) {
        if (!soundEnabled) return
        scope.launch {
            runCatching {
                val track = AudioTrack.Builder()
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
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.setVolume((volume * sfxVolume).coerceIn(0f, 1f))
                synchronized(sfxLock) {
                    if (activeSfxTracks.size > 8) {
                        val oldest = activeSfxTracks.removeAt(0)
                        runCatching { oldest.stop(); oldest.release() }
                    }
                    activeSfxTracks.add(track)
                }
                track.play()
            }
        }
    }

    private fun normalizeToShortArray(mix: FloatArray, headroom: Float = 0.90f): ShortArray {
        var peak = 0.01f
        for (s in mix) {
            val a = abs(s)
            if (a > peak) peak = a
        }
        val norm = (headroom / peak).coerceAtMost(1.2f)
        return ShortArray(mix.size) { i ->
            val v = tanh((mix[i] * norm).toDouble()).toFloat()
            (v * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    /**
     * Synthesizes a cheerful, relaxing 20-second seamless looping puzzle soundtrack.
     */
    private fun synthesizeRelaxingPuzzleLoop(): ShortArray {
        val bpm = 96.0
        val beatSec = 60.0 / bpm
        val totalBeats = 32
        val totalSamples = (totalBeats * beatSec * sampleRate).toInt()
        val mix = FloatArray(totalSamples)

        fun midiToHz(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

        fun addTone(
            startBeat: Double,
            durationBeats: Double,
            freqHz: Double,
            gain: Float,
            decayRate: Double,
            h2: Float = 0.18f,
            h3: Float = 0.05f,
            h4: Float = 0f,
            attackSec: Double = 0.012
        ) {
            val startIdx = (startBeat * beatSec * sampleRate).toInt()
            val lenSamples = (durationBeats * beatSec * sampleRate).toInt()
            for (i in 0 until lenSamples) {
                val t = i.toDouble() / sampleRate
                val attack = if (t < attackSec) (t / attackSec) else 1.0
                val releaseFade = if (i > lenSamples - 600) (lenSamples - i) / 600.0 else 1.0
                val env = (attack * exp(-decayRate * t) * releaseFade).toFloat()
                val phase = 2.0 * PI * freqHz * t
                val wave = (
                    sin(phase) +
                        h2 * sin(2.0 * phase) +
                        h3 * sin(3.0 * phase) +
                        h4 * sin(4.0 * phase)
                    ).toFloat()
                val idx = (startIdx + i) % totalSamples
                mix[idx] += wave * env * gain
            }
        }

        val chords = listOf(
            listOf(48, 55, 60, 64, 71),
            listOf(45, 52, 57, 60, 67),
            listOf(41, 48, 53, 57, 64),
            listOf(43, 50, 55, 59, 64),
            listOf(40, 47, 52, 55, 62),
            listOf(45, 52, 57, 60, 67),
            listOf(50, 57, 60, 65, 69),
            listOf(43, 50, 55, 60, 62)
        )
        chords.forEachIndexed { bar, notes ->
            val barStart = bar * 4.0
            notes.forEachIndexed { nIdx, midi ->
                addTone(
                    startBeat = barStart + nIdx * 0.12,
                    durationBeats = 3.8,
                    freqHz = midiToHz(midi),
                    gain = 0.085f,
                    decayRate = 1.45,
                    h2 = 0.22f,
                    h3 = 0.06f,
                    attackSec = 0.018
                )
            }
            addTone(
                startBeat = barStart + 2.5,
                durationBeats = 1.5,
                freqHz = midiToHz(notes[2]),
                gain = 0.055f,
                decayRate = 2.0,
                h2 = 0.16f
            )
        }

        val marimbaMelody = listOf(
            0.0 to 72, 0.5 to 76, 1.0 to 79, 2.0 to 76, 3.0 to 74,
            4.0 to 72, 4.5 to 69, 5.0 to 72, 6.0 to 76, 7.0 to 72,
            8.0 to 77, 8.5 to 76, 9.0 to 72, 10.0 to 69, 11.0 to 72,
            12.0 to 74, 12.5 to 76, 13.0 to 79, 14.5 to 74,
            16.0 to 76, 16.5 to 79, 17.0 to 83, 18.0 to 79, 19.0 to 76,
            20.0 to 72, 20.5 to 76, 21.0 to 79, 22.0 to 76, 23.0 to 72,
            24.0 to 74, 24.5 to 77, 25.0 to 76, 26.0 to 72, 27.0 to 69,
            28.0 to 74, 29.0 to 76, 30.0 to 74, 31.0 to 71
        )
        for ((beat, midi) in marimbaMelody) {
            addTone(
                startBeat = beat,
                durationBeats = 0.85,
                freqHz = midiToHz(midi),
                gain = 0.15f,
                decayRate = 6.2,
                h2 = 0.08f,
                h3 = 0.03f,
                h4 = 0.14f,
                attackSec = 0.004
            )
        }

        val bellNotes = listOf(
            0.0 to 84, 3.5 to 88, 8.0 to 86, 12.0 to 83,
            16.0 to 88, 19.5 to 91, 24.0 to 89, 28.0 to 86
        )
        for ((beat, midi) in bellNotes) {
            addTone(
                startBeat = beat,
                durationBeats = 2.4,
                freqHz = midiToHz(midi),
                gain = 0.055f,
                decayRate = 2.6,
                h2 = 0.04f,
                h3 = 0.12f,
                attackSec = 0.003
            )
        }

        val rng = Random(42)
        for (beat in 0 until totalBeats) {
            if (beat % 2 == 0) {
                addTone(
                    startBeat = beat.toDouble(),
                    durationBeats = 0.15,
                    freqHz = 155.0,
                    gain = 0.07f,
                    decayRate = 28.0,
                    h2 = 0.1f,
                    attackSec = 0.002
                )
            }
            val shakerStart = ((beat + 0.5) * beatSec * sampleRate).toInt()
            val shakerLen = (0.045 * sampleRate).toInt()
            for (i in 0 until shakerLen) {
                val t = i.toDouble() / sampleRate
                val env = exp(-65.0 * t).toFloat()
                val noise = (rng.nextFloat() * 2f - 1f) * 0.025f * env
                mix[(shakerStart + i) % totalSamples] += noise
            }
        }

        return normalizeToShortArray(mix, headroom = 0.82f)
    }

    /** Crisp electronic bubble launch whoosh-pop */
    private fun synthShoot(): ShortArray {
        val len = (0.15 * sampleRate).toInt()
        val mix = FloatArray(len)
        for (i in 0 until len) {
            val t = i.toDouble() / sampleRate
            val freq = 260.0 + 580.0 * (t / 0.15).pow(0.85)
            val env = sin(PI * t / 0.15) * exp(-9.5 * t)
            val fm = sin(2.0 * PI * freq * 2.0 * t) * 0.35
            val wave = sin(2.0 * PI * freq * t + fm) * 0.82 + sin(4.0 * PI * freq * t) * 0.25
            mix[i] = (wave * env).toFloat()
        }
        return normalizeToShortArray(mix, 0.86f)
    }

    /** Energetic glossy electronic pop that climbs brightly with combo count */
    private fun synthPop(comboCount: Int): ShortArray {
        val len = (0.20 * sampleRate).toInt()
        val pitchScale = 1.0 + (comboCount.coerceIn(1, 9) - 1) * 0.10
        val baseFreq = 500.0 * pitchScale
        val mix = FloatArray(len)
        for (i in 0 until len) {
            val t = i.toDouble() / sampleRate
            val freq = baseFreq * (1.0 + 0.85 * (t / 0.20))
            val env = exp(-19.0 * t) * (1.0 - exp(-260.0 * t))
            val sparkle = sin(2.0 * PI * (baseFreq * 2.5) * t) * exp(-26.0 * t) * 0.38
            val body = (sin(2.0 * PI * freq * t) + 0.32 * sin(4.0 * PI * freq * t)) * env
            mix[i] = (body + sparkle).toFloat()
        }
        return normalizeToShortArray(mix, 0.88f)
    }

    /**
     * Exciting Electronic Arcade Big Clear / Mega Drop Cascade!
     * Sub-bass impact + sparkling rising FM synth arpeggio + celebratory shimmer chord.
     */
    private fun synthBigClear(mega: Boolean): ShortArray {
        val dur = if (mega) 1.05 else 0.78
        val len = (dur * sampleRate).toInt()
        val mix = FloatArray(len)

        // 1. Punchy electronic sub-bass drop at impact
        val bassLen = (0.26 * sampleRate).toInt().coerceAtMost(len)
        for (i in 0 until bassLen) {
            val t = i.toDouble() / sampleRate
            val f = 145.0 * exp(-5.2 * t) + 52.0
            val env = exp(-10.0 * t) * (1.0 - exp(-200.0 * t))
            mix[i] += (sin(2.0 * PI * f * t) * env * 0.72).toFloat()
        }

        // 2. Electrifying rising synth cascade (C5 -> E5 -> G5 -> B5 -> C6 -> E6 -> G6 -> C7)
        val arpNotes = if (mega) {
            doubleArrayOf(523.25, 659.25, 783.99, 987.77, 1046.50, 1318.51, 1567.98, 2093.00)
        } else {
            doubleArrayOf(523.25, 659.25, 783.99, 1046.50, 1318.51, 1567.98)
        }
        val stepSec = if (mega) 0.068 else 0.072
        for (n in arpNotes.indices) {
            val startIdx = (n * stepSec * sampleRate).toInt()
            val noteLen = ((dur - n * stepSec) * sampleRate).toInt().coerceAtLeast(0)
            val f = arpNotes[n]
            for (j in 0 until noteLen) {
                val idx = startIdx + j
                if (idx >= len) break
                val lt = j.toDouble() / sampleRate
                val env = (1.0 - exp(-220.0 * lt)) * exp(-5.4 * lt)
                // Bright FM electronic bell-synth timbre
                val mod = sin(2.0 * PI * f * 2.0 * lt) * (0.9 * exp(-12.0 * lt))
                val s = sin(2.0 * PI * f * lt + mod) * 0.65 +
                    sin(2.0 * PI * f * 1.5 * lt) * 0.22 +
                    sin(2.0 * PI * f * 3.0 * lt) * 0.13
                mix[idx] += (s * env * 0.30).toFloat()
            }
        }

        // 3. Final shimmering synth pad chord for mega drops
        if (mega) {
            val chordStart = (0.42 * sampleRate).toInt()
            val chordFreqs = doubleArrayOf(523.25, 783.99, 1046.50, 1567.98)
            for (i in chordStart until len) {
                val lt = (i - chordStart).toDouble() / sampleRate
                val env = (1.0 - exp(-30.0 * lt)) * exp(-3.4 * lt)
                var c = 0.0
                for (cf in chordFreqs) {
                    c += sin(2.0 * PI * cf * lt) * 0.14
                }
                mix[i] += (c * env).toFloat()
            }
        }

        return normalizeToShortArray(mix, 0.92f)
    }

    /** Punchy electronic Bomb Blast shockwave */
    private fun synthBombBlast(): ShortArray {
        val dur = 0.56
        val len = (dur * sampleRate).toInt()
        val mix = FloatArray(len)
        val rng = Random(77)
        for (i in 0 until len) {
            val t = i.toDouble() / sampleRate
            val subFreq = 190.0 * exp(-7.5 * t) + 38.0
            val sub = sin(2.0 * PI * subFreq * t) * exp(-6.0 * t) * 0.85
            val crackle = (rng.nextDouble() * 2.0 - 1.0) * exp(-11.5 * t) * 0.52
            val zap = sin(2.0 * PI * (680.0 * exp(-8.0 * t) + 120.0) * t) * exp(-9.0 * t) * 0.35
            mix[i] = (sub + crackle + zap).toFloat()
        }
        return normalizeToShortArray(mix, 0.94f)
    }

    /** Crisp 2-tone electronic swap chirp */
    private fun synthSwap(): ShortArray {
        val len = (0.14 * sampleRate).toInt()
        val mix = FloatArray(len)
        for (i in 0 until len) {
            val t = i.toDouble() / sampleRate
            val freq = if (t < 0.065) 540.0 else 740.0
            val lt = if (t < 0.065) t else t - 0.065
            val env = exp(-20.0 * lt) * (1.0 - exp(-260.0 * lt))
            mix[i] = ((sin(2.0 * PI * freq * t) + 0.28 * sin(4.0 * PI * freq * t)) * env).toFloat()
        }
        return normalizeToShortArray(mix, 0.82f)
    }

    /** Deep warning swoosh when descending rows shift down */
    private fun synthRowDescend(): ShortArray {
        val len = (0.30 * sampleRate).toInt()
        val mix = FloatArray(len)
        for (i in 0 until len) {
            val t = i.toDouble() / sampleRate
            val freq = 320.0 - 165.0 * (t / 0.30)
            val env = sin(PI * t / 0.30) * exp(-4.2 * t)
            val s = (sin(2.0 * PI * freq * t) * 0.78 + sin(3.0 * PI * freq * t) * 0.22) * env
            mix[i] = s.toFloat()
        }
        return normalizeToShortArray(mix, 0.82f)
    }

    /** High-energy electronic power-up arpeggio when activating a booster */
    private fun synthBooster(): ShortArray {
        val len = (0.42 * sampleRate).toInt()
        val mix = FloatArray(len)
        val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.50, 1318.51)
        val step = 0.072
        for (n in notes.indices) {
            val startIdx = (n * step * sampleRate).toInt()
            for (j in startIdx until len) {
                val lt = (j - startIdx).toDouble() / sampleRate
                val env = (1.0 - exp(-200.0 * lt)) * exp(-8.5 * lt)
                val f = notes[n]
                val s = sin(2.0 * PI * f * lt) * 0.7 + sin(4.0 * PI * f * lt) * 0.3
                mix[j] += (s * env * 0.35).toFloat()
            }
        }
        return normalizeToShortArray(mix, 0.86f)
    }

    /** Attention-grabbing urgent electronic double-pulse when balls drop below 5 */
    private fun synthLowShotsWarning(): ShortArray {
        val len = (0.46 * sampleRate).toInt()
        val mix = FloatArray(len)
        val pulses = listOf(0.0 to 622.25, 0.20 to 783.99) // Eb5 -> G5 urgent arcade chime
        for ((startSec, freq) in pulses) {
            val startIdx = (startSec * sampleRate).toInt()
            val pulseLen = (0.19 * sampleRate).toInt()
            for (j in 0 until pulseLen) {
                val idx = startIdx + j
                if (idx >= len) break
                val lt = j.toDouble() / sampleRate
                val env = (1.0 - exp(-220.0 * lt)) * exp(-12.0 * lt)
                val s = sin(2.0 * PI * freq * lt) * 0.72 + sin(2.0 * PI * freq * 2.0 * lt) * 0.28
                mix[idx] += (s * env * 0.75).toFloat()
            }
        }
        return normalizeToShortArray(mix, 0.86f)
    }

    /** Bright electronic recharge sweep when +5 or +3 Extra Balls are rewarded */
    private fun synthExtraBallsPowerUp(): ShortArray {
        val len = (0.62 * sampleRate).toInt()
        val mix = FloatArray(len)
        val notes = doubleArrayOf(440.0, 554.37, 659.25, 880.0, 1108.73, 1318.51)
        val step = 0.065
        for (n in notes.indices) {
            val startIdx = (n * step * sampleRate).toInt()
            for (j in startIdx until len) {
                val lt = (j - startIdx).toDouble() / sampleRate
                val env = (1.0 - exp(-240.0 * lt)) * exp(-6.8 * lt)
                val f = notes[n]
                val fm = sin(2.0 * PI * f * 2.0 * lt) * 0.5 * exp(-10.0 * lt)
                mix[j] += (sin(2.0 * PI * f * lt + fm) * env * 0.34).toFloat()
            }
        }
        return normalizeToShortArray(mix, 0.90f)
    }

    /** Sparkling arcade coin claim double-chime */
    private fun synthCoinReward(): ShortArray {
        val len = (0.38 * sampleRate).toInt()
        val mix = FloatArray(len)
        val notes = listOf(0.0 to 987.77, 0.09 to 1318.51) // B5 -> E6 iconic coin sparkle
        for ((startSec, f) in notes) {
            val startIdx = (startSec * sampleRate).toInt()
            for (j in startIdx until len) {
                val lt = (j - startIdx).toDouble() / sampleRate
                val env = (1.0 - exp(-300.0 * lt)) * exp(-9.5 * lt)
                mix[j] += ((sin(2.0 * PI * f * lt) * 0.75 + sin(4.0 * PI * f * lt) * 0.25) * env * 0.65).toFloat()
            }
        }
        return normalizeToShortArray(mix, 0.86f)
    }

    /**
     * Full Celebratory Electronic Victory Fanfare when clearing a level!
     * Layered triumphant brassy synth melody + sparkling upper bells + warm bass resolution.
     */
    private fun synthLevelComplete(): ShortArray {
        val dur = 1.38
        val len = (dur * sampleRate).toInt()
        val mix = FloatArray(len)

        // Triumphant rising electronic fanfare notes (startSec, freqHz, decay)
        val lead = listOf(
            Triple(0.00, 523.25, 7.0),   // C5
            Triple(0.10, 659.25, 7.0),   // E5
            Triple(0.20, 783.99, 6.5),   // G5
            Triple(0.32, 1046.50, 4.5),  // C6
            Triple(0.46, 987.77, 7.5),   // B5
            Triple(0.56, 1046.50, 3.0),  // C6 (hold)
            Triple(0.56, 1318.51, 3.0),  // E6 (harmony)
            Triple(0.56, 1567.98, 2.8)   // G6 (sparkle top)
        )

        for ((startSec, f, decay) in lead) {
            val startIdx = (startSec * sampleRate).toInt()
            for (j in startIdx until len) {
                val lt = (j - startIdx).toDouble() / sampleRate
                val env = (1.0 - exp(-180.0 * lt)) * exp(-decay * lt)
                // Electronic synth brass harmonic blend
                val s = sin(2.0 * PI * f * lt) * 0.62 +
                    sin(4.0 * PI * f * lt) * 0.24 +
                    sin(6.0 * PI * f * lt) * 0.14
                mix[j] += (s * env * 0.28).toFloat()
            }
        }

        // Warm celebratory bass foundation on start and final chord
        val bassHits = listOf(0.0 to 130.81, 0.32 to 196.00, 0.56 to 261.63)
        for ((startSec, bf) in bassHits) {
            val startIdx = (startSec * sampleRate).toInt()
            for (j in startIdx until len) {
                val lt = (j - startIdx).toDouble() / sampleRate
                val env = (1.0 - exp(-150.0 * lt)) * exp(-3.5 * lt)
                mix[j] += (sin(2.0 * PI * bf * lt) * env * 0.34).toFloat()
            }
        }

        // Sparkling high electronic fairy chimes at the climax
        val sparkles = doubleArrayOf(1567.98, 2093.00, 2637.02)
        sparkles.forEachIndexed { idx, sf ->
            val startIdx = ((0.64 + idx * 0.08) * sampleRate).toInt()
            for (j in startIdx until len) {
                val lt = (j - startIdx).toDouble() / sampleRate
                val env = exp(-7.5 * lt)
                mix[j] += (sin(2.0 * PI * sf * lt) * env * 0.15).toFloat()
            }
        }

        return normalizeToShortArray(mix, 0.92f)
    }

    /**
     * Unmistakable dramatic Out-of-Balls / Game Over electronic power-down effect!
     * Descending pitch-bent retro-arcade synth + low dramatic thud so the player immediately feels it.
     */
    private fun synthGameOver(): ShortArray {
        val dur = 1.05
        val len = (dur * sampleRate).toInt()
        val mix = FloatArray(len)

        // Descending sad/dramatic electronic wah-wah tones: G4 -> F#4 -> F4 -> E4 -> C4 (pitch-bent down)
        val notes = listOf(
            Triple(0.00, 392.00, 0.17),
            Triple(0.17, 369.99, 0.17),
            Triple(0.34, 349.23, 0.17),
            Triple(0.51, 311.13, 0.52)
        )
        for ((startSec, baseFreq, noteDur) in notes) {
            val startIdx = (startSec * sampleRate).toInt()
            val noteLen = (noteDur * sampleRate).toInt()
            val isFinal = noteDur > 0.3
            for (j in 0 until noteLen) {
                val idx = startIdx + j
                if (idx >= len) break
                val lt = j.toDouble() / sampleRate
                val bend = if (isFinal) (1.0 - 0.32 * (lt / noteDur)) else (1.0 - 0.04 * (lt / noteDur))
                val vibrato = if (isFinal) (1.0 + 0.015 * sin(2.0 * PI * 7.5 * lt)) else 1.0
                val f = baseFreq * bend * vibrato
                val env = (1.0 - exp(-120.0 * lt)) * exp(-(if (isFinal) 3.6 else 6.5) * lt)
                // Warm saw-like electronic synth wave
                val s = sin(2.0 * PI * f * lt) * 0.65 +
                    sin(4.0 * PI * f * lt) * 0.25 +
                    sin(6.0 * PI * f * lt) * 0.15
                mix[idx] += (s * env * 0.58).toFloat()
            }
        }

        // Low dramatic sub-bass power-down boom on the final note
        val boomStart = (0.51 * sampleRate).toInt()
        for (i in boomStart until len) {
            val lt = (i - boomStart).toDouble() / sampleRate
            val bf = 115.0 * exp(-3.5 * lt) + 42.0
            val env = exp(-4.8 * lt)
            mix[i] += (sin(2.0 * PI * bf * lt) * env * 0.50).toFloat()
        }

        return normalizeToShortArray(mix, 0.90f)
    }

    private fun synthButtonClick(): ShortArray {
        val len = (0.065 * sampleRate).toInt()
        val mix = FloatArray(len)
        for (i in 0 until len) {
            val t = i.toDouble() / sampleRate
            val env = exp(-52.0 * t)
            mix[i] = ((sin(2.0 * PI * 760.0 * t) * 0.75 + sin(2.0 * PI * 1520.0 * t) * 0.25) * env).toFloat()
        }
        return normalizeToShortArray(mix, 0.78f)
    }
}
