# Clock It — Verification Feature Map

User-facing journeys for `.cursor/skills/verify-clock-it/SKILL.md`. Keep this map updated with `/maintain-verification-skill` as screens or alarm flows change.

| Feature | File | Primary Proof |
| :--- | :--- | :--- |
| Create & cancel a repeating alarm series | [create-repeating-alarm.md](create-repeating-alarm.md) | Alarm card visible + `dumpsys alarm` shows/removes `com.coolApps.MultipleAlarmClock` |
| Alarm trigger, full-screen ring & series chaining | [alarm-trigger-and-chaining.md](alarm-trigger-and-chaining.md) | `AlarmActivity` + `AlarmService` active + next alarm in series scheduled in `dumpsys alarm` |
| Reboot / package-replace alarm rescheduling | [boot-reschedule.md](boot-reschedule.md) | `ResetAlarmAfterBoot` enqueued and active alarm restored in `dumpsys alarm` |
