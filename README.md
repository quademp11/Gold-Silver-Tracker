# Gold & Silver Tracker

A native Android app to follow gold and silver prices and your precious metals
portfolio in one place.

**Current state: Phase 1, the Home Dashboard UI.** The interface is complete.
No price API is connected yet, so rates show "Rate unavailable" instead of a
number. Portfolio figures stay empty until holdings are added in a later phase.

## Features

- Branded dashboard header with a refresh action.
- Portfolio overview card: current value, total investment, profit/loss and
  profit/loss percentage.
- Market selector: Pakistan Local Market (PKR) and International Market (USD).
- Gold and silver cards with price per gram, price per tola, daily change and
  last updated time.
- Bottom navigation: Dashboard, Portfolio, Transactions, Alerts, Settings.
  The last four screens are placeholders for Phase 2.
- Loading, unavailable and error states for every rate and portfolio figure.
- Responsive layout: metal cards sit side by side on tablets and stack on
  phones.

## Tech stack

- Kotlin
- Jetpack Compose
- Material 3
- Navigation Compose
- Gradle with Kotlin DSL (version catalog in `gradle/libs.versions.toml`)
- MVVM with `StateFlow`
- GitHub Actions CI (`.github/workflows/android-ci.yml`)

## Requirements

- Android Studio (latest stable)
- JDK 17 or newer
- Android SDK 35

## Build

```bash
./gradlew :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Tests

```bash
# Unit tests (JVM)
./gradlew :app:testDebugUnitTest

# UI tests (needs a connected device or emulator)
./gradlew :app:connectedDebugAndroidTest
```

## Project structure

```
app/src/main/java/com/quademp11/goldsilvertracker/
├── MainActivity.kt              # App entry point
├── AppRoot.kt                   # Bottom navigation shell
├── data/
│   ├── model/                   # Market, MetalPrice, MetalType, PortfolioSummary
│   └── repository/              # Repository contracts + empty placeholders
└── ui/
    ├── components/              # Reusable cards, value rows, selector, states
    ├── dashboard/               # Dashboard screen, ViewModel, UI state
    ├── format/                  # PriceFormatter helpers
    ├── navigation/              # Destinations, bottom bar, nav host
    └── theme/                   # Colours, typography, test tags
```

Each screen has a stateless composable that takes a UI state object, and a
ViewModel that exposes that state through a `StateFlow`. Data comes from
repository interfaces. No repository implementation returns real data yet.

## No fake data

- No rates, changes or portfolio values are hardcoded.
- Missing values show "Rate unavailable" or a dash (—).
- `NoPriceSourceRepository` returns an empty list on purpose.

## Documentation

- [PROJECT_STATUS.md](PROJECT_STATUS.md) — phase status, architecture and tests

## Next steps

- Phase 2: portfolio holdings and transactions
- Phase 3: real gold and silver price source for both markets
- Phase 4: alerts, settings and charts
