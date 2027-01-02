# On Mind

On Mind is a modular productivity application for personal organization and activity tracking. It follows a local-first approach and allows users to customize their experience through optional modules.

Developed as part of the Mobile Software Engineering course at Technische Hochschule Mittelhessen (THM), Winter Semester 2026/27.

## Tech Stack

- Kotlin Multiplatform: Shared application logic for Android and Web
- Compose Multiplatform: Cross-platform user interface
- Room / SQLite: Local data persistence on Android)
- Go / PostgreSQL: Backend and synchronization

## Project Structure

- ``androidApp/``: Android application entry point
- ``shared/``: Shared UI and business logic
- ``webApp/``: Web application entry point

## Getting Started 

Open the project in Android Studio and let Gradle synchronize.

**Android build:**

````bash
./gradlew :androidApp:assembleDebug
````


**Web (Wasm):**

````bash
./gradlew :webApp:wasmJsBrowserDevelopmentRun
````


On Windows, use .\gradlew.bat instead of ./gradlew.

### Running tests

Use the run button in your IDE's editor gutter, or run tests using Gradle tasks:

### Android Host Tests

Local JVM tests that do not require an Android device or emulator.

```bash
./gradlew :shared:testAndroidHostTest :core:data:testAndroidHostTest
```

### Android Device Tests

Instrumentation tests that require a running Android emulator or a connected Android device with USB debugging enabled.

```bash
./gradlew :core:data:connectedAndroidDeviceTest :shared:connectedAndroidDeviceTest
```

Test locations:
- `core/data/src/androidDeviceTest/` (Core database persistence)
- `shared/src/androidDeviceTest/` (module configuration restored after app restart)


### Web Tests

**Wasm target:**

```bash
./gradlew :shared:wasmJsTest
```

**JS target:**

```bash
./gradlew :shared:jsTest
```

## Documentation

- Architecture Decision Records:
  - [ADR-01: Modular Core Architecture & Module Interfaces](docs/adr/ADR-01-modular-core-architecture.md)
  - [ADR-02: Local Persistence & Offline-First Storage](docs/adr/ADR-02-local-persistence.md) (draft)
- Further technical documentation and development guidelines are available in the [Project Wiki](https://github.com/akuumaa/mse_project/wiki).
