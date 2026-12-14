# FocusLock (v1)

A focus-session app for Android 11+. During a session, only the apps you allow
open; other apps send you back to a lock screen with a countdown.

## Open the project
1. Install Android Studio (it includes the Android SDK and JDK 17), or use VS Code with the
   "Kotlin" and "Android" extensions plus the Android SDK command-line tools.
2. Open the `FocusLock` folder. Android Studio creates `local.properties` and the Gradle wrapper
   automatically. From VS Code, run `gradle wrapper` once if the wrapper files are missing.
3. Let Gradle sync (first time takes a few minutes).

## Run on your Vivo Y12G
1. On the phone: Settings → About phone → tap Build number 7 times. Then Developer options → USB debugging ON.
2. Connect the phone by USB and accept the debugging prompt.
3. Press Run (Android Studio) or run `./gradlew installDebug` in the terminal.

## Turn on the lock
1. Open FocusLock → tap "Turn on app lock".
2. Settings → Accessibility → Downloaded apps (or Installed services) → FocusLock → ON.
   On Android 11 there is no "Restricted settings" step.
3. Vivo battery: set FocusLock to unrestricted, allow autostart, and lock it in recents.

## Use it
1. Tap New task, set a name, start time (HH:mm), length, and tick the allowed apps.
2. At the start time the phone shows a full-screen notification and the countdown starts.
3. Other apps open the lock screen. Hold the emergency button for 3 seconds to end early.

## Version 1 limits (planned for v2)
- No YouTube time budget yet (the whole app is allowed or blocked).
- No Pomodoro breaks, calendar, exams, tags, priority, attachments, or history yet.
- Tasks do not repeat daily; set the task again or add repeat in v2.
- Tasks do not restart after a phone reboot (add a boot receiver in v2).
- Emergency exit does not log a reason yet.

## Deploy the APK
- Debug build: Run in Android Studio.
- Release build: Build → Generate Signed App Bundle / APK → create a keystore once and keep it safe.
  Always sign updates with the same keystore, or Android will refuse to install over the old app.
