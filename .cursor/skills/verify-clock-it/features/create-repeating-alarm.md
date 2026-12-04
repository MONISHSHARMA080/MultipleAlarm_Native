# Create and Cancel a Repeating Alarm Series

## Sub-features
- Create a new repeating alarm series (start time, end time, interval in minutes, optional repeat weekdays).
- Toggle an existing alarm off/on or delete it from the home list (`AlarmCard`).

## How to get to it (user POV)
1. Launch Clock It (`MainActivity`). If on a fresh install, complete or bypass onboarding to reach the home alarm list (`alarmContainer`).
2. Tap the add-alarm button to open `AlarmPickerScreen` / `AlarmFlowScreen`.
3. Choose a start time 2 minutes ahead of the emulator clock, an end time 5 minutes ahead, and a 1-minute interval, then save.
4. Return to the home screen and confirm the new `AlarmCard` is displayed and enabled.
5. Toggle the alarm off (or delete it) to verify cancellation.

## Driving it with android-cli & adb
1. Capture the current layout (`android layout --device="$SERIAL" --pretty`) to locate the add-alarm button and picker controls by text/description.
2. Save the alarm and capture a screenshot (`android screen capture --device="$SERIAL" -o "$EVIDENCE_DIR/home-alarm-created.png"`).
3. Verify OS scheduling:
   ```bash
   adb -s "$SERIAL" shell dumpsys alarm | grep -A 4 -B 1 "com.coolApps.MultipleAlarmClock"
   ```
   Confirm an `RTC_WAKEUP` / `setAlarmClock` entry exists for the start time.
4. Toggle the alarm off or delete it, re-run `dumpsys alarm`, and confirm the entry is removed.

## Gotchas
- On Android 13+ (`minSdk = 33`), `SCHEDULE_EXACT_ALARM` and `POST_NOTIFICATIONS` must be granted before saving; otherwise permission UI interrupts the flow.
- Fresh installs show one of the onboarding flows (`presentation/onboarding/v1..v4`); document which onboarding variant is active if remote config/feature flags change it.
