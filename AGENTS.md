# Repository Guidelines

## Project Overview

Android app (Kotlin + Jetpack Compose) for preparing China's driver's license Subject 1 exam. Uses a self-assessment learning approach with spaced repetition instead of traditional quiz-based practice.

## Project Structure & Module Organization

```
app/src/main/java/com/example/skipsubject1cramming/
  App.kt                     # Application subclass, holds lazy singletons
  MainActivity.kt            # Single activity entry point
  data/
    model/                   # Data classes (Question, QuestionProgress, etc.)
    local/ProgressStore      # DataStore persistence with JSON serialization
    spaced/ReviewScheduler   # Simplified SM-2 spaced repetition logic
    learn/LearnQueue         # Queue-based learning with mastery tracking
    QuestionLoader.kt        # Parses assets/questions.json into question bank
    QuestionRepository.kt    # Facade combining loader + progress store
  ui/
    screen/                  # Compose screens (Home, Learn, Exam, Favorites, etc.)
    viewmodel/               # ViewModels with StateFlow pattern
    theme/                   # Material 3 theme definitions

app/src/main/assets/
  questions.json             # Question bank data

app/src/test/                # Unit tests
app/src/androidTest/         # Instrumented tests

Root-level Python scripts    # Data processing utilities (not part of Android build)
```

## Build, Test, and Development Commands

```bash
./gradlew assembleDebug          # Build debug APK
./gradlew assembleRelease        # Build release APK
./gradlew test                   # Run unit tests
./gradlew connectedAndroidTest   # Run instrumented tests (requires device/emulator)
./gradlew lint                   # Run Android Lint checks
./gradlew clean                  # Clean build artifacts
```

## Architecture

MVVM with unidirectional state flow: `Compose UI -> ViewModel (StateFlow<immutable state>) -> Repository -> DataStore/Assets`.

Manual dependency injection via `App.kt` singletons. ViewModels access dependencies through `(getApplication<Application>() as App).repository`.

Navigation uses Compose Navigation with routes: `home`, `learn`, `exam`, `exam/result`, `favorites`.

## Coding Style & Naming Conventions

- **Language:** Kotlin for all Android code.
- **UI:** Jetpack Compose with Material 3. No XML layouts.
- **State management:** Each ViewModel exposes a single `StateFlow<State>` where State is an immutable data class.
- **Indentation:** 4 spaces. Follow Kotlin coding conventions.
- **Naming:** PascalCase for classes/screens, camelCase for functions/properties.
- **UI text and comments:** Written in Chinese (app targets Chinese users).
- **Dark theme primary background:** `#0F172A`.

## Tech Stack

- Kotlin 1.9.0, Compose BOM 2023.08.00, Material 3
- Compose Navigation 2.7.5, Coil Compose 2.5.0
- DataStore Preferences + kotlinx-serialization-json
- minSdk 31, targetSdk 34

## Testing Guidelines

- Unit tests go in `app/src/test/java/`.
- Instrumented tests go in `app/src/androidTest/java/`.
- Test runners: JUnit 4, AndroidX Test, Espresso, Compose UI Test.
- Run all tests: `./gradlew test` (unit) or `./gradlew connectedAndroidTest` (device).

## Commit & Pull Request Guidelines

- Write clear, descriptive commit messages summarizing the change.
- Keep PRs focused on a single concern.
- Reference relevant issues or design docs (e.g., `开发文档.md`, `CLAUDE.md`) in PR descriptions.
- Verify the build passes (`./gradlew assembleDebug`) and lint is clean before submitting.

## Notes

- `PracticeScreen`/`PracticeViewModel` are legacy code marked for eventual removal.
- Root-level Python scripts are standalone data-processing utilities, not part of the Android build.
- Question data files (`q.json`, `subject*.json`, `.txt`) are gitignored due to size.
