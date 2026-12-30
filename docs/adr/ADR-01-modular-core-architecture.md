# ADR-01: Modular Core Architecture, Module Interfaces & Data Isolation

- **Status:** Accepted
- **Date:** 2026-12-27
- **Related Tickets:** `TS-01` (#14, #28, #29, #30, #31, #32, #33), `TS-02`, `TS-03`, `US-01`–`US-09`
- **Related Requirements:** `NF05`, `NF10`, `F01`, `F02`, `F03`, `F08`, `F09`, `F10`, `NF01`, `NF04`, `NF07`, `NF09`

---

## 1. Context & Problem Statement

OnMind is a local-first, Kotlin Multiplatform (Android + Web) productivity application built with Compose Multiplatform and Room 3. Users organize their day using core modules (Tasks, Notes, Habits, Calendar) and optional add-on modules (e.g., virtual companion *Kiri*, *Pomodoro* via catalog).

To satisfy the core architectural requirements:
- **NF05:** New modules must be integrable without modifying existing modules.
- **NF10:** Add-on modules may only access Core capabilities through defined interfaces; no module may access internal classes or database tables of another module.
- **F09:** Disabling a module must hide it from the UI while preserving all locally stored user data.
- **F10 / US-04:** The runtime architecture must support dynamic registration of catalog-installed add-on modules while remaining Kotlin Multiplatform compatible and Google Play Store compliant.

We needed a concrete architecture that enforces module boundaries at compile time, enables 5 developers to work in parallel without merge conflicts, stays lightweight on mid-range Android devices (`NF07`), and works across Android, JS, and WasmJS targets.

---

## 2. Architectural Decisions

### 2.1 Gradle Multi-Module Layout & Convention Plugins

We adopt a **Microkernel (Plugin) Architecture** enforced via a **Gradle Multi-Module KMP layout**:

```text
on-mind/
├── build-logic/           # Composite build with shared Gradle convention plugins
│   └── convention/        # onmind.kmp.library, onmind.kmp.compose, onmind.kmp.room
├── androidApp/            # Android application entry point (MainActivity)
├── webApp/                # Web application entry point (JS / WasmJS)
├── core/
│   ├── api/               # Pure public contracts (NO Room, NO Material3, NO Android Context)
│   ├── ui/                # Shared Design System & reusable Compose components (TS-03)
│   └── data/              # Core persistence & platform storage/Room builders (TS-02)
├── feature/
│   ├── sample/            # Minimal verification module proving TS-01 boundaries
│   ├── tasks/             # Core module: Tasks & Subtasks (US-05)
│   ├── notes/             # Core module: Notes (US-06)
│   ├── habits/            # Core module: Habits (US-07)
│   ├── calendar/          # Core module: Calendar (US-08)
│   └── kiri/              # Add-on module: Virtual Companion (US-09)
└── shared/                # App Shell & Composition Root (AppContainer, ModuleRegistry, Navigation)
```

To eliminate repetitive KMP/Compose/Room Gradle boilerplate across feature modules, `build-logic/convention` provides three composable convention plugins:
- `id("onmind.kmp.library")` — configures Android, JS, and WasmJS targets, auto-derives the Android `namespace` from the Gradle path (e.g., `:feature:sample` -> `com.onmind.app.feature.sample`), configures Karma headless tests (Chrome with automatic Firefox fallback), and adds `kotlin-test`.
- `id("onmind.kmp.compose")` — extends `onmind.kmp.library` with Compose Multiplatform, Compose Compiler, Android resources, Material 3, and Lifecycle ViewModel dependencies.
- `id("onmind.kmp.room")` — extends `onmind.kmp.library` with KSP, Room 3 (`android`/`js`/`wasmJs`), `androidx-sqlite-bundled` on Android, and per-module `schemas/` export.

---

### 2.2 Dependency & Visibility Rules (Compile-Time Encapsulation)

```mermaid
flowchart TD
    androidApp[":androidApp"] --> shared[":shared (App Shell / Composition Root)"]
    webApp[":webApp"] --> shared

    shared --> coreApi[":core:api (Contracts)"]
    shared --> coreUi[":core:ui (Design System)"]
    shared --> coreData[":core:data (Core Persistence)"]
    shared --> fSample[":feature:sample"]
    shared --> fCore[":feature:tasks / notes / habits / calendar"]
    shared --> fAddon[":feature:kiri / add-ons"]

    coreData --> coreApi
    fSample --> coreApi
    fCore --> coreApi
    fCore --> coreUi
    fAddon --> coreApi
    fAddon --> coreUi
```

**Strict rules enforced by Gradle and Kotlin's `internal` visibility modifier:**
1. **No cross-feature dependencies:** `:feature:*` modules depend **only** on `:core:api` and `:core:ui` (plus `:core:data` database factory helpers if using Room). Feature modules **never** depend on each other or on `:shared`.
2. **Single public entry point per feature:** Every `:feature:*` Gradle module exposes **only** its single `OnMindModule` implementation class (e.g., `SampleModule`) as `public`. All Entities, DAOs, Repositories, ViewModels, state holders, and internal Composables MUST be marked `internal`.
3. **Composition Root in `:shared`:** `AppContainer` is the only place that knows concrete feature module classes and wires them into `ModuleRegistry`. Adding a new bundled module requires creating `:feature:<name>` and adding one line in `AppContainer.defaultModules()`, without touching any existing feature module (`NF05`).

---

### 2.3 Core API, `CoreServices`, `CoreEventBus` & `ModuleRegistry`

All contracts live in `:core:api` (`com.onmind.app.core.api`) and remain free of Room and platform-specific types (such as Android `Context`):

- **`ModuleDescriptor` & `ModuleCategory` (`CORE`, `ADD_ON`):**
  Immutable static metadata (`id`, `name`, `shortDescription`, `detailsDescription`, `version`, `icon`, `accentColorHex`, `category`, `canBeDisabled`, `defaultEnabled`, `requiredModuleIds`). Enforces invariants at construction time (filesystem-safe IDs, no self-dependencies, non-disableable modules must be enabled by default).
- **`OnMindModule` (`ModuleContract`):**
  Standardized interface implemented by every core and add-on module:
  - `descriptor: ModuleDescriptor`
  - `@Composable fun Content(core: CoreServices)` — main screen entry point (Compose Slot API).
  - `val dashboardWidget: (@Composable (core: CoreServices, onOpenModule: () -> Unit) -> Unit)?` — optional compact card for the "Übersicht" dashboard so the home screen stays decoupled from specific features.
  - Lifecycle hooks called by `ModuleRegistry`: `onRegister(core)`, `onEnable(core)`, `onDisable()` (**MUST NOT delete user data** per `F09`), and `onUninstall()` (optional cleanup for catalog add-ons in `US-04`).
  - `getStorageUsageBytes(core)` — defaults to `core.storage.storageSizeBytes(descriptor.id)`.
- **`CoreServices` (Facade) & `CoreEventBus` (Pub/Sub — `NF10`):**
  - Modules receive `CoreServices` exposing `eventBus: CoreEventBus` and `storage: ModuleStorageProvider`.
  - `CoreEvent` is a `sealed interface` with initial MVP events (`TaskCompleted`, `HabitLogged`, `NoteCreated`, `EventCreated`), enabling compile-time exhaustive `when` handling.
  - `DefaultCoreEventBus` uses `MutableSharedFlow<CoreEvent>(replay = 0, extraBufferCapacity = 64, onBufferOverflow = BufferOverflow.DROP_OLDEST)` so publishing never suspends or blocks UI callers when zero subscribers (e.g., Kiri disabled) or slow subscribers exist, and re-enabling a module never replays stale historical events.
- **`ModuleConfig` & `ModuleRegistry`:**
  - **Ownership split:** Core owns `ModuleConfig` (`moduleId`, `isEnabled`, `isFavorite`, `favoriteOrder`) in `core.db` via `ModuleConfigRepository`, so the App Shell restores navigation at startup without opening disabled modules' databases. Each module owns its own *User Data* and *Module Preferences / Internal State*.
  - `DefaultModuleRegistry` synchronizes state transitions via a KMP `Mutex`, invokes lifecycle callbacks *outside* the lock to prevent re-entrancy deadlocks, enforces `MAX_FAVORITE_SLOTS = 3` and `requiredModuleIds`, automatically unpins & compacts favorite slots when a favorited module is disabled, and exposes atomic reactive `StateFlow`s (`allModules`, `enabledModules`, `favoriteModules`, `moreModules`).
  - `InMemoryModuleConfigRepository` and `InMemoryModuleStorageProvider` act as immediate fallbacks until `TS-02` plugs in the Room/platform implementations from `:core:data`.

---

### 2.4 Database-per-Module Persistence Strategy

We adopt an **encapsulated Database-per-Module** strategy (Bounded Context / Database-per-Service) combined with a scoped key-value store:

1. **Relational feature modules** (Tasks, Notes, Habits, Calendar) each apply `id("onmind.kmp.room")` and own their own `internal` Room 3 `@Database`, Entities, DAOs, and schema history, using the isolated path returned by `ModuleStorageProvider.databasePathFor(moduleId)` (default filename `onmind_module_<moduleId>.db`).
2. **Lazy open & close on disable:** Module databases are opened lazily on first access rather than at cold start. When `onDisable()` is invoked, open DB connections are closed to release RAM immediately while leaving the `.db` file intact on disk (`F09`).
3. **Lightweight state & add-ons:** Module-internal preferences and simple add-ons (e.g., Kiri's stats or Pomodoro presets) do not need a dedicated Room database and instead use `core.storage.keyValueStore(moduleId)` (`ModuleKeyValueStore`).

**RAM & Performance Rationale (`NF07`):**
- On Android with `BundledSQLiteDriver`, SQLite allocates its page cache on demand (small personal datasets typically stay around a few hundred KB per open DB). For 5–6 active modules, total SQLite overhead is roughly ~2–5 MB compared to a single shared DB—negligible on modern mid-range devices (4–8 GB RAM).
- Cold startup improves (only `core.db` opens on launch), SQLite single-writer lock contention between modules is eliminated, per-module storage size calculation (`0,4 MB Daten`) is direct, and future per-module client-side encryption/sync (`NF09`) is cleanly supported.

---

### 2.5 Dynamic Registration & Play-Store-Safe Catalog Readiness (`US-04`)

`ModuleRegistry.register(module)` and `ModuleRegistry.unregister(moduleId)` accept **any** `OnMindModule` at runtime and do not care how the instance was created.

- **Why dynamic bytecode loading is excluded:** Downloading executable `.dex`/`.jar`/`.so` binaries from an external server violates Google Play's *Device and Network Abuse* policy and is incompatible with KMP Web targets. Android Play Feature Delivery is Android-only and also incompatible with Web.
- **Play-Store-compliant, KMP-compatible catalog patterns supported by `ModuleRegistry`:**
  1. **Catalog-Activated Compiled Modules (MVP primary path):** First-party add-on modules live in isolated `:feature:*` modules unregistered by default; downloading a catalog manifest + presets/assets package from a static endpoint verifies the package locally and registers the module via `ModuleRegistry.register(...)`.
  2. **Declarative / Data-Driven Modules (extensible path):** A generic native Compose engine instantiates a `DeclarativeModule(manifest, assets) : OnMindModule` purely from downloaded JSON/assets—100% Play Store compliant, KMP-compatible, and requiring zero changes to `ModuleRegistry`.

---

## 3. Alternatives Considered & Trade-offs

| Decision | Chosen Approach | Alternative Considered | Trade-off |
| :--- | :--- | :--- | :--- |
| **Module isolation** | Gradle Multi-Module + Kotlin `internal` | Single `:shared` module with packages | Slightly more Gradle setup & sync time, **in exchange for** compiler-enforced boundaries (`NF10`), incremental build caching, and cleaner 5-dev parallel work. |
| **Local database** | Database-per-module (lazy) + scoped KV store | Single shared `OnMindDatabase` | No cross-module SQL `JOIN`s and repeated Room/KSP plugin (mitigated by `onmind.kmp.room`), **in exchange for** true table isolation, zero schema merge conflicts, `NF05` compliance, and trivial per-module storage metrics. |
| **KMP platform APIs** | Interface + Platform Injection (`ModuleStorageProvider`, `ModuleConfigRepository`) | Global `expect`/`actual` singletons | Slightly more constructor wiring in `AppContainer`, **in exchange for** full unit testability with in-memory fakes in `commonTest` and no global Android `Context` hacks. Reserve `expect`/`actual` for library hooks like Room's `OnMindDatabaseConstructor`. |
| **Dependency wiring** | Manual Composition Root (`AppContainer`) | DI framework (Koin / Hilt) | Manual wiring requires adding 1 line per new module in `AppContainer`, **in exchange for** zero extra framework learning curve, full KMP compatibility, and explicit dependency graphs. |

---

## 4. Verification & Acceptance Evidence (`TS-01`)

- **Standalone Sample Module (`:feature:sample`):** Implemented `SampleModule` depending *only* on `:core:api` and Compose, registered in `AppContainer` without modifying any other feature module (`NF05`).
- **Compile-Time Boundary Proof:** Verified that referencing `com.onmind.app.feature.sample.internal.SampleStateStore` from `:shared` fails compilation with Kotlin compiler error `INVISIBLE_REFERENCE`.
- **Automated Multiplatform Test Suite:** All unit and integration tests for `:core:api`, `:feature:sample`, and `:shared` (contracts, `DefaultCoreEventBus`, `DefaultModuleRegistry`, `InMemoryModuleConfigRepository`, `InMemoryModuleStorageProvider`, and `AppContainer` E2E lifecycle/restart flows) pass across **Android Host (`testAndroidHostTest`)**, **WasmJS (`wasmJsTest`)**, and **JS (`jsTest`)**, alongside `:androidApp:assembleDebug` and `:webApp` compilation.
