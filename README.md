# Sidequest v0.2.1

## v0.2.1 — Adventure Director & Android polish
- Offline Adventure Director with environment, time, company, activity and supplies context, producing up to three distinct compatible missions. No AI or API costs. Uses existing curated procedural generators.
- Four three-stage campaigns (two decisions, four endings each) with persistent branch-choice state, old quest ID compatibility and optional exit. Branches are previewed before acceptance.
- Nearby place recommendations rank by preferred environment and map access/free tags, interleave categories, offer a strict explicitly-free filter and pagination. No claims of verified cost, hours, or proximity.
- Central design tokens used in existing main palette, core panels and new feature cards. Existing custom designs remain.
- Individual journal photo export and separate ZIP backup/restore. Restore validates names, entry counts, byte limits and image dimensions, re-encodes metadata-free JPEGs, and appends without overwriting existing photos. 50-photo total limit.
- Widgets include open/resume and explore controls; Quick Quest can shuffle an indoor preview in place. No automatic acceptance, completion, location query or progress mutation.
- Added five JVM regression tests plus Compose UI tests, and an independent emulator workflow running Android instrumentation tests on push/PR. The APK build is separate from emulator execution.
- v0.2.0 build passed. v0.2.1 build, emulator run and physical-device behavior require verification. Existing signing configuration is unchanged.



## v0.2.0 — Android integration
- Three launcher widgets: Quick Quest, Active Adventure, Player Profile. They render a minimal aggregate snapshot of saved progress, without quest names or location data. Widgets and Quick Settings launch the app; the quick action generates an indoor quest without automatically accepting it or replacing an active adventure.
- Quick Settings tile (API 26+, PendingIntent launch on API 34+), static launcher shortcuts, and two launcher icon aliases (Explorer unlocked by fieldkit). Launcher-specific behavior requires device testing.
- Optional low-priority active quest notification with Android 13+ runtime permission and secret lock-screen visibility. No reminders, service tracking or background location.
- Private Discovery Journal with system camera preview and system Photo Picker, re-encoded JPEGs (max 1600px, stripped EXIF metadata), 50-photo limit, six thumbnails per page and confirmed deletion. No gallery or camera permission. Journal images are separate from progress JSON backups; uninstall removes local copies.
- Android Sharesheet for built-in quests and aggregate profile recap, calendar insertion draft (user confirms; no calendar permission), haptic toggle, optional short quest sounds, Material You palette for Material controls on Android 12+ (custom cards retain Sidequest styling).
- Existing local export/import remains in Profile. Bug fixes: location context retained on category/clear filters and when opening saved missions, photo bounds validation, interrupted generation resumes after backup export or failed import, native entry points preserve active quest.
- Three JVM native integration tests cover action allowlist, aggregate widget snapshot and share text. v0.1.9 CI passed. v0.2.0 build and device validation pending; signing credentials still require private setup.
- Manual device checks: add/remove each widget, quick tile from locked/unlocked state, launcher shortcut/icon switch, rotation, notification permission denied/granted/revoked, quest completion notification cancellation, camera/picker cancellation, image import/deletion, system theme, share/calendar chooser, backup and reinstall. No account or full-gallery permission.



## v0.1.9 — Nearby Adventures
- Optional nearby place discovery from Explore using Android foreground approximate location permission only; no precise or background location permission.
- Explicit Find places action sends a rounded 0.1-degree area and normal network connection metadata to the Private.coffee Overpass API. No account or API key. Results are memory-only and cleared when leaving the feature/backgrounding the activity; searches are rate limited within the screen.
- Named parks, gardens, public sports areas, libraries, museums and galleries from OpenStreetMap. Excludes explicitly restricted or fee-tagged entries; access, opening hours, suitability, costs and distance remain unverified. No navigation or real-time event listings.
- Generate a generic activity for a selected venue category. Stable nearby1 quest IDs persist like existing quests, but the selected venue name and coordinates are not stored in history or backups.
- Original offline modes, profile and saved data remain available without permission or internet.
- Map data © OpenStreetMap contributors (ODbL): https://www.openstreetmap.org/copyright. Provider: https://overpass.private.coffee/api/interpreter. Public service availability is not guaranteed. Verify provider terms before wider distribution.
- Three new JVM tests for area rounding, filtering and stable activity IDs. v0.1.8 build passed; v0.1.9 CI and physical device/network verification pending.



