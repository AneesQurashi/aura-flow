# AuraFlow — Native Android Productivity & Personal Tracker

Offline-first personal productivity hub built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, **DataStore Preferences**, **Firebase Auth** (optional) and **Gemini** (optional), wrapped in a Glassmorphism UI.

## Getting Started
1. Open `AuraFlow/` in Android Studio (AGP 8.7.3, Kotlin 2.0.21, Compose BOM 2024.12.01).
2. Set your Android SDK path in `local.properties` (`sdk.dir=...`).
3. Sync Gradle and run. Sample data is seeded on first launch; tap **Continue Offline as Guest** to explore immediately.

## Optional: Live Gemini AI
Add a key from [Google AI Studio](https://aistudio.google.com/) to `local.properties`:
```properties
GEMINI_API_KEY=your_actual_key_here
```
`BuildConfig.GEMINI_API_KEY` powers Smart Quick-Add, AI Daily Briefing, Task Breakdown, Note Summarizer, and AI Hub chat. Without a key or offline, a deterministic **Offline Demo AI** fallback keeps all features working.

## Optional: Firebase Authentication
Create a Firebase Android app with package `com.auraflow`, enable Email/Password sign-in, and place `google-services.json` in `app/`. The Google Services plugin is applied automatically only when that file exists; the app builds and runs offline without it.

## Architecture
- **MVVM / UDF**: `AuraViewModel` + `AuthViewModel` with `StateFlow` UI state and manual `ViewModelProvider.Factory`.
- **Offline source of truth**: Room (`tasks`, `habits`, `habit_completions`, `expenses`, `notes`), seeded once via `AuraRepository`.
- **Settings**: DataStore Preferences (currency, accent palette, blur intensity/enabled, auth mode, onboarding & seed flags).
- **Glassmorphism**: `AmbientBackdrop` + `GlassSurface` / `GlassCard` / `FrostedSheet`; `Modifier.blur` on Android 12+ with a translucent scrim fallback below API 31.

## Build an APK with GitHub Actions (no Android Studio needed)
Push this folder to a GitHub repository. `.github/workflows/build-debug-apk.yml` runs on every push and on manual **Run workflow** triggers, then publishes `AuraFlow-debug-apk` under the run's **Artifacts**. Download the ZIP on your phone, extract `app-debug.apk`, and tap it (allow "Install unknown apps").

Optional repository secrets (Settings → Secrets and variables → Actions):
- `GEMINI_API_KEY` — enables live Gemini AI in the built APK.
- `GOOGLE_SERVICES_JSON` — the full contents of `google-services.json`, enabling Firebase sign-in.

