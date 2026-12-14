# Project Status

Last updated: Phase 1 — Home Dashboard UI.

## Phase 1 — Home Dashboard UI (done)

What is in the app:

- App header with the Gold & Silver Tracker brand mark and a refresh action.
- Portfolio overview card with current value, total investment, profit/loss,
  profit/loss percentage and the market currency.
- Market selector for **Pakistan Local Market** (PKR) and
  **International Market** (USD).
- Gold and silver rate cards, one per metal. Each card shows price per gram,
  price per tola, daily percentage change and the last updated time.
- Bottom navigation with five sections: Dashboard, Portfolio, Transactions,
  Alerts, Settings.
- The last four sections are placeholders for Phase 2. They say so on screen.
- Responsive layout: metal cards sit side by side from 600dp width and stack on
  phones. Content is capped at 880dp on large screens.
- Loading, unavailable and error states for rates and portfolio figures.

## Data and honesty rules

- No price API is connected.
- No price, change or portfolio figure is invented.
- Missing values show "Rate unavailable" or a dash (—), never a number.
- `NoPriceSourceRepository` and `NoHoldingsPortfolioRepository` return no data
  on purpose. A real source replaces them later.

## Architecture

MVVM, one way data flow:

```
Compose screen  ->  ViewModel  ->  StateFlow<DashboardUiState>
                        |
                        v
                 repository interfaces (no data yet)
```

- `ui/dashboard` holds the dashboard screen, ViewModel and UI state.
- `ui/components` holds reusable pieces: card, section header, value row, change
  badge, market selector, skeleton and placeholder screen.
- `ui/navigation` holds the destinations, bottom bar and navigation host.
- `ui/format` holds `PriceFormatter` (money, percent, timestamp, tola weight).
- `data/model` and `data/repository` hold models and repository contracts.
- `ui/theme` holds the colour scheme, typography and UI test tags.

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

- `PriceFormatterTest` — amounts, percentages, timestamps, tola weight.
- `DashboardUiStateTest` — currency per market, initial state.
- `DashboardViewModelTest` — unavailable, error and market change behaviour.

UI tests (Compose, need a device or emulator):

```bash
./gradlew :app:connectedDebugAndroidTest
```

- `DashboardScreenTest` — header, portfolio placeholders, unavailable rates,
  market selection, error and retry, loading.
- `AppNavigationTest` — five bottom bar items, navigation to Portfolio and back.

## Continuous integration

GitHub Actions runs on every push to `main` and every pull request to `main`:
builds the debug APK, runs unit tests and uploads the APK as an artifact.
See `.github/workflows/android-ci.yml`.

## Next phases

1. Phase 2 — Portfolio and Transactions: holdings, purchases, sales and real
   totals.
2. Phase 3 — Price source: live rates for both markets, with caching and error
   handling.
3. Phase 4 — Alerts and Settings, plus charts.