## v0.1.8 — Real World Adventures
- Real-world expedition generator (gen3): 37 activity families, including 31 outdoor and 6 indoor alternatives, 12,728 objective combinations. Outdoor choices favor actual observation, scavenger hunts, colors, shapes, scenery photography, public landmarks and willing-friend co-op. Three-stage expeditions use distinct targets; time and supply filters apply to the entire expedition.
- Play screen has Outside / Inside / Either context controls. Outdoor missions are optional and only for familiar, permitted locations in safe conditions. No GPS, maps, location permission, route directions, stranger interaction, collecting public objects or photographing identifying details.
- New quests support persistent objective checklists, saved in the SQLite profile and private backup. Check all objectives to complete an expedition, or skip freely. Existing quest IDs, favorites, mode history and unlocks remain compatible.
- Party Mode supports outdoor co-op when selected explicitly; defaults to indoors. Three new explorer collectibles increase the collection to 21.
- Six new JVM expedition tests; JSON codec tests moved to Android instrumentation to avoid the Maven dependency that failed with HTTP 429 in v0.1.7. Android tests compile in CI, but must be run on an emulator/device.
- v0.1.7 CI failed dependency resolution; v0.1.8 CI/device verification pending. Stable signing remains optional and requires private configuration.


## v0.1.7 — Engineering & Reliability
- Local SQLite database with transactional state, incremental history and seen-ID storage. Legacy SharedPreferences migrate once; the original save remains untouched. Invalid individual legacy records are skipped and reported. Unreadable root data is not silently reset.
- Lifecycle-aware ViewModel, asynchronous initialization, background quest generation, serialized IO writes and visible retry states. Quest generation results are invalidated on mode/filter changes. History and saved quests render via LazyColumn.
- Profile backup export/import using Android's system document picker. Imports validate version and record structure and replace current progress only after confirmation and successful transaction. JSON backups contain private activity data and should be kept private.
- Mode-specific filter constraints are visible instead of silently selectable. No accounts, network permission, cloud features or changes to stable gen1/gen2 quest IDs.
- Added seven JVM codec regression tests and two Android database instrumentation tests. CI compiles Android tests; execution requires an emulator/device. v0.1.6 CI passed; v0.1.7 CI failed resolving the JSON test dependency (HTTP 429); v0.1.8 moves those tests to Android instrumentation.
- SQLiteOpenHelper was chosen for this release rather than Room to minimize dependency and migration risk.

### Stable APK signing
CI supports an optional persistent signing key via four GitHub Actions repository secrets: SIDEQUEST_KEYSTORE_B64, SIDEQUEST_STORE_PASSWORD, SIDEQUEST_KEY_ALIAS, SIDEQUEST_KEY_PASSWORD. A base64-encoded keystore must be kept in the secret store, never committed to source. Keep a private offline copy of the keystore and credentials. The key must remain the same for every subsequent APK update. Do not share credentials in chat.
If these secrets are not configured, CI builds with its default debug key and emits a warning. A new signing key cannot upgrade an APK signed by a different key. Do not uninstall a previous installation if it contains valuable unexported progress; the original signing key is necessary for an in-place migration. Once this version is installed, export a private backup before any reinstall.


