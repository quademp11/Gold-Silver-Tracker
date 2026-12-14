# Gold & Silver Tracker

A native Android app to follow gold and silver prices in one place.

This is the initial project setup. It has a working home screen only. No price
source or API is connected yet.

## Tech stack

- Kotlin
- Jetpack Compose
- Material 3
- Gradle with Kotlin DSL (version catalog in `gradle/libs.versions.toml`)
- MVVM

## Requirements

- Android Studio (latest stable)
- JDK 17 or newer
- Android SDK 35

## Build

```bash
./gradlew :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Project structure

```
app/src/main/java/com/quademp11/goldsilvertracker/
├── MainActivity.kt              # App entry point
├── data/
│   ├── model/                   # Data models (MetalPrice, MetalType)
│   └── repository/              # Repository contracts
└── ui/
    ├── home/                    # Home screen, ViewModel, UI state
    └── theme/                   # Material 3 theme, colors, typography
```

`HomeScreen` shows the app title and an empty state. Data comes from
`HomeViewModel` through a `StateFlow`.

## Next steps

- Add a price repository implementation
- Add a real price source
- Add price list and chart screens
