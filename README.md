# 20-Hour Challenge Timer — Full-Stack Offline-First Android App

A complete, offline-first Android application (Kotlin + Jetpack Compose + Room + Foreground Service + WorkManager) paired with an optional FastAPI + SQLite sync backend.

## Architecture Overview

- **100% Offline-First on Android**:
  - **Local Database (Room / SQLite)**: Every challenge, elapsed duration, and individual focus session is stored locally on the device. The app works indefinitely with zero internet connection.
  - **Accurate Background Timer (`TimerForegroundService` + Wall-Clock Timestamps)**: Tracks elapsed time using `System.currentTimeMillis()` persisted in Room. Even if the app is swiped away or the phone restarts (`BootReceiver`), your 20-hour progress is preserved accurately.
  - **Automatic Sync Queue (`WorkManager` + `SyncWorker`)**: Changes are tagged `PENDING_CREATE` or `PENDING_UPDATE` locally and synced automatically via Retrofit when a backend URL is configured and internet connectivity is available.
- **Full-Stack Backend (`backend/`)**:
  - FastAPI + SQLAlchemy + SQLite REST server exposing `/api/v1/health`, `/api/v1/challenges`, and `/api/v1/sync` (idempotent offline-first merge).

## Project Structure

```text
Timer20HoursChallenge/
├── android-app/                 # Open this folder in Android Studio
│   ├── app/src/main/java/com/challenge20h/app/
│   │   ├── data/local/          # Room entities, DAO, AppDatabase
│   │   ├── data/remote/         # Retrofit API & DTOs
│   │   ├── data/repository/     # Offline-first ChallengeRepository
│   │   ├── service/             # TimerForegroundService & BootReceiver
│   │   ├── worker/              # WorkManager SyncWorker
│   │   └── ui/                  # Jetpack Compose screens, Theme, ViewModel
│   ├── gradle/libs.versions.toml
│   ├── build.gradle.kts
│   └── settings.gradle.kts
└── backend/                     # Optional FastAPI + SQLite sync server
    ├── main.py
    ├── database.py
    ├── models.py
    ├── schemas.py
    ├── requirements.txt
    └── Dockerfile
```

## Running the Android App (Android Studio)

1. Open **Android Studio** (Ladybug / Meerkat or newer) and select **Open** → choose the `android-app/` folder.
2. Let Gradle sync (JDK 17 recommended).
3. Run on an Android emulator or physical device (Android 8.0 / API 26+).
4. Grant notification permission on Android 13+ so the live 20-hour timer notification stays visible in the background.
5. **Works immediately offline** — no backend is required to use all timer, challenge, milestone, and session log features.

## Running the Optional Sync Backend

```bash
cd backend
python3 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
uvicorn main:app --host 0.0.0.0 --port 8000 --reload
```

Or with Docker:

```bash
cd backend
docker build -t challenge20h-backend .
docker run -p 8000:8000 challenge20h-backend
```

Then open the **Sync** tab inside the Android app, enter your server URL (e.g., `http://10.0.2.2:8000/` for Android Emulator or `http://<YOUR_LAN_IP>:8000/` for a physical phone on the same Wi-Fi), and tap **Sync Now**.

## Build the APK in the Cloud (No Android Studio Needed)

This repository includes `.github/workflows/build-apk.yml`:

1. Create a free GitHub repository and upload the unzipped contents of `Timer20HoursChallenge/`.
2. Open the **Actions** tab on GitHub and click **Build Android APK** (it runs automatically on push, or click **Run workflow**).
3. When the job finishes (~2 minutes), download **Timer20HoursChallenge-debug-apk** from the **Artifacts** section and install `app-debug.apk` on your Android phone.
