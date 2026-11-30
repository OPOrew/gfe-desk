package com.gfedesk.app

import android.app.Application
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.pow
import kotlin.math.sin

// ---------- sound (port of src/lib/sound.ts) ----------

object Sound {
    private const val RATE = 44100

    private enum class Wave { SINE, TRIANGLE }

    private data class Tone(
        val freq: Double,
        val start: Double,
        val length: Double,
        val wave: Wave,
        val peak: Double,
    )

    /** Right: a small two-note rising chime. Wrong: a soft, low two-note drop. */
    fun playResult(ok: Boolean) {
        val tones = if (ok) {
            listOf(
                Tone(659.25, 0.0, 0.20, Wave.SINE, 0.18),
                Tone(987.77, 0.09, 0.32, Wave.SINE, 0.15),
            )
        } else {
            listOf(
                Tone(220.0, 0.0, 0.24, Wave.TRIANGLE, 0.20),
                Tone(164.81, 0.13, 0.36, Wave.TRIANGLE, 0.20),
            )
        }
        Thread {
            try {
                val seconds = tones.maxOf { it.start + it.length } + 0.05
                val samples = (seconds * RATE).toInt()
                val mix = DoubleArray(samples)
                for (t in tones) render(t, mix)
                val pcm = ShortArray(samples) { i -> (mix[i].coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort() }

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep((seconds * 1000).toLong() + 100)
                track.release()
            } catch (_: Throwable) {
                // audio is optional; never break the quiz over it
            }
        }.start()
    }

    /** Same envelope as the web version: 0.0001 -> peak over 15 ms, then exponential decay to 0.0001. */
    private fun render(tone: Tone, out: DoubleArray) {
        val floor = 0.0001
        val attack = 0.015
        val first = (tone.start * RATE).toInt()
        val count = (tone.length * RATE).toInt()
        for (n in 0 until count) {
            val idx = first + n
            if (idx >= out.size) break
            val t = n.toDouble() / RATE
            val env = if (t < attack) {
                floor * (tone.peak / floor).pow(t / attack)
            } else {
                tone.peak * (floor / tone.peak).pow((t - attack) / (tone.length - attack))
            }
            val phase = 2 * PI * tone.freq * t
            val wave = when (tone.wave) {
                Wave.SINE -> sin(phase)
                Wave.TRIANGLE -> (2 / PI) * asin(sin(phase))
            }
            out[idx] += wave * env
        }
    }
}

// ---------- navigation ----------

sealed interface Screen {
    data object Home : Screen
    data class ChapterDetail(val id: String) : Screen
    data class Run(val id: String, val mode: RunMode, val attempt: Int = 0) : Screen
}

// ---------- state: progress marks, sound preference, back stack ----------

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("gfe-desk", Context.MODE_PRIVATE)

    val chapters: List<Chapter> = ChapterRepository.load(app)

    // Marks stay on this device, keyed "chapterId:questionId" like the web version.
    var marks by mutableStateOf(loadMarks())
        private set

    var soundEnabled by mutableStateOf(prefs.getString(SOUND_KEY, "on") != "off")
        private set

    val stack = mutableStateListOf<Screen>(Screen.Home)

    val current: Screen get() = stack.last()

    fun chapter(id: String): Chapter? = chapters.firstOrNull { it.id == id }

    // --- progress

    fun record(chapterId: String, questionId: String, mark: Mark) {
        marks = marks + (markKey(chapterId, questionId) to mark)
        saveMarks()
    }

    fun clearChapter(chapterId: String) {
        marks = marks.filterKeys { !it.startsWith("$chapterId:") }
        saveMarks()
    }

    private fun loadMarks(): Map<String, Mark> {
        return try {
            val raw = prefs.getString(MARKS_KEY, null) ?: return emptyMap()
            val json = JSONObject(raw)
            buildMap {
                for (key in json.keys()) {
                    when (json.optString(key)) {
                        "right" -> put(key, Mark.RIGHT)
                        "wrong" -> put(key, Mark.WRONG)
                    }
                }
            }
        } catch (_: Exception) {
            emptyMap() // ignore broken local data
        }
    }

    private fun saveMarks() {
        val json = JSONObject()
        for ((key, mark) in marks) json.put(key, if (mark == Mark.RIGHT) "right" else "wrong")
        prefs.edit().putString(MARKS_KEY, json.toString()).apply()
    }

    // --- sound

    fun toggleSound() {
        soundEnabled = !soundEnabled
        prefs.edit().putString(SOUND_KEY, if (soundEnabled) "on" else "off").apply()
        if (soundEnabled) Sound.playResult(true)
    }

    // --- navigation

    fun open(screen: Screen) {
        stack.add(screen)
    }

    /** Swap the top screen, e.g. start a different run without stacking history. */
    fun replace(screen: Screen) {
        stack[stack.lastIndex] = screen
    }

    fun back(): Boolean {
        if (stack.size <= 1) return false
        stack.removeAt(stack.lastIndex)
        return true
    }

    fun goHome() {
        stack.clear()
        stack.add(Screen.Home)
    }

    fun goChapter(id: String) {
        stack.clear()
        stack.add(Screen.Home)
        stack.add(Screen.ChapterDetail(id))
    }

    private companion object {
        const val MARKS_KEY = "gfe-desk-marks"
        const val SOUND_KEY = "gfe-desk-sound"
    }
}
