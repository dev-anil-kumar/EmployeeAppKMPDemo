# Simple Employee Management App

Kotlin Multiplatform + Compose Multiplatform app for managing employee profiles, running on **Android** and **iOS** from a single shared module.

## What's implemented

### Core
- **Employee form** — reusable for create / edit; real-time field validation, submit disabled until valid; Material 3 `DatePickerDialog` for joining date (future dates blocked); enum-driven Department / Skills / Gender / Employment Type pickers.
- **Profile image** — 80 dp circular avatar; bottom sheet with **Camera** + **Gallery** sources; modern permissionless flow (Android Photo Picker / iOS `PHPicker`); stored as local file paths.
- **Resume upload** — PDF / DOC / DOCX, 5 MB cap enforced via snackbar at pick time; badge auto-derives from MIME / extension.
- **Employee list** — searchable (name + email + department), filterable (department / status / employment type, AND-logic), sortable (name / joining date / salary asc + desc), long-press context menu (View / Edit / Delete + confirmation), undo via snackbar.
- **Reactive pipeline** — `combine(employees, debounced query, filters, sort, top-N count)` → projection; pagination layered on top so page nav doesn't recompute search/filter/sort.

### Data
- **SQLDelight** with a single `employees` table, `UNIQUE` indexes on `email` + `normalized_phone`, auto-generated id, `created_at` / `updated_at` timestamps.
- All DB ops on `Dispatchers.IO`, every read-then-write path wrapped in `transactionWithResult`.

### Mandatory DSA
- **`DuplicateEmployeeIndex`** — `HashMap<String, Long>` for O(1) email / phone duplicate lookup, ignores current employee in edit mode.
- **`TopEarnersHeap`** — fixed-size min-heap; O(m log n) for top-N by salary instead of full O(m log m) sort.

Both have KDoc with time / space complexity.

### Bonus features
| Bonus | Status |
|---|---|
| Unit tests (≥ 15) | ✅ **22 tests** (algorithms 9 + validation 13) |
| Koin DI across common / android / iOS | ✅ |
| Pagination (20 / page) | ✅ Prev / Next bar |
| Animations | ✅ `AnimatedContent` slide between routes, `AnimatedVisibility` on list items, fade for detail loading |

## Architecture

**MVI + Clean Architecture** in `:shared` (`commonMain`):

```
domain/
  algorithms/   ← DSA (DuplicateEmployeeIndex, TopEarnersHeap)
  model/        ← Employee, EmployeeDraft, filters, enums
  repository/   ← EmployeeRepository interface
  useCase/      ← BuildEmployeeListUseCase (search → filter → sort → top-N → summary)
  validation/   ← EmployeeFormValidator
data/
  local/        ← SQLDelight data source + DatabaseDriverFactory (expect/actual)
  repository/   ← EmployeeRepositoryImpl
presentation/
  list / form / detail   ← <Screen>{Contract, ViewModel, Screen}.kt — Root collects state, Screen is pure UI
  theme / components     ← shared Composables
platform/
  EmployeeMediaPicker (expect/actual: Android Activity-bound, iOS Swift bridge)
di/   ← Koin modules (commonMain + per-platform actuals)
```

Each screen owns a single `MutableStateFlow<State>` and a `Channel<Event>`; the public surface is `state: StateFlow` + `fun onAction(action)` + `eventFlow`.

## Run it

```bash
# Android
./gradlew :app:installDebug         # build + install on a running emulator/device

# iOS
open iosApp/iosApp.xcodeproj        # build & run the iosApp target in Xcode (simulator or device)

# Tests
./gradlew :shared:iosSimulatorArm64Test     # 22 tests across algorithms / validation
```

Min versions: **Android 7 (API 24)**, **iOS 13** (simulator arm64), Kotlin **2.2.10**, Compose Multiplatform **1.10.3**.