## v0.1.6 — Infinite Remix & Player Profile
- 36 additional activity families; new gen2 content has 15,552 single variations and 20,901,888 compatible two-part chains. Combined with the original 66,560 gen1 variations, the catalog has 20,984,000 procedural variations plus 132 handcrafted quests. These are finite combinations, not 20 million distinct base activity concepts.
- Novelty-aware candidate sampling weighs mood, ratings, recent categories, activity families and repeated subjects. Exact seen IDs remain persistent. If compatible fresh options are exhausted, the original generator or older variants can be reused. No random ID inflation.
- Two-part remixes pair distinct families with matching category, supplies, environment, energy and company; time filters apply to the sum of both activities.
- Player Profile replaces the Stats navigation destination. Overview, Collection and Stats sections contain level, XP, unlocked cosmetics, favorites, discoveries, and the previous analytics dashboard.
- 18 deterministic collectibles with equipable icons/titles, unlocked from ordinary completed quest history, category variety, game modes and adventure completion. No purchases, loot boxes, streaks or daily targets.
- Existing history, XP, favorites, gen1 IDs and custom quests remain compatible. Older history can earn general unlocks; mode-specific achievements require records from v0.1.6 onward because old records did not store their mode.
- Added eight regression tests covering generator counts, constraints, stable IDs, novelty and collectibles. v0.1.5 CI succeeded; v0.1.6 CI passed; device testing was not performed.


## v0.1.5 — Game Modes
- Play mode picker: Classic plus six new modes. Switch when no quest is active.
- Quick Play: one-to-five-minute single quests, with six new micro quests.
- Chaos Roulette: animated wheel selects an eligible category; reroll returns to the wheel.
- Mystery Mode: reveals the objective only when requested. Review it before accepting; skip or reroll freely.
- Adventure: three chapters with category choices between completions. Choices determine the next quest category, not a fully authored storyline. Skipping does not advance chapters.
- Party: local, opt-in multiplayer activities with six new handcrafted party quests and existing social templates. No matchmaking or network.
- Lazy: indoor-compatible, low-energy, solo, single quests. Mode constraints take precedence over conflicting ordinary filters.
- The selected mode, mystery reveal state, and adventure chapter/choice are persisted locally. Switching modes resets ordinary filters and unfinished adventure progress, without deleting completed history, XP, or favorites.
- 66,560 procedural variations plus 132 handcrafted quests. Added six mode regression tests. v0.1.4 Android CI passed; v0.1.5 CI passed; device testing was not performed.


## v0.1.4 — Stats dashboard
- 7-day, 30-day and all-time ranges; completed, XP earned, unique completed quests and active-day totals.
- Stacked activity bars (complete/skip), cumulative XP area/line graph, outcome donut, category comparison bars and weekday/six-hour activity heatmap.
- Most replayed quests and separate lifetime discovery/saved totals.
- Existing history is the sole data source; no new tracking or permissions, no streaks or goals. Recorded timestamps indicate decisions, not actual duration. All-time charts use at most eight date buckets and 30-day charts use five-day buckets.
- Added deterministic tests for empty history, local date boundaries, aggregation, skipped outcomes and all-time bucketing.
- v0.1.3 CI succeeded; v0.1.4 Android CI passed; device testing was not performed.

## v0.1.3 — Visual overhaul
- A more expressive, illustrated quest card using native Compose drawing, with compact metadata, category icons and a dedicated reroll button.
- Two-column category browsing, animated press states, redesigned navigation and a segmented library with empty states.
- New filter bottom sheet with scrollable controls and a persistent Apply button.
- More consistent purple/charcoal color tokens, spacing, typography and corner radii.
- No changes to the quest engine, saved data format or quest library. Existing progress remains compatible when installed with the same signing key.
- v0.1.2 CI unit tests and APK compilation succeeded. v0.1.3 Android CI passed; device checks were not performed.

Life has optional objectives. A private, offline Android app for finding fun things to do in real life.

## v0.1.2 — Boredom Update
- Sidequest is for entertainment, not self-improvement. Mini Games replaces the old growth category with 20 handcrafted games and four procedural templates (10,240 variations).
- Simplified home screen, horizontal category chips, compact filter controls and quest-focused cards. XP and levels are optional game-like stats, not goals or streaks.
- Added animated tab transitions, quest reveals, category selection, favorite changes, XP updates, level bars, spring button presses and completion feedback. No constantly running decorative animations.
- Existing XP, history and custom quests are retained by the local data migration. Legacy growth history and custom quests are labeled Random; obsolete built-in/generated favorites and active/displayed IDs are retired rather than silently reused for different activities.
- The v0.1.2 Android CI build passed; device UI testing was not performed.

