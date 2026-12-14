# Remibuds

Remibuds is a free Android app for medication reminders, routines, to-dos and water tracking. A small garden grows as you log drinks. All reminders and records work offline, without an account.

**[Visit the website](https://vijayxprty.github.io/remibuds-new/)** · **[Download Remibuds 2.4.4 for Android](https://github.com/vijayxprty/remibuds-new/releases/download/v2.4.4/Remibuds-2.4.4.apk)** · [Release notes and SHA-256](https://github.com/vijayxprty/remibuds-new/releases/tag/v2.4.4)

![The Remibuds character with a new sprout in the garden](docs/assets/morning.jpg)

## Install or update

Requires Android 8.0 or newer. Download the APK on your phone and open it in Files. If you have 2.4.3, choose **Update** to keep your records. Leave your current installation in place if Android reports a signature conflict. See the [migration instructions](source/README.md#moving-existing-records) for older versions.

Open **More → Phone reminders** to review the permissions needed for alerts. You can use **More → Export backup** to keep a separate copy of your records. Uninstalling the app or clearing its data may erase them.

## Inside the app

- Choose illustrated routines, medicine schedules, one-time tasks and grouped reminders.
- Record, dismiss or snooze an alarm on its own screen. Unanswered alarms ring for a minute with up to three automatic snoozes.
- Browse your calendar, correct a recorded time, check streaks and export history to CSV.
- Set your own water goal, track drinks and visit the animated buddy garden.
- Choose a ringtone, 12- or 24-hour time, and a day, night or system theme.

A record reflects what you entered. It cannot verify whether you took a medicine.

## Project files

| Path | Contents |
| --- | --- |
| [source/android](source/android) | Android app, native alarms, bundled web assets and device tests |
| [source/web](source/web) | Interface, offline storage, illustrations, fonts and 3D garden |
| [source/tests](source/tests) | JavaScript tests |
| [docs](docs) | Static GitHub Pages site |
| [Release verification](docs/remibuds-2.4.4-validation.md) | Checks, device limitations and signing fingerprint |

## Build locally

Use a current Node.js version supporting ES modules and the Node test runner, JDK 21, the Android SDK with platform 36 and Gradle 8.13 on your PATH. Run these commands from the repository root.

```sh
(cd source && node --test tests/*.test.js)
gradle -p source/android :app:testDebugUnitTest :app:assembleDebug
```

The development build uses a local debug certificate. Use an emulator or a separate device for it. Official upgrades require the original signing key, which is kept outside this repository. See the [build and test guide](source/README.md).

For a local copy of the landing page run `python3 -m http.server 8080 --bind 127.0.0.1 --directory docs`, then open [localhost](http://127.0.0.1:8080/).

## Credits

Created by [Vijay Mamta Sahani](https://github.com/vijayxprty). The app includes [Three.js](source/web/vendor/THREE-LICENSE.txt), [Noto Sans](source/web/fonts/notosans-OFL.txt) and [Nunito](source/web/fonts/OFL-Nunito.txt).
