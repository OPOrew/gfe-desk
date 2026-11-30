# GFE Desk — Android (Kotlin / Jetpack Compose)

Native port of the web reviewer: Boeing 737-200 general familiarization, ATA 21–35 papers
(10 chapters, 300 questions), per-choice explanations, missed-question review, per-question timing
chart, sound feedback, and marks stored on the device.

## Build
Open this folder in Android Studio (Koala or newer), let Gradle sync, press Run.
Min SDK 26, target/compile SDK 34, Kotlin 2.0.20, Compose BOM 2024.09.03.

## Layout
- `app/src/main/assets/chapters.json` — all chapters, notes and questions (exported from `src/data/*.ts`)
- `Models.kt` — data classes, JSON loader, `choiceState`, `fmtTime`, `QuestionClock`
- `AppViewModel.kt` — marks (SharedPreferences), sound pref, back stack, synthesized chime (`Sound`)
- `ui/` — Theme + components, Home/Chapter, Runner, Results screens

## Editing questions
Edit `chapters.json` (shape: `[{id, ata, title, blurb, papers, notes:[{title, body}],
questions:[{id, prompt, answer, choices:[{key, text, note}]}]}]`).
