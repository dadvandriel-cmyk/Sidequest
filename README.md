# Sidequest v0.1.1

Life has optional objectives. A private, offline Android app for finding fun things to do in real life.

## Infinite Quest update
- 26 curated procedural templates × 20 subjects × 8 approaches × 8 twists × 2 formats = **66,560 possible variations** (33,280 single quests and 33,280 chains). These are variations, not 66,560 completely unrelated concepts. The 120 original quests remain available.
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
- Native Kotlin/Jetpack Compose; JSON quest library and local SharedPreferences persistence. No network permission, account or API keys.

## Get an APK (GitHub Actions)
1. Open **Actions → Build Sidequest APK → Run workflow** (pushes to main/master also trigger it).
2. When the run succeeds, open it and download the **Sidequest-v0.1.1-APK** artifact. Extract its ZIP and install `app-debug.apk` on Android. Only allow installation from a source you trust.

## Build locally
Install JDK 17, Android SDK platform 35, build tools 35.0.0, and Gradle 8.9. Open the project in Android Studio or run `gradle :app:testDebugUnitTest :app:assembleDebug` from the root with ANDROID_HOME configured. APK: `app/build/outputs/apk/debug/app-debug.apk`.

## Local engine validation
The standalone Kotlin harness was compiled and run successfully in the authoring environment:

```
PASS: 66560 combinations; 3000 non-repeating draws; 1080 filter combinations; 1280 restricted quests exhausted and reused; preference weighting (726 vs 208); stable IDs and original fallback.
```

To reproduce with Kotlin/JDK installed:

```sh
kotlinc app/src/main/java/com/korv/sidequest/QuestEngine.kt app/src/main/java/com/korv/sidequest/ProceduralEngine.kt tools/EngineSmoke.kt -include-runtime -d engine-tests.jar
java -jar engine-tests.jar
```

The Android JUnit suite includes six additional procedural regression tests; these will run in the Android build workflow. Android persistence and device UI have not been tested here.

## Validation and limitations
The Android SDK and Gradle distribution are not installed in the authoring environment, and network access is unavailable, so no APK or native UI/device test is included. The GitHub workflow is configured to run unit tests and assemble a debug APK. There is no Gradle wrapper JAR; CI installs Gradle directly. All shipped quests are free; paid filtering applies to custom quests. Most activities are 5–15 minutes. Persistence is intentionally simple for this release rather than Room/DataStore.
