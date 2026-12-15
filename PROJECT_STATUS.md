# Project Status

Last updated: Phase 12 — Comprehensive QA, Bug Fixes & Release Preparation.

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

### Phase 3 — Sales Management

- Second Room table, `sales`, with a unique `transactionId` column and a unique
  index on it. The `purchases` table and its rows are unchanged.
- Database version 2 with `MIGRATION_1_2`, which adds the sales table, its two
  indexes and nothing else.
- Sale form: metal, quantity, unit (grams, tola, troy ounce), gold purity (24K,
  22K, 21K, 18K, custom percent), sale rate, rate unit, currency (PKR or USD),
  sale date, fees and notes.
- Add, view, edit and delete sales. A saved sale keeps its transaction id.
- Partial and full sales both work.
- Holdings are matched by metal and, for gold, by purity. Available grams =
  purchased grams minus sold grams for that match.
- A sale above the available grams is rejected with a clear message. The sale
  being edited is left out of the available grams.
- Transactions screen now has two separate histories: Purchases and Sales.
- Portfolio and dashboard holdings show the remaining grams after sales, plus
  the sold grams per metal.
- Net proceeds = gross amount minus fees. Fees cannot be more than the gross
  amount. No profit or loss is calculated.

### Phase 4 — Financial Calculation Engine

- Dedicated, testable engine: `domain/FinancialCalculator.kt` (with aliases
  `FinancialEngine`, `FinanceCalculator`, `ProfitLossCalculator`,
  `FinancialCalculationEngine`).
- Weighted average purchase cost per gram, including purchase fees, computed
  separately for gold and silver and per currency.
- Realized profit/loss per sale using a moving (weighted) average cost basis,
  with selling fees subtracted via net proceeds. Partial and full sales supported.
- Remaining quantity and remaining cost basis updated per sale; historical
  realized profit/loss is preserved when a later purchase is added.
- Gold purity matched through `HoldingsCalculator` keys, so the purity factor
  is never applied twice.
- Unrealized profit/loss is computed only when a valid market rate (and, where
  needed, a valid exchange rate snapshot) is supplied; otherwise it is
  unavailable.
- PKR and USD are never added together; per-currency maps and an optional
  combined total that requires valid exchange rates.
- Portfolio and dashboard now show realized profit/loss alongside investment.
- `PortfolioRepository.observeFinancialSummary()` exposes the engine result.
- `ExchangeRate` snapshot model added for currency conversion.
- 25 new unit tests in `FinancialCalculatorTest`.

## Data and honesty rules

- No price API is connected.
- No price, change, market value, profit or loss is invented.
- Missing values show "Rate unavailable" or a dash (—).
- Purchase costs and sale proceeds are only the values the user entered.
- Total invested stays the purchase cost; it is not reduced by sales, and no
  realised profit is derived from it.

## Architecture

MVVM with one-way data flow:

```
Compose screen -> ViewModel -> StateFlow<UiState>
                       |
                       v
            repository interfaces
                       |
                       v
   Room database (purchases and sales tables)
```

- `AppContainer` owns the database and repositories. `GoldSilverApplication`
  exposes one container for the app.
- `data/local` holds `PurchaseEntity`, `SaleEntity`, their DAOs, `AppDatabase`
  and the version 1 to version 2 migration.
- `data/repository` holds `PurchaseRepository`, `SaleRepository`,
  `PortfolioRepository` (combines both tables) and the still-empty price
  repository.
- `domain` holds `UnitConverter`, `PurchaseValidator`, `SaleValidator`,
  `HoldingsCalculator` and the portfolio totals mapper. These are plain Kotlin,
  so they are unit tested without Android.
- `ui/*` holds stateless screens and their ViewModels.
- Schema export is enabled. The version 1 and version 2 schemas are in
  `app/schemas/`.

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
- `SaleValidatorTest` (16) — gram, tola and troy ounce sales, karat and custom
  purity, fees and net proceeds, exact full sale, overselling, every rule.
- `HoldingsCalculatorTest` (8) — partial and full sales, metal and purity
  matching, custom purity, edit exclusion, no negative grams.
- `PortfolioSummaryMapperTest` (3) — gold and silver totals, per-currency costs.
- `PortfolioSummarySalesTest` (6) — remaining grams after partial and full
  sales, fine weight, metal and purity separation.