## Infinite Quest engine
- 26 curated procedural templates × 20 subjects × 8 approaches × 8 twists × 2 formats = **66,560 possible variations** (33,280 single quests and 33,280 chains). These are variations, not 66,560 completely unrelated concepts. 120 handcrafted quests are available, including 20 new mini games replacing the original growth quests.
- Generates locally on demand, with stable versioned IDs, no AI service, no network permission and no giant pre-generated library.
- Remembers seen IDs across restarts. When the current filter pool is exhausted, older quests may appear again; the latest 50 are avoided where possible. Manually opening a favorite or custom quest can intentionally repeat it.
- Mood and More/Less like this controls adjust weighted selection; ratings are stored locally. Supplies and quest-format filters are hard constraints; mood is a preference. Selecting specific supplies excludes original/custom quests because those have no supply metadata. No exact location is collected.
- Three-step chains are completed as one quest. The original black/purple/charcoal design, XP, custom quests, history and favorites remain. Existing progress uses the same storage and application ID; Android upgrade installation requires the same signing key.
- Preferences reset with progress. Future changes to existing template ordering must keep the gen1 ID mapping stable or introduce a new version namespace.

## Included
- 120 handcrafted quests across six categories, plus procedural variations, with rerolls and persistent duplicate avoidance.
- Location, time, energy, solo/social and free-only filters; Chaos mode clears filters.
- Accept, complete or skip quests; persistent XP, levels and titles.
- History, favorites, custom quests, and a progress reset that preserves custom quests.
- Black, charcoal and purple UI, animated quest transitions, haptics, and custom launcher icon.
- Native Kotlin/Jetpack Compose; JSON quest library and local SQLite persistence (legacy SharedPreferences migrated). No network permission, account or API keys.

## Get an APK (GitHub Actions)
1. Open **Actions → Build Sidequest APK → Run workflow** (pushes to main/master also trigger it).
2. When the run succeeds, open it and download the **Sidequest-v0.1.8-APK** artifact. Extract its ZIP and install `app-debug.apk` on Android. Only allow installation from a source you trust.

## Build locally
Install JDK 17, Android SDK platform 35, build tools 35.0.0, and Gradle 8.9. Open the project in Android Studio or run `gradle :app:testDebugUnitTest :app:assembleDebug` from the root with ANDROID_HOME configured. APK: `app/build/outputs/apk/debug/app-debug.apk`.

## Local engine validation
The v0.1.1 standalone Kotlin harness previously produced the following baseline; v0.1.2 adds a regression test for Mini Games and retired IDs:

```
PASS: 66560 combinations; 3000 non-repeating draws; 1080 filter combinations; 1280 restricted quests exhausted and reused; preference weighting (726 vs 208); stable IDs and original fallback.
```

To reproduce with Kotlin/JDK installed:

```sh
kotlinc app/src/main/java/com/korv/sidequest/QuestEngine.kt app/src/main/java/com/korv/sidequest/ProceduralEngine.kt tools/EngineSmoke.kt -include-runtime -d engine-tests.jar
java -jar engine-tests.jar
```

The Android JUnit suite includes seven procedural regression tests; these will run in the Android build workflow. Android persistence and device UI have not been tested here.

## Validation and limitations
The Android SDK and Gradle distribution are not installed in the authoring environment, and network access is unavailable, so no APK or native UI/device test is included. The GitHub workflow is configured to run unit tests and assemble a debug APK. There is no Gradle wrapper JAR; CI installs Gradle directly. All shipped quests are free; paid filtering applies to custom quests. Most activities are 5–15 minutes. Persistence is intentionally simple for this release rather than Room/DataStore.
