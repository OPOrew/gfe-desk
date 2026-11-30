package com.gfedesk.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gfedesk.app.Chapter
import com.gfedesk.app.Mark
import com.gfedesk.app.RunMode
import com.gfedesk.app.markKey

private fun Chapter.tried(marks: Map<String, Mark>) = questions.count { marks[markKey(id, it.id)] != null }
private fun Chapter.hits(marks: Map<String, Mark>) = questions.count { marks[markKey(id, it.id)] == Mark.RIGHT }
private fun Chapter.misses(marks: Map<String, Mark>) = questions.count { marks[markKey(id, it.id)] == Mark.WRONG }

@Composable
fun HomeScreen(
    chapters: List<Chapter>,
    marks: Map<String, Mark>,
    onOpenChapter: (String) -> Unit,
    onHome: () -> Unit,
) {
    val total = chapters.sumOf { it.questions.size }
    val answered = chapters.sumOf { it.tried(marks) }
    val right = chapters.sumOf { it.hits(marks) }

    Box(Modifier.fillMaxSize().background(Gfe.Paper)) {
        FrameColumn(
            Modifier
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 48.dp)) {
                Wordmark(onHome)
                Eyebrow("Boeing 737-200", modifier = Modifier.padding(top = 24.dp))
                DisplayText("General familiarization", 36.sp, Modifier.padding(top = 8.dp))
                Body(
                    "One reviewer for each ATA paper. Pick a letter and the desk tells you why it is right " +
                        "— or, if it is wrong, what that option actually is and where it is used.",
                    modifier = Modifier.padding(top = 12.dp),
                    color = Gfe.Muted,
                    size = 16.sp,
                )

                SheetCard(Modifier.padding(top = 20.dp).fillMaxWidth()) {
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Stat("Chapters", chapters.size.toString(), Modifier.weight(1f))
                        Stat("Marked", "$answered/$total", Modifier.weight(1f))
                        Stat(
                            "Holding",
                            if (answered > 0) "${Math.round(right * 100f / answered)}%" else "—",
                            Modifier.weight(1f),
                        )
                    }
                }

                Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    chapters.forEach { chapter ->
                        ChapterCard(chapter, marks, onClick = { onOpenChapter(chapter.id) })
                    }
                }

                Body(
                    "Marks stay on this device. The papers say no erasures — once you lock a choice, the " +
                        "explanation stays up so the miss is the lesson.",
                    modifier = Modifier.padding(top = 32.dp),
                    color = Gfe.Muted,
                )
            }
        }
    }
}

@Composable
private fun ChapterCard(chapter: Chapter, marks: Map<String, Mark>, onClick: () -> Unit) {
    val done = chapter.tried(marks)
    val hits = chapter.hits(marks)
    SheetCard(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(4.dp).fillMaxHeight().background(Gfe.Mark))
            Column(Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Eyebrow("ATA ${chapter.ata}", color = Gfe.Mark)
                    Text("${chapter.questions.size} items", color = Gfe.Muted, fontSize = 12.sp)
                }
                DisplayText(chapter.title, 24.sp, Modifier.padding(top = 4.dp))
                Body(chapter.blurb, Modifier.padding(top = 4.dp), color = Gfe.Muted)
                Column(Modifier.padding(top = 12.dp)) {
                    ProgressBar(if (chapter.questions.isNotEmpty()) hits * 100f / chapter.questions.size else 0f)
                    Text(
                        "$hits secure · $done tried",
                        color = Gfe.Muted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun ChapterScreen(
    chapter: Chapter?,
    marks: Map<String, Mark>,
    onHome: () -> Unit,
    onStart: (RunMode) -> Unit,
    onClear: () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(Gfe.Paper)) {
        FrameColumn(
            Modifier
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 48.dp)) {
                Wordmark(onHome)

                if (chapter == null) {
                    DisplayText("That chapter is not on the desk", 30.sp, Modifier.padding(top = 24.dp))
                    GfeButton(
                        "Back to the papers",
                        onClick = onHome,
                        variant = ButtonVariant.LINE,
                        modifier = Modifier.padding(top = 24.dp),
                    )
                    return@Column
                }

                val tried = chapter.tried(marks)
                val hits = chapter.hits(marks)
                val misses = chapter.misses(marks)

                Eyebrow("ATA ${chapter.ata}", color = Gfe.Mark, modifier = Modifier.padding(top = 24.dp))
                DisplayText(chapter.title, 36.sp, Modifier.padding(top = 8.dp))
                Body(chapter.blurb, Modifier.padding(top = 12.dp), color = Gfe.Muted, size = 16.sp)
                Body(chapter.papers, Modifier.padding(top = 8.dp), color = Gfe.Muted)

                Column(Modifier.padding(top = 20.dp)) {
                    ProgressBar(if (chapter.questions.isNotEmpty()) hits * 100f / chapter.questions.size else 0f)
                    Body(
                        "$hits of ${chapter.questions.size} secure · $misses still wrong",
                        Modifier.padding(top = 8.dp),
                        color = Gfe.Muted,
                    )
                }

                Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GfeButton("Start the paper", onClick = { onStart(RunMode.ALL) }, modifier = Modifier.fillMaxWidth())
                    GfeButton(
                        if (misses > 0) "Review $misses missed" else "No misses yet",
                        onClick = { onStart(RunMode.MISSED) },
                        variant = ButtonVariant.LINE,
                        enabled = misses > 0,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                DisplayText("From the references", 24.sp, Modifier.padding(top = 32.dp))
                Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    chapter.notes.forEach { note ->
                        SheetCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                Text(note.title, color = Gfe.Ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Body(note.body, Modifier.padding(top = 4.dp), color = Gfe.Muted)
                            }
                        }
                    }
                }

                if (tried > 0) {
                    Text(
                        "Clear marks for this chapter",
                        color = Gfe.Muted,
                        fontSize = 14.sp,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .padding(top = 32.dp)
                            .heightIn(min = 48.dp)
                            .clickable(onClick = onClear),
                    )
                }
            }
        }
    }
}
