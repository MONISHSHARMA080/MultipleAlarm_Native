# Cursor Bugbot Review Rules — Clock It

Read and enforce [AGENTS.md](../AGENTS.md), [app/src/main/agents.md](../app/src/main/agents.md), and [.cursor/rules/kotlin-compose-style.mdc](rules/kotlin-compose-style.mdc) on every PR.

## High-priority bugs to flag

1. **Alarm scheduling & chaining correctness**
   - In `AndroidAlarmScheduler`, `StartAlarmSeriesUseCase`, `ScheduleNextAlarmInSeriesUseCase`, `RescheduleAlarmUseCase`, `CancelAlarmUseCase`, and `AlarmReceiver`: check for `PendingIntent` request-code collisions, missing `FLAG_IMMUTABLE` / `FLAG_UPDATE_CURRENT` / `FLAG_NO_CREATE`, missed DST/midnight/weekday rollovers, or duplicate alarms.
   - In `AlarmReceiver.onReceive`: verify `goAsync()` is always balanced by `pendingResult.finish()` in `finally` and foreground service startup (`AlarmService`) cannot silently drop work.
   - In `BootReceiver` / `ResetAlarmAfterBoot`: verify `BOOT_COMPLETED` and `MY_PACKAGE_REPLACED` reschedule all active alarms idempotently.

2. **Room 3 & DataStore safety**
   - Flag schema changes to `AlarmEntity` or `AlarmDatabase` without a matching migration in `data/local/migration.kt` or destructive fallback risks.

3. **Metro DI & typed error handling**
   - Flag any Hilt/Dagger annotations or broken Metro bindings (`@Inject`, `@SingleIn(AppScope::class)`, `@ContributesBinding`, `@ContributesIntoMap`).
   - Flag swallowed exceptions or raw `throw` in domain/data layers where `com.coolApps.MultipleAlarmClock.util.Result` should be returned.

4. **Jetpack Compose & Navigation 3**
   - Flag side effects directly in composition, missing `LaunchedEffect` keys, unstable lambdas/collections in hot lists (`AlarmCard`), or legacy `NavController` patterns instead of Navigation 3.

5. **Verification & baseline integrity**
   - Flag any unrequested edits to `config/detekt/baseline.xml`, `app/lint-baseline.xml`, `@Suppress`/`@SuppressLint` additions without explanation, or deleted/weakened tests in `app/src/test/`.
