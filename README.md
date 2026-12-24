# PerfCheck Pro - Android app

Native Android wrapper for the PerfCheck Pro web app. All 5 test suites run inside the app
(the web files are bundled in `app/src/main/assets/index.html`, so it works offline).
The Android app adds real device data and an **Optimizer** that uses **Shizuku**.

## Build the APK on GitHub (no Android Studio needed)

1. Create a free GitHub account and a new **empty repository** (e.g. `perfcheck-android`).
2. Upload everything from this folder to the repository root.
   - Easiest on a PC: unzip, then drag all files and folders into the GitHub upload page.
   - The `.github` folder is hidden on some phones. If it is missing after upload, tap
     **Add file -> Create new file**, type `.github/workflows/build-apk.yml` as the name
     and paste the contents of that file.
3. Open the **Actions** tab. The workflow **Build Android APK** starts by itself
   (or tap it -> **Run workflow**). It takes about 4-8 minutes.
4. When it turns green, open the run and download **PerfCheckPro-debug-apk** from *Artifacts*.
   Unzip it and install `app-debug.apk` (allow "Install unknown apps" for your browser/files app).

The APK is signed with the standard Android *debug* key. That is fine for personal use.

## Optional settings (e-mail codes and Share)

By default, e-mail verification shows a demo code on screen. To send real e-mails, deploy the
backend from the web version (`api/` folder, Vercel + Resend), set the Vercel variable
`ALLOW_ORIGIN=https://appassets.androidplatform.net`, then add this to the **Build debug APK**
step in `.github/workflows/build-apk.yml`:

    run: gradle :app:assembleDebug -PbackendUrl=https://YOUR-APP.vercel.app/api -PsiteUrl=https://YOUR-APP.vercel.app

## Shizuku (mid-level access)

The Optimizer needs the free **Shizuku** app (https://shizuku.rikka.app):

1. Install Shizuku and start it (Wireless debugging on Android 11+, or root).
2. Open PerfCheck Pro -> **Optimizer** (home screen banner or side menu) -> **Grant Shizuku permission**.
3. Run actions. Only these fixed actions exist (see `Commands.kt`), nothing else can be executed:

| Action | Command used |
|---|---|
| Deep scan (read-only) | `dumpsys battery/meminfo/thermalservice`, `df`, `pm list packages` |
| Clear all app caches | `pm trim-caches 999G` |
| Stop background apps | `am kill-all` |
| Optimize app code | `cmd package bg-dexopt-job` |
| Speed-compile apps | `cmd package compile -m speed-profile -a` |
| Storage maintenance | `sm idle-maint run` |
| Faster / reset animations | `settings put global *_scale 0.5 / 1.0` |

Without Shizuku, all test suites, device info and battery data still work.

## Project layout

- `app/src/main/assets/index.html` - the web app (same file as the website)
- `MainActivity.kt` - WebView host, back button, Shizuku listeners
- `NativeBridge.kt` - `window.Android` (device info, battery, share, Shizuku calls)
- `ShizukuHelper.kt`, `UserService.kt`, `IUserService.aidl` - Shizuku privileged service
- `.github/workflows/build-apk.yml` - GitHub Actions build

Requirements: Android 8.0 (API 26) or newer. Built with AGP 8.5.2, Kotlin 1.9.24, Gradle 8.7, JDK 17.
