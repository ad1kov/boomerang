# Boomerang – quick thought-capture Android app

## Context (for the AI agent)

- The user has **zero Kotlin and app-development experience**. Briefly explain what you are doing and why at every step. Describe the Android Studio and phone tasks step by step.
- The app is **for personal use only** and won't be published on the Play Store. It is installed on the phone from Android Studio over USB or Wi-Fi debugging.
- Target device: **OnePlus 15, OxygenOS 16 (Android 16)**.
- Inspiration: an iPhone Shortcut that turned a text field into an important Reminder popping up 15 minutes later.

## Goal

Capture rough, 1–2 word or one-sentence thoughts (e.g. "pokemon cards") with **minimal friction**, so that they come back after about 15 minutes and don't go away until the user checks them off. The thoughts are handled through lock-screen notifications.

## Functional spec (v1)

1. **Capture**
   - Entry point: a **Quick Settings tile** ("Boomerang"), from the lock screen too.
   - Tapping the tile opens a small window with a transparent background and a single text field. The keyboard comes up automatically.
   - Enter or the send button saves the thought and the window closes immediately. Nothing happens on empty text.
   - Back or a tap outside the window closes it without saving.
   - The window should try to appear above the lock screen (`setShowWhenLocked(true)`). If the system still asks to unlock when launched from the tile, that's acceptable.

2. **Notification**
   - **No** immediate notification on save.
   - **Exactly 15 minutes later** a high-priority notification appears: sound, vibration, heads-up, and visible on the lock screen. Its text is the thought itself.
   - It has a single action button: **"✓ Done"**.
   - No snooze button.

3. **Dismiss = back in 15 minutes**
   - If the user swipes the notification away (`deleteIntent`), the app shows it again 15 minutes later.
   - This repeats forever until the thought is checked off.

4. **Done**
   - The "✓ Done" button removes the notification, cancels the pending alarm and marks the thought as done.
   - A done thought never gets a notification again.

5. **Several thoughts**
   - Every thought is a separate notification with its own ID. Android should group them (notification group + summary).

6. **List view** (opens from the app icon)
   - Open thoughts on top, checked-off ones below, struck through. Both groups in chronological order, newest first. Each item shows its capture time.
   - Tapping an item checks it off, running the same logic as the "✓ Done" button: the notification and the alarm disappear as well. Reopening a checked-off item is not needed in v1.
   - **"Clear done items"** button: deletes only the checked-off thoughts, after confirmation. There is no deletion anywhere else.

7. **Data**: stored locally only. No account, no sync, no internet permission.

## Not part of v1

Snooze picker, Obsidian export, share menu, widget, floating bubble, sync, time codes in the text (`+60`).

## Technical guidelines

- **Language/UI:** Kotlin + Jetpack Compose, Material 3, single-module project.
- **SDK:** `minSdk 29`, `targetSdk`/`compileSdk` the latest stable version currently available.
- **Storage:** Room. One table: `id`, `text`, `createdAt`, `done`, `doneAt`, `nextFireAt`.
- **Timing:** `AlarmManager.setExactAndAllowWhileIdle`. Permission: `USE_EXACT_ALARM` (personal app, not going to Play) or `SCHEDULE_EXACT_ALARM` + runtime check. Pick the more reliable one and explain why. WorkManager is **not** suitable because it isn't exact.
- **Notifications:** a dedicated notification channel with `IMPORTANCE_HIGH`, with a `POST_NOTIFICATIONS` runtime permission request on first launch. The `deleteIntent` and the "Done" action should go to a `BroadcastReceiver`. PendingIntents must be unique per thought.
- **Quick Settings tile:** `TileService`. On API 34+ use `startActivityAndCollapse(PendingIntent)`, the Intent variant on older versions.
- **Capture window:** a separate Activity with a transparent/dialog theme, `excludeFromRecents`, its own `taskAffinity` so it doesn't bring the list view to the front.
- **Reboot:** a `BOOT_COMPLETED` (and ideally `MY_PACKAGE_REPLACED`) receiver must reschedule the alarms of all open thoughts. If an alarm would be in the past, show the notification immediately.
- **OnePlus-specific:** OxygenOS aggressively kills background apps. On first launch the app should indicate if it is under battery optimization, and a button should take the user to the right setting (`ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`). The README should also describe the manual setup: Battery → Unrestricted, allow auto launch.

## Expected output

1. The complete project, openable and buildable in Android Studio.
2. A beginner-friendly `README.md`:
   - Installing Android Studio and opening the project.
   - Enabling developer mode and USB or wireless debugging on the OnePlus 15.
   - Running on the phone (Run).
   - Adding the tile to the Quick Settings panel.
   - Permissions and battery settings.
3. Manual test checklist:
   - capture from the lock screen;
   - 15-minute notification;
   - dismiss → comes back;
   - Done button on the notification and in the list;
   - several thoughts at once;
   - phone reboot with a pending thought;
   - "Clear done items".

For testing, a debug switch that shortens the 15 minutes to 1 minute is worth having.
