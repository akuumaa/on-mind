# ADR-02: Local Persistence & Offline-First Storage

- **Status:** Proposed (living draft — extended by each sub-issue of #15, finalized in #48)
- **Date:** 2027-01-01
- **Related Tickets:** `TS-02` (#15, #43, #35, #44, #45, #46, #47, #48), #8, #9
- **Related Requirements:** `F08`, `F09`, `NF01`, `NF04`, `NF08`, `NF10`
- **Builds on:** [ADR-01](ADR-01-modular-core-architecture.md) §2.4 (Database-per-Module)

---

## 1. Context & Problem Statement

OnMind is local-first: module configurations (enabled state, favorites, navigation order) and
user data must be stored on the device, survive app restarts and work without any network
connection. ADR-01 already decided *where* data lives (Core-owned configuration in `core.db`,
one isolated database per feature module, a scoped key-value store for lightweight state).
This ADR records *how* the persistence layer is implemented.

---

## 2. Decisions

### 2.1 Room 3 + SQLite as persistence technology (#8, #9)

We use **Room 3** (KMP) on top of **SQLite** with the **bundled SQLite driver** on Android.
Database definitions, entities, DAOs and repositories live in `commonMain`; only the database
builder (file location, driver) is platform-specific.

Data access follows the **repository pattern** (see wiki "Local Persistence"): domain models
and repository interfaces are independent of Room; Room repositories map entities to domain
models. Entities and DAOs never leave the data layer.

### 2.2 Core database in `:core:data`, created in the composition root (#43)

- `CoreDatabase` (`core.db`) lives in `:core:data`. It holds **Core-owned data only**; feature
  modules never add entities to it.
- There is **no global database singleton**. Android creates exactly one `AppContainer` per
  process in `OnMindApplication` and passes the `CoreDatabase` into it. Living in the
  `Application` (not the `Activity`) keeps a single instance across configuration changes.
- Room schemas are exported to `core/data/schemas/` and tracked in Git.
- Because `:core:api` exposes Compose types (`ImageVector`, `@Composable`), Compose/Skiko end up
  on the classpath of `:core:data`. The Compose Gradle plugin (plus `androidResources.enable`)
  is therefore applied to `:core:data` so wasm browser tests and Android device tests build.

### 2.3 Module configuration storage (#35)

- Table `module_configs` (`module_id` PK, `is_enabled`, `is_favorite`, `favorite_order`),
  implemented by `RoomModuleConfigRepository` against the existing `ModuleConfigRepository`
  contract from `:core:api`. `AppContainer` uses it whenever a `CoreDatabase` is present and
  falls back to the in-memory implementation otherwise (web until #46, unit tests).
- **Encapsulation (NF10):** entity, DAO and repository class are `internal` to `:core:data`.
  The only public entry point is `CoreDatabase.createModuleConfigRepository()`. Feature modules
  will depend on `:core:data` for the module database factory (#45); `internal` guarantees at
  compile time that they cannot read or write Core tables.
- **Tolerant mapping:** `ModuleConfig` rejects inconsistent favorite states in its constructor.
  A corrupted row (e.g. favorite without order) must not crash app startup, so the mapper drops
  the favorite flag instead; the registry re-sanitizes configurations on registration.
- **Consistency on write failures:** `DefaultModuleRegistry` snapshots its in-memory state
  before each change and restores it if persisting fails (`rollbackOnFailureLocked`). Public
  `StateFlow`s are only updated after a successful write, so the UI never shows unsaved state.
  `unregister` needs two writes (delete + favorite compaction); the delete runs first so that a
  failing second write only leaves a harmless gap in favorite orders.

### 2.4 Module key-value store (#44)

_TODO (#44): table design, scoping per module ID, storage size calculation; Room table in
`core.db` instead of DataStore (no web support)._

### 2.5 Per-module database factory (#45)

_TODO (#45): how feature modules create their isolated Room database without Android `Context`
in common code; lazy open, close on `onDisable()` (F09)._

### 2.6 Web persistence (#46)

_TODO (#46): Room web driver / OPFS vs. in-memory for the MVP._

### 2.7 No automatic network transmission (#47)

- **Backup disabled:** `android:allowBackup="false"` turns off Android Auto Backup to Google
  Drive. Because Android 12+ ignores `allowBackup` for device-to-device transfer,
  `android:dataExtractionRules` additionally excludes all data domains from cloud backup and
  device transfer (`res/xml/data_extraction_rules.xml`).
- **No network permission:** the merged manifest (app + all dependencies) declares no
  `INTERNET`, `ACCESS_NETWORK_STATE` or `ACCESS_WIFI_STATE` permission. The Gradle task
  `:androidApp:verify<Variant>NoNetworkPermission` enforces this on every `assemble`/`check`,
  so a dependency that silently adds network access breaks the build (incl. CI).
- **No telemetry:** no analytics, crash reporting or tracking SDKs are included (reviewed in
  `gradle/libs.versions.toml`, 2027-01).
- **Future exception:** features that need the network on explicit user action (module catalog,
  #20) must remove the permission from the check deliberately and extend this section.

---

## 3. Alternatives Considered & Trade-offs

| Decision | Chosen Approach | Alternative Considered | Trade-off |
| :--- | :--- | :--- | :--- |
| **Persistence technology** | Room 3 + SQLite | SQLDelight | Room requires KSP and annotation-based DAOs, **in exchange for** official Jetpack support, familiar API for the team and built-in schema export/migrations. |
| **Database lifetime** | One instance in `AppContainer`, created in `Application` | Global `DatabaseProvider` singleton | Slightly more wiring, **in exchange for** testability (inject test databases) and no hidden global state (ADR-01 §3). |
| **Visibility of Core tables** | `internal` entities/DAOs + public factory function | Public entities/DAOs | One extra factory function, **in exchange for** compile-time protection of Core tables from feature modules (NF10). |
| **Write-failure handling** | Snapshot + rollback in registry | Compute-persist-apply rewrite of every registry method | Rollback keeps the (tested) registry logic unchanged, **at the cost of** copying a small map per change. |
| **Network guard** | Build-time check of the merged manifest | Manual review only | A small custom Gradle task, **in exchange for** automatic detection when a dependency adds network access. |

---

## 4. Verification

| Test | Source Set | Verifies |
| :--- | :--- | :--- |
| `ModuleConfigMapperTest` | `:core:data` commonTest | Round trip entity ↔ domain, tolerant mapping of corrupted rows |
| `RoomModuleConfigRepositoryTest` | `:core:data` androidHostTest | Repository operations (fake DAO) |
| `CoreDatabasePersistenceTest` | `:core:data` androidDeviceTest | Configs survive closing/reopening the real `core.db` |
| `DefaultModuleRegistryTest` (failure cases) | `:shared` commonTest | Registry state unchanged when a write fails |
| `ModuleConfigRestartTest` | `:shared` androidDeviceTest | Enabled state, favorites and order restored by a fresh `AppContainer` after restart |
| `verifyDebugNoNetworkPermission` | `:androidApp` Gradle task | No network permission in the merged manifest (fails the build otherwise) |

_Final acceptance evidence (restart, disable/enable, isolation, offline) is added in #48._
