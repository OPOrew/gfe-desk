package com.gfedesk.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.gfedesk.app.Chapter
import com.gfedesk.app.ChoiceState
import com.gfedesk.app.Entry
import com.gfedesk.app.Mark
import com.gfedesk.app.Question
import com.gfedesk.app.QuestionClock
import com.gfedesk.app.RunMode
import com.gfedesk.app.Sound
import com.gfedesk.app.Status
import com.gfedesk.app.choiceState
import com.gfedesk.app.markKey

@Composable
fun RunnerScreen(
    chapter: Chapter,
    mode: RunMode,
    attempt: Int,
    marks: Map<String, Mark>,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    record: (chapterId: String, questionId: String, mark: Mark) -> Unit,
    onBackToChapter: () -> Unit,
    onReplay: () -> Unit,
    onStart: (RunMode) -> Unit,
) {
    val runKey = "${chapter.id}-$mode-$attempt"

    // The queue is fixed when the run starts, like the web version's useState initializer.
    val queue = remember(runKey) {
        if (mode == RunMode.MISSED) {
            chapter.questions.filter { marks[markKey(chapter.id, it.id)] == Mark.WRONG }
        } else {
            chapter.questions
        }
    }

    if (queue.isEmpty()) {
        Box(Modifier.fillMaxSize().background(Gfe.Paper)) {
            FrameColumn(Modifier.statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 24.dp)) {
                BackLink("ATA ${chapter.ata}", onBackToChapter)
                DisplayText("Nothing missed", 30.sp, Modifier.padding(top = 24.dp))
                Body(
                    "No wrong marks on this chapter yet. Take the full paper first — misses collect here.",
                    Modifier.padding(top = 12.dp),
                    color = Gfe.Muted,
                    size = 16.sp,
                )
                GfeButton(
                    "Start the full paper",
                    onClick = { onStart(RunMode.ALL) },
                    modifier = Modifier.padding(top = 24.dp).fillMaxWidth(),
                )
            }
        }
        return
    }

    var index by remember(runKey) { mutableIntStateOf(0) }
    var picked by remember(runKey) { mutableStateOf<String?>(null) }
    val log = remember(runKey) { mutableStateListOf<Entry>() }
    var done by remember(runKey) { mutableStateOf(false) }
    val clock = remember(runKey) { QuestionClock() }

    // Restart the clock for each question; pause it while the app is in the background.
    LaunchedEffect(runKey, index, done) { clock.reset(active = !done) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, clock) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> clock.pause()
                Lifecycle.Event.ON_START -> clock.resume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (done) {
        ResultsScreen(
            chapter = chapter,
            mode = mode,
            log = log.toList(),
            onReplay = onReplay,
            onStart = onStart,
            onBackToChapter = onBackToChapter,
        )
        return
    }

    val question = queue[index]
    val locked = picked != null
    val isLast = index + 1 >= queue.size
    val correctChoice = question.choices.firstOrNull { it.key == question.answer }
    val pickedChoice = question.choices.firstOrNull { it.key == picked }
    val right = log.count { it.status == Status.RIGHT }
    val wrong = log.count { it.status == Status.WRONG }

    fun next() {
        if (isLast) {
            done = true
            return
        }
        index += 1
        picked = null
    }

    fun choose(key: String) {
        if (locked) return
        val ms = clock.stop()
        val ok = key == question.answer
        picked = key
        record(chapter.id, question.id, if (ok) Mark.RIGHT else Mark.WRONG)
        log.add(Entry(question, if (ok) Status.RIGHT else Status.WRONG, key, ms))
        if (soundEnabled) Sound.playResult(ok)
    }

    fun skip() {
        if (locked) return
        val ms = clock.stop()
        log.add(Entry(question, Status.SKIPPED, null, ms))
        next()
    }

    Box(Modifier.fillMaxSize().background(Gfe.Paper)) {
        FrameColumn(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    BackLink("ATA ${chapter.ata}", onBackToChapter)
                    Box(
                        Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)).clickable(onClick = onToggleSound),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = if (soundEnabled) "Sound on. Tap to mute." else "Sound off. Tap to turn on.",
                            tint = Gfe.Muted,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Row(
                    Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${index + 1} of ${queue.size}", color = Gfe.Muted, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Tally(Gfe.Good, right, "Correct", Icons.Filled.Check)
                        Tally(Gfe.Bad, wrong, "Wrong", Icons.Filled.Close)
                    }
                }
                Box(Modifier.padding(top = 8.dp)) {
                    ProgressBar(((index + if (locked) 1 else 0).toFloat() / queue.size) * 100f)
                }

                Eyebrow("ATA ${chapter.ata} · Question ${question.id}", modifier = Modifier.padding(top = 12.dp))
                Text(
                    question.prompt,
                    color = Gfe.Ink,
                    fontFamily = Gfe.Display,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    lineHeight = 24.sp,
                    modifier = Modifier.padding(top = 4.dp),
                )

                Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    question.choices.forEach { choice ->
                        ChoiceRow(
                            key = choice.key,
                            text = choice.text,
                            state = choiceState(choice.key, question, picked),
                            onClick = if (locked) null else ({ choose(choice.key) }),
                        )
                    }
                }

                if (locked && pickedChoice != null && correctChoice != null) {
                    Column(Modifier.padding(top = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val isRight = pickedChoice.key == question.answer
                        NoteCard(
                            heading = if (isRight) "Why this is right" else "What you picked",
                            body = pickedChoice.note,
                            good = isRight,
                        )
                        if (!isRight) {
                            NoteCard(
                                heading = "Keyed answer · ${correctChoice.key}",
                                title = correctChoice.text,
                                body = correctChoice.note,
                                good = true,
                                headingColor = Gfe.Good,
                            )
                        }
                        EveryChoice(question)
                    }
                }
            }

            // Actions stay pinned to the bottom of the screen so they never scroll away.
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(Gfe.Paper)
                    .border(BorderStroke(1.dp, Gfe.Line))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                if (locked) {
                    GfeButton(
                        if (isLast) "See the results" else "Next question",
                        onClick = ::next,
                        trailing = Icons.AutoMirrored.Filled.ArrowForward,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                    )
                } else {
                    GfeButton(
                        if (isLast) "Skip and see results" else "Skip",
                        onClick = ::skip,
                        variant = ButtonVariant.LINE,
                        trailing = Icons.Filled.SkipNext,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Tally(tone: Color, count: Int, label: String, icon: ImageVector) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier.size(20.dp).clip(CircleShape).border(BorderStroke(2.dp, tone), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = label, tint = tone, modifier = Modifier.size(14.dp))
        }
        Text(count.toString(), color = tone, fontSize = 16.sp, fontWeight = FontWeight.Medium)
    }
}

