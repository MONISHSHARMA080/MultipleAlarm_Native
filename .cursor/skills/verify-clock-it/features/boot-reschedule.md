# Reboot and Package-Replace Alarm Rescheduling

## Sub-features
- `BootReceiver` listens for `android.intent.action.BOOT_COMPLETED` and `android.intent.action.MY_PACKAGE_REPLACED`.
- Enqueues `ResetAlarmAfterBoot` via WorkManager (`MetroWorkerFactory`) to restore all active alarms in `AlarmManager`.

## How to get to it (user POV)
1. Create an active repeating alarm series scheduled for later today.
2. Reboot the device (or reinstall/upgrade the APK over the existing install).
3. After boot/upgrade completes, the active alarm is automatically re-registered with Android's `AlarmManager` without opening the app.

## Driving it with android-cli & adb
1. Create an active alarm and confirm it appears in `dumpsys alarm`.
2. Either reinstall the APK (`adb -s "$SERIAL" install -r app/build/outputs/apk/debug/app-debug.apk` to trigger `MY_PACKAGE_REPLACED`) or reboot the emulator (`adb -s "$SERIAL" reboot` and wait with `adb -s "$SERIAL" wait-for-device`).
3. Wait for boot completion (`adb -s "$SERIAL" shell getprop sys.boot_completed` equals `1`) and give WorkManager a few seconds to run `ResetAlarmAfterBoot`.
4. Verify WorkManager ran and `AlarmManager` has the alarm back:
   ```bash
   adb -s "$SERIAL" shell dumpsys alarm | grep -A 4 -B 1 "com.coolApps.MultipleAlarmClock" | tee "$EVIDENCE_DIR/dumpsys-after-boot.txt"
   ```

## Gotchas
- `AndroidManifest.xml` disables default `WorkManagerInitializer` (`tools:node="remove"`), so `BootReceiver` depends on `AlarmApp` providing `MetroWorkerFactory` via `Configuration.Provider`. Any DI regression in `MetroWorkerFactory` breaks boot rescheduling silently unless verified live.
- `BootReceiver` has `android:directBootAware="false"`, so the emulator must be unlocked after reboot before `BOOT_COMPLETED` is delivered.