- `FinancialCalculatorTest` (25) — weighted average, partial/full sales, fees,
  gold purity, remaining cost basis, profitable/loss sales, currencies,
  missing exchange rates, zero/invalid inputs, rounding, history preservation.
- `PurchaseDaoTest` (5), `SaleDaoTest` (7) — insert, read, sort, update, delete,
  unique transaction ids, separate tables (Robolectric).
- `AppDatabaseMigrationTest` (3) — migration adds the sales table, keeps every
  purchase, adds the unique transaction index (Robolectric).
- `SaleFormViewModelTest` (9) — save, oversell block, partial sale, metal
  switch, edit exclusion, load, not found, delete.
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
- A sale is matched by metal and purity. Selling 24K gold does not reduce a
  22K holding, even though both are gold.
- Total invested is not reduced after a sale, and realised profit is not shown.
- No migration path beyond version 2 yet.
- No import or export of transaction records.

### Phase 11 — Complete Backup & Restore System

- Versioned JSON backup format with purchases, sales, alert rules, overlay prefs.
- Export via SAF and import with validation, preview, replace/merge restore.
- Database transaction for restore; rollback on failure.
- Backup screen under Settings.
- 4 new tests in BackupManagerTest.

### Phase 10 — Portfolio Analytics & Performance Charts

- Analytics screen with metal analytics, allocation, purity, monthly totals.
- Charts for monthly buy/sell using Canvas.
- Time range selector.
- 7 new tests in AnalyticsCalculatorTest.

### Phase 9 — Android Home-Screen Gold & Silver Tracker Widget

- AppWidget provider with small/medium/large layout support via resizing.
- Displays Pakistan and international gold/silver rates, portfolio value, P/L,
  last updated, stale indicator.
- Updates on market refresh, manual refresh, and periodic schedule.
- Tapping opens the main app; refresh action via PendingIntent.
- 3 new tests in WidgetDataFactoryTest.

### Phase 8 — Floating Live Market & Profit Overlay

- Overlay service with foreground notification and WindowManager.
- Bubble and expanded modes, dragging, persistent position.
- Settings screen for permission, mode, transparency, size, info toggles.
- Cached Room data for rates, portfolio summary and P/L.
- Boot receiver to restore overlay when allowed.
- 1 new test in OverlayPrefsTest.

### Phase 7 — Price Alerts, Portfolio Alerts and Surge/Crash Detection

- Room tables `alert_rules` and `alert_history` (DB v4, migration 3 to 4).
- Alert types: target above/below, surge/crash, portfolio P/L amount/percent.
- Surge/crash detection using timestamped snapshots with configurable windows
  (15m, 30m, 1h, 4h, 12h, 24h) and thresholds (1,2,3,5,10, custom).
- Cooldown and duplicate prevention in `AlertEvaluator`.
- Android notification channels, permission handling, history storage.
- Alerts screen with active rules, toggles, delete and history.
- Worker evaluates alerts after each successful market update.
- 11 new tests in `AlertEvaluatorTest`.

### Phase 6 — Automatic Background Market Updates

- WorkManager periodic worker (`MarketUpdateWorker`) updates all three
  providers every 15 minutes minimum with network constraint and exponential
  backoff.
- Manual refresh action via `MarketUpdateScheduler.refreshNow`.
- Foreground refresh throttled to once every 5 minutes (`refreshIfStale`),
  triggered from `MainActivity`.
- Duplicate work prevented with unique work names and `KEEP` policy.
- Cached Room prices are only overwritten on successful valid responses.
- Last successful update time stored in preferences.

### Phase 5 — Real Market Price API Integration

- Providers: `data/remote` with Retrofit for SarafaRate (Pakistan, PKR),
  GoldPrice.dev (international, USD) and ExchangeRate-API (USD/PKR).
- Parsing with BigDecimal-friendly string prices; unit conversions to grams.
- Room cache: `market_prices` and `market_price_snapshots` tables (DB v3,
  migration 2 to 3). Offline cached rates shown with stale indicator.
- Market selector switches Pakistan/International; cards show per gram, per
  tola, change, source, timestamp, stale/delayed state.
- Financial engine remains the single source for portfolio valuation.
- Attribution: SarafaRate and ExchangeRate-API require attribution.
- 6 new tests in `MarketPriceProvidersTest`.

## Next phases

1. Phase 6 — alerts, settings, charts and historical analysis.
2. Later — import/export.