/** One answer option. Pass onClick = null once the choice is locked. */
@Composable
fun ChoiceRow(key: String, text: String, state: ChoiceState, onClick: (() -> Unit)?) {
    val (border, bg) = when (state) {
        ChoiceState.IDLE -> Gfe.Line to Gfe.Sheet
        ChoiceState.RIGHT -> Gfe.Good to Gfe.GoodSoft
        ChoiceState.WRONG -> Gfe.Bad to Gfe.BadSoft
        ChoiceState.REVEAL -> Gfe.Good to Gfe.Sheet
    }
    val shape = RoundedCornerShape(12.dp)
    var m = Modifier
        .fillMaxWidth()
        .heightIn(min = 44.dp)
        .clip(shape)
        .background(bg, shape)
        .border(BorderStroke(1.dp, border), shape)
    if (onClick != null) m = m.clickable(onClick = onClick)

    Row(m.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val badgeBg = when (state) {
            ChoiceState.RIGHT -> Gfe.Good
            ChoiceState.WRONG -> Gfe.Bad
            else -> Gfe.Paper
        }
        val badgeFg = if (state == ChoiceState.RIGHT || state == ChoiceState.WRONG) Gfe.Sheet else Gfe.Ink
        Box(
            Modifier.size(24.dp).clip(RoundedCornerShape(6.dp)).background(badgeBg),
            contentAlignment = Alignment.Center,
        ) {
            Text(key, color = badgeFg, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
        Body(text, Modifier.padding(top = 2.dp), size = 14.sp)
    }
}

@Composable
fun NoteCard(
    heading: String,
    body: String,
    good: Boolean,
    title: String? = null,
    headingColor: Color = Gfe.Ink,
) {
    SheetCard(
        Modifier.fillMaxWidth(),
        border = if (good) Gfe.Good else Gfe.Bad,
        background = if (good) Gfe.GoodSoft else Gfe.BadSoft,
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Eyebrow(heading, color = headingColor)
            if (title != null) Body(title, Modifier.padding(top = 4.dp), weight = FontWeight.Medium)
            Body(body, Modifier.padding(top = 4.dp))
        }
    }
}

/** Collapsible "Every choice on this item" list (the web version's <details>). */
@Composable
fun EveryChoice(question: Question) {
    var open by remember(question.id) { mutableStateOf(false) }
    SheetCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                (if (open) "▾ " else "▸ ") + "Every choice on this item",
                color = Gfe.Ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.fillMaxWidth().heightIn(min = 32.dp).clickable { open = !open },
            )
            if (open) {
                Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    question.choices.forEach { choice ->
                        Column {
                            Body(
                                "${choice.key}. ${choice.text}" + if (choice.key == question.answer) " — keyed" else "",
                                weight = FontWeight.Medium,
                            )
                            Body(choice.note, color = Gfe.Muted)
                        }
                    }
                }
            }
        }
    }
}
