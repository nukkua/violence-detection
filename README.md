# Amanu

Amanu is a personal safety prototype for Android. When listening mode is on, the app uses Android speech recognition (`es-BO`) to detect a wake phrase. When it recognizes the phrase, the app asks the server to create and send an alert, including the last known location if available. The app then uploads WAV audio clips to the server for analysis.

This repository contains only the Android client. It does not include the alert server or the audio analysis model. Amanu is not a substitute for emergency services.

## Demo

[![Live demo of Amanu detecting its wake phrase and uploading six audio windows](doc/demo.gif)](doc/demo.mp4)

[Watch the MP4](doc/demo.mp4) to see Amanu detect `alerta` on an Android emulator and stream six 4-second WAV windows to a local FastAPI and PostgreSQL backend.

## Requirements

- Android Studio with support for Android Gradle Plugin 8.12.3, or the Android SDK command-line tools.
- JDK 17 and Android SDK Platform 36. The project includes the Gradle Wrapper (Gradle 8.13).
- A device or emulator running Android 7.0 (API 24) or later. To test the full workflow, it needs a microphone, a speech recognition service, and a supported authentication method already set up.
- A compatible server reachable from the device or emulator to test registration, alerts, and audio analysis.

## Setup and installation

1. Clone the repository and open the `violence-detection` folder in Android Studio:

   ```bash
   git clone https://github.com/nukkua/violence-detection.git
   cd violence-detection
   ```

2. Set `BASE_URL` in [`app/build.gradle.kts`](app/build.gradle.kts) to your server's URL, keeping the trailing slash. The network configuration permits unencrypted HTTP only for the local host listed in [`network_security_config.xml`](app/src/main/res/xml/network_security_config.xml). Use HTTPS, or update the exception if you need to use HTTP with a different host for local testing only.
3. Sync Gradle, select a device or emulator, and run the `app` module. Alternatively, set `ANDROID_HOME` or set `sdk.dir` in `local.properties`, then run these commands from the repository root:

   ```bash
   ./gradlew :app:assembleDebug
   ./gradlew :app:installDebug
   ```

The client's HTTP API contract is defined in [`AmanuApi.kt`](app/src/main/java/com/example/amanu/network/AmanuApi.kt): `POST /users` registers a profile, `POST /alerts` creates an alert, `POST /alerts/{id}/send` requests that the server send it, and `POST /predict` accepts WAV audio in a multipart request for analysis. Use a test server and dummy data: the workflow sends profile data, recognized text, audio, and location (if available) to the server.

## Usage

1. Open Amanu, complete registration, and authenticate using a method supported by your device. The app interface is in Spanish.
2. Open the wake phrase option in Settings to customize the phrase. The default wake phrase is `alerta`.
3. Grant microphone access and enable notifications before turning on listening mode from the home screen. Location permission is optional.
4. In a test environment, say the phrase to test the alert workflow. Listening mode shows a notification while the service is active. Use the stop button to leave listening mode without triggering an alert.

## Technology stack and project structure

The UI is written in Kotlin with Jetpack Compose, Material 3, and Navigation Compose. AndroidX Biometric handles authentication, and Preferences DataStore stores local settings. The HTTP client uses Retrofit, OkHttp, and Moshi.

The `app` module's Kotlin source is in [`app/src/main/java/com/example/amanu/`](app/src/main/java/com/example/amanu/):

| Path | Contents |
| --- | --- |
| `navigation/`, `splash/`, `onboarding/`, `auth/`, `biometric/` | Navigation, registration, and app unlocking. |
| `home/`, `settings/`, `keyword/`, `permissions/` | Home screen and listening mode settings. |
| `listening/` | Foreground service, speech recognition, and WAV audio capture. |
| `data/`, `network/` | Preferences, data models, and API client. |
| `ui/theme/` | Colors, typography, and Compose theme. |

Android resources are in [`app/src/main/res/`](app/src/main/res/). Run unit tests with `./gradlew :app:testDebugUnitTest`. To run instrumented tests, connect a device or emulator and run `./gradlew :app:connectedDebugAndroidTest`.
