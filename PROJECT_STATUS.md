# Project Status

Last updated: Phase 2 — Portfolio, Holdings and Purchase Transactions.

## Done

### Phase 1 — Home Dashboard UI

- Branded header, portfolio overview card, market selector.
- Gold and silver rate cards with loading, unavailable and error states.
- Five-section bottom navigation.

### Phase 2 — Portfolio and Transactions

- Room database (`gold_silver_tracker.db`) with one entity, `purchases`.
- DAO with add, update, delete, read by id and observe all (newest first).
- Purchase form with metal, quantity, unit, gold purity, custom purity,
  purchase rate, rate unit, currency, purchase date, fees and notes.
- Add, view, edit and delete purchases. Records persist across app restarts.
- All weights stored in grams. Conversion constants:
  - 1 tola = 11.6638038 g
  - 1 troy ounce = 31.1034768 g
- Portfolio screen: total invested per currency, gross and fine grams, tola and
  troy ounce equivalents, purchase count.
- Transactions screen: list, edit, delete with confirmation.
- Dashboard holdings card reads gold and silver grams from the database.

## Data and honesty rules

- No price API is connected.
- No price, change, market value or profit/loss is invented.
- Missing values show "Rate unavailable" or a dash (—).
- Costs are only the values the user entered, plus the fees they entered.
- Market value and profit/loss stay out until a price source exists (Phase 3).

## Architecture

MVVM with one-way data flow:

```
Compose screen -> ViewModel -> StateFlow<UiState>
                       |
                       v
            repository interfaces
                       |
                       v
        Room database (purchases table)
```

- `AppContainer` owns the database and repositories. `GoldSilverApplication`
  exposes one container for the app.
- `data/local` holds `PurchaseEntity`, `PurchaseDao` and `AppDatabase`.
- `data/repository` holds `PurchaseRepository`, `PortfolioRepository` and the
  still-empty price repository.
- `domain` holds `UnitConverter`, `PurchaseValidator` and the portfolio totals
  mapper. These are plain Kotlin, so they are unit tested without Android.
- `ui/*` holds stateless screens and their ViewModels.
- Schema export is enabled. The version 1 schema is in `app/schemas/`.

## Build

```bash
./gradlew :app:assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

## Tests

Unit tests (JVM):

```bash
./gradlew :app:testDebugUnitTest
```

- `UnitConverterTest` (6) — tola, troy ounce, round trip, rounding.
- `PurchaseValidatorTest` (12) — grams, tola and troy ounce purchases, karat and
  custom purity, fees, every validation rule.
- `PortfolioSummaryMapperTest` (3) — gold and silver totals, per-currency costs.
- `PurchaseDaoTest` (5) — insert, read, sort, update, delete (Robolectric).
- `PriceFormatterTest` (9) — amounts, per-currency costs, grams, percent, dates.
- `DashboardUiStateTest` (4), `DashboardViewModelTest` (4).

UI tests (Compose, need a device or emulator):

```bash
./gradlew :app:connectedDebugAndroidTest
```

`DashboardScreenTest` and `AppNavigationTest` cover the dashboard and bottom bar.

## Continuous integration

GitHub Actions (`.github/workflows/android-ci.yml`) runs on every push to
`main` and every pull request to `main`: builds the debug APK, runs unit tests
and uploads the APK as an artifact.

## Known limits

- No price source, so no market value, profit/loss or daily change.
- Portfolio screen does not yet group holdings per purchase; the Transactions
  screen lists every purchase.
- No migration path yet. The database is version 1, so future schema changes
  need a migration.
- No import or export of purchase records.

## Next phases

1. Phase 3 — price source for both markets, market value and profit/loss.
2. Phase 4 — alerts, settings and charts.
