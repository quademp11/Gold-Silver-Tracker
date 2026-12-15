# Gold & Silver Tracker

A native Android app to record gold and silver purchases and sales, and follow
your remaining holdings.

**Current state: Phase 4. Financial calculation engine is done.** Purchases and
sales are saved in a local Room database and stay on the device. A testable
financial engine now computes weighted average cost, realized profit/loss,
remaining cost basis and unrealized profit/loss when a market rate is supplied.
No price API is connected yet, so market rates stay "Rate unavailable" and
unrealized figures stay unavailable unless a rate is provided.

## Features

### Dashboard

- Branded header with a refresh action.
- Portfolio overview: current value (unavailable), total invested (from saved
  purchases), profit/loss (unavailable).
- Holdings card with the remaining gold and silver grams and tola equivalent,
  read from the database after sales are subtracted.
- Market selector: Pakistan Local Market (PKR) and International Market (USD).
- Gold and silver rate cards with loading, unavailable and error states.

### Portfolio

- Total invested per currency (PKR and USD are never added together).
- Purchase count.
- Remaining gold and silver holdings: gross grams, fine grams, tola, troy
  ounce, sold grams and cost.
- Empty, loading and error states, plus an add purchase button.

### Transactions

- Two separate histories with a Purchases / Sales switch.
- Purchases: every saved purchase, newest first, with metal, weight, purity,
  date, notes and total cost.
- Sales: every saved sale, newest first, with metal, weight, purity, date,
  notes and net proceeds.
- Tap a row to edit it. The delete icon asks for confirmation.
- Empty, loading and error states, plus an add button for the shown history.

### Purchase form

Fields: metal, quantity, unit (grams, tola, troy ounce), gold purity (24K, 22K,
21K, 18K, custom percent), purchase rate, rate unit, currency (PKR or USD),
purchase date, additional fees and notes.

- Add, view, edit and delete purchases.
- Validation for every field with clear messages.
- A live total cost preview before saving.
- Every stored purchase keeps the weight in grams.

### Sale form

Fields: metal, quantity, unit (grams, tola, troy ounce), gold purity (24K, 22K,
21K, 18K, custom percent), sale rate, rate unit, currency (PKR or USD), sale
date, additional fees and notes.

- Add, view, edit and delete sales. Each sale has a unique transaction id that
  never changes when the sale is edited.
- Partial and full sales are both allowed.
- The form shows the grams available for the chosen metal and purity.
- A sale cannot be more than the available grams. The sale being edited is not
  counted against itself.
- Net proceeds = gross amount (quantity x rate) minus fees. Fees cannot be more
  than the gross amount.
- Validation for every field with clear messages.

## Unit conversion

All quantities are stored in grams:

- 1 tola = 11.6638038 grams
- 1 troy ounce = 31.1034768 grams

Gold purity uses karat / 24 as the fine fraction. A custom purity uses the
entered percentage. Silver has no purity field and keeps its full weight.

Sales are matched to purchases by metal and, for gold, by the same purity. The
remaining grams of a match are its purchased grams minus its sold grams.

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
# Unit tests (JVM, includes Room DAO and migration tests with Robolectric)
./gradlew :app:testDebugUnitTest

# UI tests (needs a connected device or emulator)
./gradlew :app:connectedDebugAndroidTest
```

Unit tests cover unit conversion, purchase and sale validation, holdings
matching, portfolio totals, database add, update, read and delete, the version
1 to version 2 migration, and the sale form ViewModel.

## Database

- Room database `gold_silver_tracker.db`, version 2.
- Tables: `purchases` (unchanged from version 1) and `sales`.
- A migration from version 1 to version 2 adds the `sales` table and keeps
  every saved purchase. Schemas are exported to `app/schemas/`.

## Project structure

```
app/src/main/java/com/quademp11/goldsilvertracker/
├── MainActivity.kt              # App entry point
├── AppRoot.kt                   # Bottom navigation shell
├── AppContainer.kt              # Application class + repositories
├── data/
│   ├── local/                   # Room entities, DAOs, database, migration
│   ├── model/                   # Purchase, Sale, PortfolioSummary, units
│   └── repository/              # Purchase, sale, portfolio and price contracts
├── domain/                      # Conversions, validation, holdings, totals
└── ui/
    ├── components/              # Cards, fields, states, selector
    ├── dashboard/               # Dashboard screen, ViewModel, UI state
    ├── portfolio/               # Portfolio screen and ViewModel
    ├── purchase/                # Add/edit purchase form
    ├── sale/                    # Add/edit sale form
    ├── transactions/            # Purchase and sale history
    ├── format/                  # Price and date formatting
    ├── navigation/              # Destinations, bottom bar, nav host, routes
    └── theme/                   # Colours, typography, test tags
```

## No fake data

- No rates, changes, market values, profit or loss are made up.
- A missing value shows "Rate unavailable" or a dash (—).
- Costs and proceeds come only from the transactions you save.

## Documentation

- [PROJECT_STATUS.md](PROJECT_STATUS.md) — phase status, architecture and tests

## Next steps

- Phase 5: price source for both markets, live market value, alerts and charts.
