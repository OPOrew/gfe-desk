package com.gfedesk.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gfedesk.app.Chapter
import com.gfedesk.app.Entry
import com.gfedesk.app.RunMode
import com.gfedesk.app.Status
import com.gfedesk.app.choiceState
import com.gfedesk.app.fmtTime
import kotlin.math.max

@Composable
fun ResultsScreen(
    chapter: Chapter,
    mode: RunMode,
    log: List<Entry>,
    onReplay: () -> Unit,
    onStart: (RunMode) -> Unit,
    onBackToChapter: () -> Unit,
) {
    var open by rememberSaveable { mutableStateOf<Int?>(null) }

    val right = log.count { it.status == Status.RIGHT }
    val wrong = log.count { it.status == Status.WRONG }
    val skipped = log.count { it.status == Status.SKIPPED }
    val answered = right + wrong
    val totalMs = log.sumOf { it.ms }
    val maxMs = max(1000L, log.maxOfOrNull { it.ms } ?: 0L)
    val opened = open?.let { log.getOrNull(it) }

    // System back closes an opened question first, like the web version's "Back to the graph".
    BackHandler(enabled = opened != null) { open = null }

    Box(Modifier.fillMaxSize().background(Gfe.Paper)) {
        FrameColumn(
            Modifier
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Column(Modifier.padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 24.dp)) {
                if (opened == null) {
                    // ---------- graph view ----------
                    BackLink("ATA ${chapter.ata}", onBackToChapter)
                    Eyebrow("Results", modifier = Modifier.padding(top = 12.dp))
                    Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.Bottom) {
                        DisplayText("$right", 36.sp)
                        Text(
                            " / $answered right",
                            color = Gfe.Muted,
                            fontFamily = Gfe.Display,
                            fontSize = 20.sp,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    Body(closingLine(right, answered), Modifier.padding(top = 4.dp), color = Gfe.Muted)

                    SheetCard(Modifier.padding(top = 16.dp).fillMaxWidth()) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Stat("Right", right.toString(), Modifier.weight(1f), Gfe.Good)
                            Stat("Wrong", wrong.toString(), Modifier.weight(1f), Gfe.Bad)
                            Stat("Skipped", skipped.toString(), Modifier.weight(1f))
                            Stat("Time", fmtTime(totalMs), Modifier.weight(1f))
                        }
                    }

                    Row(
                        Modifier.fillMaxWidth().padding(top = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        DisplayText("Time per question", 20.sp)
                        Text("Tallest bar ${fmtTime(maxMs)}", color = Gfe.Muted, fontSize = 12.sp)
                    }
                    Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        LegendDot(Gfe.Good, "Right")
                        LegendDot(Gfe.Bad, "Wrong")
                        LegendDot(Gfe.Muted.copy(alpha = 0.4f), "Skipped")
                    }

                    // The bars scroll sideways; tap one to open that question.
                    Column(Modifier.padding(top = 12.dp).horizontalScroll(rememberScrollState())) {
                        Row(Modifier.height(144.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
                            log.forEachIndexed { i, item ->
                                val color = when (item.status) {
                                    Status.RIGHT -> Gfe.Good
                                    Status.WRONG -> Gfe.Bad
                                    Status.SKIPPED -> Gfe.Muted.copy(alpha = 0.4f)
                                }
                                Box(
                                    Modifier
                                        .width(28.dp)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(2.dp))
                                        .clickable { open = i },
                                    contentAlignment = Alignment.BottomCenter,
                                ) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight(max(0.04f, item.ms.toFloat() / maxMs))
                                            .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                                            .background(color),
                                    )
                                }
                            }
                        }
                        Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            log.forEach { item ->
                                Text(
                                    item.question.id,
                                    color = Gfe.Muted,
                                    fontSize = 10.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.width(28.dp),
                                )
                            }
                        }
                    }
                    Text("Tap a bar to see that question.", color = Gfe.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))

                    Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (wrong > 0) {
                            GfeButton(
                                "Review the misses",
                                onClick = { if (mode == RunMode.MISSED) onReplay() else onStart(RunMode.MISSED) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        GfeButton(
                            "Retake the chapter",
                            onClick = { if (mode == RunMode.ALL) onReplay() else onStart(RunMode.ALL) },
                            variant = ButtonVariant.LINE,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        GfeButton(
                            "Back to the chapter",
                            onClick = onBackToChapter,
                            variant = ButtonVariant.GHOST,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else {
                    Review(chapter, opened, onBack = { open = null })
                }
            }
        }
    }
}

@Composable
private fun Review(chapter: Chapter, entry: Entry, onBack: () -> Unit) {
    val question = entry.question
    val status = entry.status
    val pickedChoice = question.choices.firstOrNull { it.key == entry.picked }
    val correctChoice = question.choices.firstOrNull { it.key == question.answer }

    BackLink("Back to the graph", onBack)
    Eyebrow("ATA ${chapter.ata} · Question ${question.id}", modifier = Modifier.padding(top = 12.dp))
    Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val (bg, fg) = when (status) {
            Status.RIGHT -> Gfe.GoodSoft to Gfe.Good
            Status.WRONG -> Gfe.BadSoft to Gfe.Bad
            Status.SKIPPED -> Gfe.Paper to Gfe.Muted
        }
        Text(
            status.label,
            color = fg,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(bg).padding(horizontal = 8.dp, vertical = 2.dp),
        )
        Text("${fmtTime(entry.ms)} on this question", color = Gfe.Muted, fontSize = 14.sp)
    }
    Text(
        question.prompt,
        color = Gfe.Ink,
        fontFamily = Gfe.Display,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        modifier = Modifier.padding(top = 8.dp),
    )

    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        question.choices.forEach { choice ->
            ChoiceRow(choice.key, choice.text, choiceState(choice.key, question, entry.picked), onClick = null)
        }
    }

    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (status == Status.SKIPPED) {
            Body("You skipped this one, so nothing was marked.", color = Gfe.Muted)
        }
        if (pickedChoice != null) {
            NoteCard(
                heading = if (status == Status.RIGHT) "Why this is right" else "What you picked",
                body = pickedChoice.note,
                good = status == Status.RIGHT,
            )
        }
        if (status != Status.RIGHT && correctChoice != null) {
            NoteCard(
                heading = "Keyed answer · ${correctChoice.key}",
                title = correctChoice.text,
                body = correctChoice.note,
                good = true,
                headingColor = Gfe.Good,
            )
        }
        EveryChoice(question)
        GfeButton("Back to the graph", onClick = onBack, variant = ButtonVariant.LINE, modifier = Modifier.fillMaxWidth())
    }
}

private fun closingLine(right: Int, answered: Int): String {
    if (answered == 0) return "Nothing answered in this pass."
    val ratio = right.toFloat() / answered
    return when {
        ratio == 1f -> "Clean sheet. The chapter held."
        ratio >= 0.8f -> "That will hold. Drill the few misses."
        ratio >= 0.5f -> "The gaps are marked. Read those notes, then retry only the misses."
        else -> "Walk the explanations, then retry the misses before the full paper again."
    }
}
