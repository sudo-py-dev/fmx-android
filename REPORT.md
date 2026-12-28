# Report

The plan is `docs/plan.md`. A task is done when `./check.sh` prints `ALL GOOD`.

| Task | Commit | Tests | Answer key | Not done, or done in another way than the plan |
|---|---|---|---|---|
| 1. An empty app that builds | see git log | 1 (Robolectric, Compose: the app opens and shows FMX) | not yet (Task 4) | The Kotlin plugin is not applied: Android plugin 9.5.3 has Kotlin inside it and refuses `org.jetbrains.kotlin.android`. `compileSdkMinor = 2` was needed for compileSdk 37.2, because Compose 1.13.1 needs 37.1 or newer. |

## Open

- Nothing yet.

## Only a phone can show

- Nothing yet.

## Added

- `gradle.properties`: `kotlin.compiler.execution.strategy=in-process`, `org.gradle.workers.max=1`, and a 600 MB Gradle heap with a 380 MB test heap. The build machine has 2 GB of memory and no swap; with the default heaps the Gradle process was killed in the middle of the test and the lint tasks.
