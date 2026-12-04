---
name: verify-clock-it
description: "Drive and verify the Clock It Android app (com.coolApps.MultipleAlarmClock) on an Android emulator or connected device using android-cli, adb, and dumpsys alarm. Use when verifying UI flows, repeating alarm scheduling/chaining, AlarmReceiver/AlarmService, or BootReceiver changes."
---

# Verify Clock It (Android)

Project-local verification skill for `com.coolApps.MultipleAlarmClock` (`app/`). Uses the repo's `.agents/skills/android-cli/SKILL.md` commands alongside `adb` and `gradlew`.

- **Surface:** Native Android app (`minSdk = 33`, Kotlin, Jetpack Compose, Navigation 3, Metro DI, Room 3).
- **Isolation:** One emulator/device per run. Do **not** run two verification agents against the same emulator serial at once — pass `--device=<serial>` / `adb -s <serial>` and refuse to double-drive a shared device.

## Launch

1. Build and run static/unit gates first:
   ```bash
   ./gradlew lintCheck test :app:assembleDebug
   ```
2. Ensure an emulator or device is running (if none, start one with `android emulator list` then `android emulator start <avd-name>`).
3. Install and launch the debug APK cleanly on target serial `$SERIAL`:
   ```bash
   adb -s "$SERIAL" install -r app/build/outputs/apk/debug/app-debug.apk
   adb -s "$SERIAL" shell appops set com.coolApps.MultipleAlarmClock SCHEDULE_EXACT_ALARM allow
   adb -s "$SERIAL" shell pm grant com.coolApps.MultipleAlarmClock android.permission.POST_NOTIFICATIONS
   adb -s "$SERIAL" shell am start -W -n com.coolApps.MultipleAlarmClock/.presentation.MainActivity
   ```
4. **Ready check:** `am start -W` reports `Status: ok`, `adb -s "$SERIAL" shell pidof com.coolApps.MultipleAlarmClock` returns a PID, and `android layout --device="$SERIAL"` returns a non-empty JSON layout tree with no `FATAL EXCEPTION` in `logcat`.

## Doctor

Run this read-only check whenever anything looks off:

```bash
adb devices -l
adb -s "$SERIAL" shell pidof com.coolApps.MultipleAlarmClock
adb -s "$SERIAL" shell dumpsys package com.coolApps.MultipleAlarmClock | grep -E "versionName|versionCode|POST_NOTIFICATIONS"
adb -s "$SERIAL" shell appops get com.coolApps.MultipleAlarmClock SCHEDULE_EXACT_ALARM
adb -s "$SERIAL" logcat -d -t 50 *:E
```

If `pidof` is empty, `SCHEDULE_EXACT_ALARM` is not `allow`, or `*:E` shows a crash, fix the launch state before driving any feature.

## Drive

Use `.agents/skills/android-cli/SKILL.md` (`android layout`, `android screen capture`, `android screen resolve`) or a connected Maestro/Mobile MCP server to drive the UI by text/contentDescription/semantics rather than raw coordinates.

Key inspection commands specific to Clock It:
- **Inspect UI tree:** `android layout --device="$SERIAL" --pretty`
- **Capture screenshot:** `android screen capture --device="$SERIAL" -o "$EVIDENCE_DIR/<step>.png"`
- **Verify scheduled `AlarmManager.setAlarmClock` entries:**
  ```bash
  adb -s "$SERIAL" shell dumpsys alarm | grep -A 4 -B 1 "com.coolApps.MultipleAlarmClock"
  ```
- **Watch alarm receiver/chaining logs:**
  ```bash
  adb -s "$SERIAL" logcat -d -s AAAAA AlarmService
  ```
- **Verify `BootReceiver` / `ResetAlarmAfterBoot` WorkManager enqueue:**
  ```bash
  adb -s "$SERIAL" shell dumpsys jobscheduler | grep -A 6 "com.coolApps.MultipleAlarmClock"
  ```

See [features/README.md](features/README.md) for the mapped user journeys and exact end-state assertions.

## Evidence

Save all proof artifacts to `.cursor/verification-evidence/<YYYYMMDD-HHMMSS>/` (gitignored scratch dir, outside app data so cleanup never deletes it):
- Before/after screenshots (`android screen capture`) of the user action and resulting state.
- Saved `dumpsys alarm` snippet proving `AlarmManager` registered or cancelled the `com.coolApps.trying_native.ALARM_TRIGGERED` pending intent.
- Saved `logcat -d -s AAAAA` snippet when verifying alarm firing or series chaining.
- Exact `./gradlew lintCheck` and `./gradlew test` exit status.

Proof standards:
- Drive the real user path on the emulator/device — mocked unit tests alone do not prove UI or `AlarmManager` behavior.
- Verify side effects (`dumpsys alarm`, `logcat`, notification/activity state) alongside what is visible on screen.
- Never weaken assertions or skip preconditions; if a journey fails, record the failure and evidence.

## Cleanup

Tear down app state without deleting `.cursor/verification-evidence/`:

```bash
adb -s "$SERIAL" shell am force-stop com.coolApps.MultipleAlarmClock
adb -s "$SERIAL" logcat -c
```

Only clear app data (`adb -s "$SERIAL" shell pm clear com.coolApps.MultipleAlarmClock`) if the run intentionally started from a fresh install. Confirm `ls -la "$EVIDENCE_DIR"` still contains all captured proofs after cleanup.
