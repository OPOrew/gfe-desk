package com.gfedesk.app

import android.content.Context
import android.os.SystemClock
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.roundToLong

// ---------- data (port of src/data/types.ts) ----------

data class Choice(
    val key: String,
    val text: String,
    /** Why this option is the keyed answer, or what it actually refers to if it is not. */
    val note: String,
)

data class Question(
    val id: String,
    val prompt: String,
    val choices: List<Choice>,
    val answer: String,
)

data class Note(val title: String, val body: String)

data class Chapter(
    val id: String,
    val ata: String,
    val title: String,
    val blurb: String,
    val papers: String,
    val notes: List<Note>,
    val questions: List<Question>,
)

enum class Mark { RIGHT, WRONG }

enum class Status(val label: String) {
    RIGHT("Right"),
    WRONG("Wrong"),
    SKIPPED("Skipped"),
}

enum class RunMode { ALL, MISSED }

/** One line of the session log: what happened on a single question. */
data class Entry(
    val question: Question,
    val status: Status,
    val picked: String?,
    /** Milliseconds spent on the question, from showing it until answering or skipping. */
    val ms: Long,
)

/** Loads the chapters that were exported from the web app into assets/chapters.json. */
object ChapterRepository {
    fun load(context: Context): List<Chapter> {
        val raw = context.assets.open("chapters.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val array = JSONArray(raw)
        return List(array.length()) { parseChapter(array.getJSONObject(it)) }
    }

    private fun parseChapter(o: JSONObject): Chapter {
        val notes = o.getJSONArray("notes")
        val questions = o.getJSONArray("questions")
        return Chapter(
            id = o.getString("id"),
            ata = o.getString("ata"),
            title = o.getString("title"),
            blurb = o.getString("blurb"),
            papers = o.getString("papers"),
            notes = List(notes.length()) {
                val n = notes.getJSONObject(it)
                Note(n.getString("title"), n.getString("body"))
            },
            questions = List(questions.length()) { parseQuestion(questions.getJSONObject(it)) },
        )
    }

    private fun parseQuestion(o: JSONObject): Question {
        val choices = o.getJSONArray("choices")
        return Question(
            id = o.getString("id"),
            prompt = o.getString("prompt"),
            answer = o.getString("answer"),
            choices = List(choices.length()) {
                val c = choices.getJSONObject(it)
                Choice(c.getString("key"), c.getString("text"), c.getString("note"))
            },
        )
    }
}

// ---------- quiz helpers (port of src/lib/quiz.ts) ----------

enum class ChoiceState { IDLE, RIGHT, WRONG, REVEAL }

fun choiceState(key: String, question: Question, picked: String?): ChoiceState {
    if (picked == null) return ChoiceState.IDLE
    if (key == question.answer && key == picked) return ChoiceState.RIGHT
    if (key == picked) return ChoiceState.WRONG
    if (key == question.answer) return ChoiceState.REVEAL
    return ChoiceState.IDLE
}

/** m:ss, e.g. 0:07 or 12:03. */
fun fmtTime(ms: Long): String {
    val total = max(0L, (ms / 1000.0).roundToLong())
    val minutes = total / 60
    val seconds = total % 60
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}

fun markKey(chapterId: String, questionId: String) = "$chapterId:$questionId"

/**
 * Times one question at a time. [reset] restarts the clock, [pause]/[resume] are driven by the app
 * going to the background and back, and [stop] freezes it and returns the milliseconds.
 */
class QuestionClock {
    private var carried = 0L
    private var startedAt: Long? = null
    private var running = false

    fun reset(active: Boolean, visible: Boolean = true) {
        carried = 0L
        running = active
        startedAt = if (active && visible) SystemClock.elapsedRealtime() else null
    }

    fun pause() {
        if (!running) return
        startedAt?.let {
            carried += SystemClock.elapsedRealtime() - it
            startedAt = null
        }
    }

    fun resume() {
        if (running && startedAt == null) startedAt = SystemClock.elapsedRealtime()
    }

    fun stop(): Long {
        val now = SystemClock.elapsedRealtime()
        val ms = carried + (startedAt?.let { now - it } ?: 0L)
        carried = ms
        startedAt = null
        running = false
        return ms
    }
}
