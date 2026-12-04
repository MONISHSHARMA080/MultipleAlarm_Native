# Alarm Trigger, Full-Screen Ring, and Series Chaining

## Sub-features
- `AlarmReceiver` receives `com.coolApps.trying_native.ALARM_TRIGGERED`, starts foreground `AlarmService`, and launches `AlarmActivity`.
- `ScheduleNextAlarmInSeriesUseCase` schedules the next alarm in the series before `pendingResult.finish()`.
- Dismissing the alarm stops `AlarmService` without cancelling the remaining alarms in the series (unless the series has reached `endTime`).

## How to get to it (user POV)
1. Create a 1-minute repeating alarm series starting 1–2 minutes from the current emulator time and spanning 3 minutes.
2. Background the app or lock the emulator screen (`adb -s "$SERIAL" shell input keyevent KEYCODE_POWER`).
3. Wait for the first alarm to fire: `AlarmActivity` turns the screen on and `AlarmService` rings.
4. Dismiss the alarm and confirm the next alarm in the series is already scheduled.

## Driving it with android-cli & adb
1. Clear logcat (`adb -s "$SERIAL" logcat -c`) right after creating the 1-minute series.
2. When the trigger time arrives, confirm `AlarmActivity` is resumed:
   ```bash
   adb -s "$SERIAL" shell dumpsys activity activities | grep -E "mResumedActivity|AlarmActivity"
   ```
3. Capture screenshot (`$EVIDENCE_DIR/alarm-ringing.png`) and inspect `AlarmReceiver` logs:
   ```bash
   adb -s "$SERIAL" logcat -d -s AAAAA | tee "$EVIDENCE_DIR/alarm-receiver.log"
   ```
4. Inspect `dumpsys alarm` again (`$EVIDENCE_DIR/dumpsys-after-first-ring.txt`) and confirm the next timestamp (`startTime + 1 min`) is scheduled while `AlarmService` stops cleanly after dismissal.

## Gotchas
- `AlarmReceiver` is `android:exported="false"`, so do not try to spoof it with an external `adb shell am broadcast` unless testing on a rooted/debuggable build; letting a real 1–2 minute `setAlarmClock` fire tests the actual OS path.
- Ensure emulator Doze/battery optimizations do not suppress test runs; check `adb -s "$SERIAL" shell dumpsys deviceidle`.
