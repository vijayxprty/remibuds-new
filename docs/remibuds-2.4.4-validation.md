# Remibuds 2.4.4 · Build 26

Signed Android release · 14 December 2026

## Install

Open **Remibuds-2.4.4.apk** and select **Update** over 2.4.3. Keep the existing app installed. If Android offers a separate installation or reports a signature mismatch, leave your current copy and records intact. Earlier packages can have a different identity. Export a JSON backup before changing installations.

## What changed

- Add stays at the bottom right, 15 CSS pixels above the Starlight navigation. The water card uses its full width and puts the Visit garden label toward the inside on phones. The dock has no faded overlay. Content can pass behind the fixed buttons as it scrolls. Scroll a little if a control sits directly under Add.
- The full-width, opaque dialog header covers the focus outlines as fields scroll underneath. The time picker uses the current theme throughout, including AM/PM, the colon, arrows and remove button.
- The Noto Sans buttons use the available width according to their labels. View history stays on one line in the tested layouts. On small screens or with larger fonts, the app can stack buttons and wrap longer text at word boundaries. Going somewhere has room for both words.
- Eleven VMS scenes cover morning, afternoon and night medicine, meals, water, walking, cycling, exercise, rest, sleep and to-dos. Medicine artwork follows the suggested time of day until you select a picture. Your saved choice stays available when you edit the routine.
- Use Visit garden to open the animated island, collect the three suns and log or undo water. Only logging drinks changes water intake. The privacy and creator footer appears on the main More screen.

## Verification

All 21 Android scenarios passed on two Android 15 emulators with synthetic records. The installed APK matched the download byte for byte on both emulators. The upgrade check recorded a routine through a real background alarm on 2.4.3, installed 2.4.4 in place, then compared the installation timestamp and the displayed routine and history. All matched.

- All 117 JavaScript tests and 101 Android JVM tests passed. Android lint reported zero errors and 12 warnings covering launcher resources, SDK compatibility and JavaScript in the local WebView.
- Browser tests covered 154 typography checks, seven detail-button touch flows, 249 form assertions and 104 calendar layout measurements. The floating button stayed fixed through 1,289 scroll positions. All 378 tested control instances could scroll into reach. The garden label cleared Add across 49 portrait layouts with the reminder banner.
- The installed app passed calendar selection, keyboard entry and save, the scrolled dialog header, time selection layout, image loading, history filtering, theme persistence, navigation, search, ringtone selection and playback controls. Garden tests checked frame changes, three sunshine taps, water tracking and persistence. Browser tests also exercised graphics fallback and day rollover.
- Alarm tests covered simultaneous and grouped reminders, notification actions, permission denial, service fallback, screen-off delivery and snoozing via volume, Back, a letter key and Power turning the screen off. The unattended test timed all four real one-minute rings. It verified each of the three saved five-minute snoozes and accelerated only the waits between rings. The fourth ring stopped without another snooze or a completion record.
- A reboot check verified that the early alert was rescheduled and delivered with the app closed. A separate background test checked an alarm and Record action without the Android test runner active in the app.

## Limits

The emulators ran without audio output. The tests verified playback state and controls. Physical speaker volume, custom audio files on your phone, manufacturer battery restrictions and Samsung lock-screen behavior remain unverified. Android controls the Power key. The app snoozes when the screen turns off during ringing, which can also happen through automatic sleep. System-reserved keys may stay with Android.

## Package

The app uses its existing Android ID `app.remybirds` and displays **Remibuds**. The signed APK is a standalone, non-debuggable build with no Internet permission. Its signer matches 2.4.3. All 79 bundled web files and the alarm artwork matched the release sources byte for byte.

- APK SHA-256 `6a5c27c9e0f9bfec7508da55e4d7cceeb68e817e8a50851c552b8434c56a4f63`
- Signing certificate SHA-256 `e1c2bb91a9f7ec086b1d0db0c117fb46f244ba30c30db40ccff9d31f74638fe8`
