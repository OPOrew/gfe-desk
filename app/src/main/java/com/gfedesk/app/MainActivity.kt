package com.gfedesk.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gfedesk.app.ui.ChapterScreen
import com.gfedesk.app.ui.GfeTheme
import com.gfedesk.app.ui.HomeScreen
import com.gfedesk.app.ui.RunnerScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GfeTheme {
                GfeApp()
            }
        }
    }
}

@Composable
fun GfeApp(vm: AppViewModel = viewModel()) {
    BackHandler(enabled = vm.stack.size > 1) { vm.back() }

    when (val screen = vm.current) {
        Screen.Home -> HomeScreen(
            chapters = vm.chapters,
            marks = vm.marks,
            onOpenChapter = { vm.open(Screen.ChapterDetail(it)) },
            onHome = vm::goHome,
        )

        is Screen.ChapterDetail -> ChapterScreen(
            chapter = vm.chapter(screen.id),
            marks = vm.marks,
            onHome = vm::goHome,
            onStart = { mode -> vm.open(Screen.Run(screen.id, mode)) },
            onClear = { vm.clearChapter(screen.id) },
        )

        is Screen.Run -> {
            val chapter = vm.chapter(screen.id)
            if (chapter == null) {
                ChapterScreen(null, vm.marks, onHome = vm::goHome, onStart = {}, onClear = {})
            } else {
                RunnerScreen(
                    chapter = chapter,
                    mode = screen.mode,
                    attempt = screen.attempt,
                    marks = vm.marks,
                    soundEnabled = vm.soundEnabled,
                    onToggleSound = vm::toggleSound,
                    record = vm::record,
                    onBackToChapter = { vm.goChapter(screen.id) },
                    onReplay = { vm.replace(screen.copy(attempt = screen.attempt + 1)) },
                    // Switching mode (missed <-> all) swaps the run in place, so Back still lands on the chapter.
                    onStart = { mode -> vm.replace(Screen.Run(screen.id, mode)) },
                )
            }
        }
    }
}
