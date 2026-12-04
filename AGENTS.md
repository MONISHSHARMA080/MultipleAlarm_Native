# Multiple Alarm Clock — agent instructions

## Workflow rules

- Don't write comments unless it's not obvious what the code does; if a reader can tell from the code, omit the comment.
- If your assumptions about the solution differ significantly (>65%), stop and ask before proceeding — unless the user wouldn't know either.
- Use the latest docs/APIs (Kotlin, Jetpack Compose, Navigation 3, Material 3 Expressive, Metro DI, Room 3), not outdated ones.
- Follow modern app architecture: layered + adaptive, unidirectional data flow (UDF) in all layers, UI state holders, coroutines/flows, DI best practices.
- Never run git commit, git push, or git config changes — the user handles commits and pushes. Read-only git commands (`git status`, `git diff`, `git log`, `git show`) are fine.

## Verification & quality gates

- Run `./gradlew lintCheck` (Detekt with type resolution + Compose rules, and Android Lint) and `./gradlew test` after code changes, and report the observed output.
- Never modify `config/detekt/baseline.xml`, `app/lint-baseline.xml`, or delete/weaken existing tests under `app/src/test/` just to make checks pass.
- When fixing a bug in alarm scheduling, chaining, or receivers, add or update a targeted unit test in `app/src/test/` and verify it fails before the fix and passes after.
- When touching UI flows, `AndroidAlarmScheduler`, `AlarmReceiver`, `AlarmService`, or `BootReceiver`, follow `.cursor/skills/verify-clock-it/SKILL.md` to verify on an emulator/device with observed evidence (`android-cli`, `adb shell dumpsys alarm`, screenshots/logcat).

## Architecture

- Clock It (`com.coolApps.MultipleAlarmClock`) allows setting multiple/repeating alarms by scheduling the first alarm with `AlarmManager.setAlarmClock` and, when `AlarmReceiver` fires, starting `AlarmService` and invoking `ScheduleNextAlarmInSeriesUseCase` to schedule the next alarm in the series (e.g., 5:00 -> 6:00 AM every 1 min, optionally on selected weekdays).
- Dependency injection uses Zac Sweers's Metro (`@Inject`, `@SingleIn`, `@ContributesBinding`, `@ContributesIntoMap`) — never introduce Hilt or Dagger.
- Domain/data operations return typed `com.coolApps.MultipleAlarmClock.util.Result<Success, Error>` with sealed error hierarchies instead of throwing raw exceptions.
