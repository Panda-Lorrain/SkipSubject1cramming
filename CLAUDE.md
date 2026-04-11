# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Android app (Kotlin + Jetpack Compose) for preparing China's driver's license "Subject 1" (科目一) exam. Design inspired by "不背单词" vocabulary app — self-assessment learning with spaced repetition instead of traditional quiz-based practice.

## Build Commands

```bash
./gradlew assembleDebug        # Build debug APK
./gradlew assembleRelease      # Build release APK
./gradlew test                 # Run unit tests
./gradlew connectedAndroidTest # Run instrumented tests (requires device)
./gradlew lint                 # Lint check
./gradlew clean                # Clean build artifacts
```

## Architecture

**MVVM with unidirectional state flow:**
```
Compose UI ←→ ViewModel (StateFlow<immutable state>) ←→ Repository ←→ DataStore/Assets
```

**Manual dependency injection** — `App.kt` (Application subclass) holds lazy singletons (`progressStore`, `repository`). ViewModels access them via `(getApplication<Application>() as App).repository`.

**Navigation:** Single-activity with Compose Navigation. Routes: `home`, `learn`, `exam`, `exam/result`, `favorites`. Bottom nav tabs: Home, Favorites, Stats.

## Key Packages

- `data/model/` — Data classes (`Question`, `QuestionProgress`, `DailyRecord`, `ExamResult`, `QuestionWithProgress`)
- `data/local/ProgressStore` — DataStore persistence with JSON serialization, Mutex for write safety
- `data/spaced/ReviewScheduler` — Simplified SM-2 spaced repetition (mastery 0→3, intervals: 5min/4h/1d/7d)
- `data/learn/LearnQueue` — Queue-based learning with 5-question window, 3 consecutive correct = mastered
- `data/QuestionLoader` — Parses `assets/questions.json` into question bank
- `data/QuestionRepository` — Facade combining loader + progress store
- `ui/screen/` — All Compose screens
- `ui/viewmodel/` — ViewModels with `MutableStateFlow` → `StateFlow` pattern

## Core Design Patterns

**Unidirectional state:** Each ViewModel exposes a single `StateFlow<State>` where State is an immutable data class. UI recomposes from state changes only.

**Learning modes:** LearnScreen hosts three sub-modes (Learn/Review/Browse) via top tabs, sharing one `LearnViewModel`. The "练" button on home auto-routes to Review if overdue reviews exist, otherwise Learn.

**Mastery system:** 4 levels (0=unseen, 1=vague, 2=familiar, 3=mastered). Self-assessment: user sees question, reveals answer, rates "remembered" or "not remembered".

**Session persistence:** Learn/Review session state snapshots are persisted to DataStore, surviving process death.

## Tech Stack

- Kotlin 1.9.0, Compose BOM 2023.08.00, Material 3
- Compose Navigation 2.7.5
- DataStore Preferences + kotlinx-serialization-json
- Coil Compose 2.5.0 (image loading)
- minSdk 31, targetSdk 34

## Development Notes

- Code comments and UI text are in Chinese (app targets Chinese users)
- Question data lives in `assets/questions.json`; Python scripts in repo root process this data
- Dark theme primary background: `#0F172A`
- Phase 1 (persistence + learn mode) and Phase 2 (exam mode) are complete; Phase 3 (stats, profile, UI polish) is in progress
- `PracticeScreen`/`PracticeViewModel` are legacy code marked for eventual removal
