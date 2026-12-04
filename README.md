# Stride

A running app that keeps the beat locked to your pace. Stride listens to your cadence and
adjusts the music: it pulls you forward when you fall behind and rewards you when you lock in.

This repository is a prototype: the app is a single web page (`www/index.html`) wrapped as an
Android app with [Capacitor](https://capacitorjs.com), plus a small native plugin that reads the
phone's built-in step counter.

## What's inside

- **Run:** live cadence chart, beat that follows your pace, guided run, pause and resume, daily challenge, weekly goal
- **Steps:** all-day step counter (native) with a calendar of past days
- **Crew:** invite friends (prototype only: sharing and duels are mocked)
- **Me:** profile, achievements, activity, records, insights, weekly recap, sounds, Stride Plus (mock) and settings
- Sign-in and payments are **mock screens**: nothing is verified or charged

## Project structure

```
www/index.html            The whole app (HTML, CSS, JavaScript)
native/                   Android code copied into the generated project at build time
  MainActivity.java       Registers the step counter plugin
  StepCounterPlugin.java  Reads the hardware step counter and keeps daily totals
assets/                   App icon and splash screen source images
capacitor.config.json     App id and name
package.json              Capacitor dependencies
.github/workflows/        Cloud build that produces the APK
```

The `android/` folder is generated during the build, so it is not stored in the repository.

## Build the APK in the cloud (no installs)

1. Push this repository to GitHub.
2. Open the **Actions** tab. The **Build Stride APK** workflow runs on every push, or press **Run workflow**.
3. When it finishes (about 5 to 8 minutes), open the run and download **stride-apk** under *Artifacts*.
4. Unzip it, send `stride-debug.apk` to your phone, tap it, and allow installing from unknown sources.

## Build on your own computer

Requires Node.js 20, JDK 17 and Android Studio.

```
npm install
npx cap add android
cp native/*.java android/app/src/main/java/com/stride/app/
npx @capacitor/assets generate --android
npx cap sync android
npx cap open android
```

Then add these lines to `android/app/src/main/AndroidManifest.xml` next to the INTERNET permission:

```
<uses-permission android:name="android.permission.VIBRATE" />
<uses-permission android:name="android.permission.ACTIVITY_RECOGNITION" />
<uses-feature android:name="android.hardware.sensor.stepcounter" android:required="false" />
```

## Changing the logo

Replace the images in `assets/` and rebuild: `icon-only.png`, `icon-foreground.png` and
`icon-background.png` (1024x1024) and `splash.png` / `splash-dark.png` (2732x2732).

## Notes and limits

- Debug build for testing, not a Play Store release (that needs a signed release build).
- Daily steps come from the phone's hardware counter and start from the first launch.
  Allow the "physical activity" permission when Android asks.
- The run screen's live cadence uses the web motion sensor, so it only works while the app is open.
- Data is stored on the device only. Accounts, cloud sync and the crew need a backend.
- Fonts load from Google Fonts and fall back to a system font when offline.

## Roadmap

Foreground service for runs with the screen off, real Google and Apple sign-in, cloud sync,
real crew features, music matching, and a signed Play Store release.
