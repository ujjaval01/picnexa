# Picnexa

**Every Picture. Smarter Memories.**

Picnexa is an Android photo and media organization app built with **Kotlin** and **Jetpack Compose**. It is being developed to provide a more organized way to browse, group, revisit, and manage personal photos and videos.

> **Project status:** Picnexa is under active development. Some screens currently use local sample data and are not yet backed by a complete persistent data layer. Feature availability and behavior may change as development continues.

## Project areas

The current codebase includes UI and navigation for:

- Photo and video gallery
- Albums and favorites
- Photo viewing and editing screens
- Memories and time capsules
- Search
- Calendar and photo map
- Storage dashboard
- Trash and private vault screens
- Video playback
- Profile and settings

These entries describe areas present in the repository; they should not be interpreted as a claim that every workflow is production-ready or fully implemented.

## Tech stack

- Kotlin
- Android SDK
- Jetpack Compose and Material 3
- Navigation Compose
- Hilt
- Coil
- AndroidX Media3
- Kotlin Coroutines and Serialization
- WorkManager
- ML Kit
- Biometric and AndroidX Security libraries

Dependency versions and configuration are maintained in `gradle/libs.versions.toml` and the Gradle build files.

## Requirements

- Android Studio with Android SDK Platform 36 installed
- JDK 17
- Android device or emulator running Android 8.0 (API 26) or newer

The app module currently declares `minSdk = 26`, `compileSdk = 36`, and Java/Kotlin JVM target 17.

## Get started

1. Fork this repository on GitHub.
2. Clone your fork:

   ```bash
   git clone https://github.com/<your-username>/picnexa.git
   cd picnexa
   ```

3. Open the project in Android Studio and allow Gradle to sync.
4. Install any SDK components requested by Android Studio.
5. Run the `app` configuration on an emulator or connected Android device.

Do not commit your local `local.properties`, signing keys, API keys, passwords, or other machine-specific/private configuration.

## Build and test

On macOS/Linux:

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

On Windows:

```bat
gradlew.bat assembleDebug
gradlew.bat testDebugUnitTest
```

The repository includes unit-test and instrumented-test source sets. Add or update tests when changing behavior. Device/emulator tests may require a configured Android environment.

## Contributing

Contributions are welcome from everyone. Before starting substantial work, open or comment on an issue to discuss the proposed change.

Please read [CONTRIBUTING.md](CONTRIBUTING.md), follow the [Code of Conduct](CODE_OF_CONDUCT.md), and use the issue and pull-request templates.

## Security

Please do not publish security vulnerabilities in public issues. See [SECURITY.md](SECURITY.md) for reporting guidance.

## License

Picnexa is licensed under the [MIT License](LICENSE).

The MIT license applies to project material owned by the Picnexa copyright holder. Third-party libraries, assets, fonts, and other externally sourced material remain subject to their own licenses and terms.