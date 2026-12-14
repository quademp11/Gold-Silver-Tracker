# Gold & Silver Tracker

A native Android app to record gold and silver purchases and follow your
holdings.

**Current state: Phase 2. Portfolio, holdings and purchase transactions are
done.** Purchases are saved in a local Room database and stay on the device.
No price API is connected yet, so market rates stay "Rate unavailable" and no
market value or profit/loss is shown.

## Features

### Dashboard

- Branded header with a refresh action.
- Portfolio overview: current value (unavailable), total invested (from saved
  purchases), profit/loss (unavailable).
- Holdings card with total gold and silver grams and tola equivalent, read from
  the database.
- Market selector: Pakistan Local Market (PKR) and International Market (USD).
- Gold and silver rate cards with loading, unavailable and error states.

### Portfolio

- Total invested per currency (PKR and USD are never added together).
- Purchase count.
- Gold and silver holdings: gross grams, fine grams, tola, troy ounce and cost.
- Empty, loading and error states, plus an add purchase button.

### Transactions

- Every saved purchase, newest first.
- Each row shows metal, weight with purity, date, notes and total cost.
- Tap a row to edit it. The delete icon asks for confirmation.
- Empty, loading and error states, plus an add button.

### Purchase form

Fields: metal, quantity, unit (grams, tola, troy ounce), gold purity (24K, 22K,
21K, 18K, custom percent), purchase rate, rate unit, currency (PKR or USD),
purchase date, additional fees and notes.

- Add, view, edit and delete purchases.
- Validation for every field with clear messages.
- A live total cost preview before saving.
- Every stored purchase keeps the weight in grams.

## Unit conversion

All quantities are stored in grams:

- 1 tola = 11.6638038 grams
- 1 troy ounce = 31.1034768 grams

Gold purity uses karat / 24 as the fine fraction. A custom purity uses the
entered percentage. Silver has no purity field and keeps its full weight.

## Tech stack

- Kotlin
- Jetpack Compose, Material 3
- Navigation Compose
- Room (with KSP) for the local database
- Gradle Kotlin DSL with a version catalog
- MVVM with `StateFlow`
- GitHub Actions CI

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
# Unit tests (JVM, includes Room DAO tests with Robolectric)
./gradlew :app:testDebugUnitTest

# UI tests (needs a connected device or emulator)
./gradlew :app:connectedDebugAndroidTest
```

Unit tests cover unit conversion, purchase validation, portfolio totals and
database add, update, read and delete.

## Project structure

```
app/src/main/java/com/quademp11/goldsilvertracker/
├── MainActivity.kt              # App entry point
├── AppRoot.kt                   # Bottom navigation shell
├── AppContainer.kt              # Application class + repositories
├── data/
│   ├── local/                   # Room entity, DAO, database
│   ├── model/                   # Purchase, PortfolioSummary, units, purity
│   └── repository/              # Purchase, portfolio and price contracts
├── domain/                      # Conversions, validation, totals
└── ui/
    ├── components/              # Cards, fields, states, selector
    ├── dashboard/               # Dashboard screen, ViewModel, UI state
    ├── portfolio/               # Portfolio screen and ViewModel
    ├── purchase/                # Add/edit purchase form
    ├── transactions/            # Transactions list and ViewModel
    ├── format/                  # Price and date formatting
    ├── navigation/              # Destinations, bottom bar, nav host, routes
    └── theme/                   # Colours, typography, test tags
```

## No fake data

- No rates, changes, market values or profit/loss are made up.
- A missing value shows "Rate unavailable" or a dash (—).
- Costs come only from the purchases you save.

## Documentation

- [PROJECT_STATUS.md](PROJECT_STATUS.md) — phase status, architecture and tests

## Next steps

- Phase 3: real gold and silver price source, market value and profit/loss
- Phase 4: alerts, settings and charts
