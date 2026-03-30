# Code Review Report

**Date:** 2026-03-31
**Branch:** master
**Files Changed:** 3

| File | Type |
|------|------|
| `data/learn/LearnQueue.kt` | Queue scheduling refactor |
| `ui/screen/LearnScreen.kt` | Progress display text |
| `ui/viewmodel/LearnViewModel.kt` | Remove updateQueueState calls |

---

## HIGH

### 1. handleAnswer() always returns false - misleading API

**File:** `LearnQueue.kt:56-92`

The function signature `fun handleAnswer(...): Boolean` implies it returns whether the question was mastered. Previously it returned `true` on mastery. Now it always returns `false` (line 92). The return value is unused at all call sites (ViewModel line 241, 276), but the API contract is misleading.

**Fix:** Change return type to `Unit`, or restore the meaningful return value.

### 2. Dead code: updateQueueState() is unreachable

**File:** `LearnViewModel.kt:338-349`

Both call sites that invoked `updateQueueState()` (after `handleAnswer` in `revealAnswer()` and `selectOption()`) were removed, but the function itself remains. Dead code that confuses future readers.

**Fix:** Delete the entire `updateQueueState()` function.

---

## MEDIUM

### 3. Loss of helpful documentation

**File:** `LearnQueue.kt`

Nearly all comments stripped — class-level doc, field explanations, method-level docs. The class-level comment explaining the core algorithm (old lines 6-14) was valuable for understanding the queue mechanics.

**Fix:** Keep at least the class-level KDoc summarizing the algorithm.

### 4. isLearnMode check is always true in LearnQueueContent

**File:** `LearnScreen.kt:215`

The condition `if (state.isLearnMode)` at line 215 is inside `LearnQueueContent`, which is only called when `state.isLearnMode` is already `true` (line 137). The `else` branch is dead code.

**Fix:** Remove the conditional, keep only the learn-mode text.

---

## LOW

### 5. Unnecessary rebuildDisplayQueue() on mastery

**File:** `LearnQueue.kt:66-92`

When a question is mastered (streak >= STREAK_TO_MASTER), the old code returned early. The new code falls through to rebuild the entire display queue. Not a bug, but wasted work.

---

## Summary

| Severity | Count | Block Commit? |
|----------|-------|---------------|
| CRITICAL | 0 | - |
| HIGH | 2 | Yes |
| MEDIUM | 2 | No |
| LOW | 1 | No |

No security vulnerabilities found. The core logic change (switching from `displayQueue.size` to `consumedCount` for scheduling repeat items) is a correct improvement.
