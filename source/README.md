# Remibuds 2.4.4 for Android

Build 26 updates all 11 routine illustrations, keeps Add in a fixed position above the Starlight tabs, and improves form headers, buttons and the time picker in Day and Night modes. Builds 22 through 26 share the same certificate and Android application ID `app.remybirds`. Keep that ID for future updates. The Java namespace remains `app.dailycare`. The Android app has no Internet permission.

## Moving existing records

If you already installed build 22, 23, 24 or 25, open the new APK and tap Update. Your app data stays in place. A restore replaces your records and is unnecessary for this update.

For the original Remibuds installation with package name `app.dailycare`, use these steps.

1. In the old app, open More and export a JSON backup to a private location. Keep the app installed.
2. Install Remibuds 2.4.4 and open it from the installer. Check More → About Remibuds for build 26 and restore your backup there.
3. Verify your routines and history. Choose custom audio again if you used it.
4. Turn off both Phone reminders and Early alerts in the older app. Then enable reminders and review notification, exact alarm and full-screen access in build 26. Enable water reminders if desired.

## Choosing an illustration

When creating or editing a routine, tap an illustration to choose it. The medicine suggestion follows the selected time until you choose a picture yourself. The name, time and picture choices are independent of any report or alarm action. The picker and routine cards use small local images. Details use the matching full scene.

## Garden and alarm shortcuts

On Today, select **Visit garden**. Swipe across the island to turn it, tap the buddy to jump or collect three suns for the day. Play again is available after completing a round. Each day counts once. Logging a drink and undoing it both update the plant. Half the daily goal brings a bud and reaching the goal opens the flower.

The scene loads the bundled Three.js module only when opened. Devices without WebGL 2 display local renders of the three growth stages with the same sunshine and water controls. See [the Three.js license](web/vendor/THREE-LICENSE.txt). The privacy and creator footer lives on the main More screen.

The alarm chooses VMS artwork for medicine, water, meals, walks, exercise and rest. Other alarms and mixed groups use the familiar smiling buddy. Scheduled water routines can ring. Periodic hydration nudges remain quiet.

While the full-screen alarm is open, press a volume button, Back or a regular hardware key to silence it and snooze for the configured length. Keyboard navigation and focused buttons retain their normal behavior. Turning the screen off during ringing also snoozes it. Android owns the Power key, so automatic screen sleep can have the same effect. System keys and keys delivered to another app are outside Remibuds' control.

## Choosing dates

Tap the date on Today, History, Routines or More to expand a month below it. Use the arrows beside the month to browse without changing the selected day. Pick a day to apply it and close the calendar. Back or Escape dismisses it without selecting a date. Today and History keep their one-day arrows and Today shortcut.

The start date, due date, reported date and both CSV range fields use the same calendar. A date in a form applies to that field only. Use Clear date to remove an optional start date.

## What the app does

- Medicine/care types, activities and to-dos retain their names, notes, amounts, illustrations, multiple times, days, start dates, due dates and before/repeat options.
- Today supports Record, Snooze, Skip, earlier reports and Undo. Shared reminders keep explicit member selection and separate reports. History supports routine filtering, time correction and Undo. Medicine schedule changes after a report take effect tomorrow.
- Alarms use the selected system/custom ringtone. A native screen handles Record, Snooze and Dismiss without opening the main app. Each unattended ring stops after 60 seconds and uses the selected snooze duration, for at most three automatic snoozes. A fourth ring stops without another retry. Ringing uses a silent companion notification to avoid a second notification sound. OS service rejection falls back to a normal actionable notification.
- Personal water tracking defaults to a 2-litre goal and configurable glass size, interval and hours. Quiet reminders pause at the goal. The buddy garden grows from actual logged water; collecting its three suns never fabricates water or routine records.
- System / Day / Night appearance applies to all web screens, forms and the native alarm. The Starlight tabs, VMS character, illustrated day and night gardens, floating Add action and bundled OFL Noto Sans font use local assets. Routines include an on-device search field.
- Streaks, editable rotating nudge texts, nudge hours, quiet early alerts, 12/24-hour time and snooze choices remain available.
- Manual JSON backup/restore, history CSV export, donation links, diagnostics and local-data deletion remain available. Automatic cloud backup and device transfer are excluded; records reflect the user's reports, not proof of taking a medicine.

## Signing future updates

Keep the private signing key and its password outside the repository. Back up both securely. The public SHA-256 fingerprint in `android/release-certificate.sha256` pins the 2.4.4 certificate. The older 2.0.4 download uses an independent signing identity.

Use `python3 android/build-upgrade.py --keystore /private/path/to/release.p12 --alias remybirds --gradle /path/to/gradle` with `CARE_STORE_PASSWORD`, `CARE_KEY_PASSWORD`, `JAVA_HOME` (JDK 21) and `ANDROID_HOME` supplied securely. The build uses Gradle 8.13 and Android SDK 36. The script validates the certificate before assembly and checks the signed APK, application ID, label and release mode afterwards. Increase the version code for each update.

## Verification

Run `npm test` here for the JavaScript models. Run Android `testDebugUnitTest` (or release equivalent) and `lintRelease` with the SDK/JDK configured. `android/run-device-checks.py` and `android/run-background-alarm-check.py` run destructive synthetic-data acceptance tests on an explicitly named disposable emulator; never run them against a user's installation.

See [2.4.4 validation](../docs/remibuds-2.4.4-validation.md) for results and device limitations. The optional `--scenario layout`, `--scenario calendar` and `--scenario starlight` suites require a disposable emulator on API 30 or later.
