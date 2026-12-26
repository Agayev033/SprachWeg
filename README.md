# SprachWeg

**SprachWeg** is an offline-first native Android German learning application covering **CEFR A0 to C2** with **English (`EN`)**, **Azerbaijani (`AZ`)**, **Turkish (`TR`)**, and **German (`DE`)** support. Built with Kotlin, Jetpack Compose, Material 3, Room, DataStore, Firebase AI Logic, and an optional native **`llama.cpp` JNI runtime** for on-device `.gguf` inference.

---

## Features

- **Structured Curriculum (A0–C2):** Stage 0 German alphabet (`A–Z`, `Ä`, `Ö`, `Ü`, `ß`) with audio phonetic hints, deep A0–A2 units, and compact B1–C2 starter lessons.
- **Multi-Step Lesson Player:** Objectives & intro → Vocabulary & audio → Grammar insight → Listening & rhythm → Fill-in practice → Speaking prompt → Assessment quiz → Summary & revision.
- **Multilingual UI & Course Support:** Switch between `EN`, `AZ`, `TR`, and `DE` anytime. Selecting `EN`, `AZ`, or `TR` as your interface language automatically syncs your course explanation/translation language (and you can still override it independently in **Profile → Settings**).
- **SM-2 Spaced-Repetition Flashcards & Anki Support:** Offline flashcard scheduler supporting `DE → Support`, `Reverse` (localized to your selected support language), `Articles (der/die/das)`, and `Verbs`, plus **Anki import** (`.txt`, `.tsv`, `.csv`, and legacy `.apkg`) and **Anki TSV export**.
- **Pronunciation Studio:** German Text-to-Speech (`de-DE`, `de-AT`, `de-CH`) with adjustable speed plus Android `SpeechRecognizer` feedback targeting umlauts and key German sounds.
- **AI German Tutor (Multi-Backend & 8 Roleplay Scenarios):**
  - Dedicated per-scenario chat threads with German opening lines, starter chips, conversation history, and explicit scenario framing across all backends (including local GGUF).
  - **Built-in Gemini** via Firebase AI Logic (with App Check, automatic model failover).
  - **Local GGUF Models** (12 curated public Hugging Face models from `271 MB` SmolLM2-360M up to `5.58 GB` EuroLLM-9B, plus local `.gguf` import) via optional native `llama.cpp` JNI bridge (`libsprachweg_llama.so`).
  - **Optional Custom API Keys** encrypted at rest with Android Keystore (`AES-256-GCM`).
  - **Deterministic Offline Rule Tutor** with distinct scenario-aware replies requiring no network or model weights.
- **DW Learn German Hub:** Curated links to official Deutsche Welle resources (including *Nicos Weg*, *Deutschtrainer*, *Harry*, *Top-Thema*, and *News*). Streaming videos open on `learngerman.dw.com` to respect DW copyright & DRM.
- **Official Goethe & DW Materials:** Lists practice PDFs and listening videos from `goethe.de` and episodes from DW podcast feeds. Files download from the publishers to the device and open in the app. The repository contains links only, never the materials. Interactive courses such as *Nicos Weg* are not included.
- **Book Finder:** Searches Project Gutenberg, Internet Archive, Open Library, German Wikisource, Klexikon, MiniKlexikon, Wikivoyage and Wikibooks. Licences vary by source and item.
- **In-App Updates:** Checks the latest GitHub release at startup, downloads its APK and hands it to the Android installer.
- **Writing Center, Goethe Exam Prep & Vocabulary Vault:** Original CEFR-style simulations (Goethe/TELC/ÖSD-inspired) with downloadable offline A1–C2 JSON exam database packs, custom JSON import, official `goethe.de` Modellsatz links, searchable dictionary with favorites/notes, and local backup/restore.

---

## Language Sync Behavior

- Changing **Interface language** to `English`, `Azərbaycan`, or `Türkçe` automatically updates **Course explanation language** to match, so navigation, lesson steps, Practice Studio, Flashcards (including reverse prompts), DW filters, and explanations stay aligned.
- Setting the interface language to `Deutsch` keeps your previously chosen explanation language intact.
- You can always override the explanation language separately under **Profile → Settings**.

---

## Project Structure

```text
app/src/main/java/com/example/
├── core/                  # Language strings (AppStrings), AppContainer, AppCheck, NetworkMonitor
├── data/
│   ├── ai/                # LocalGgufEngine (NativeLlamaBridge), AiTutorRepository, AiTutorScenarios
│   ├── anki/              # AnkiTextCodec & AnkiCardManager (.txt/.tsv/.csv/.apkg import & TSV export)
│   ├── backup/            # Local JSON backup/restore
│   ├── database/          # Room entities, DAOs, SprachWegDatabase
│   ├── downloads/         # Pack & .gguf download/import manager
│   ├── exams/             # ExamDatabaseManager, ExamPackCodec & SeedExamBank (A1–C2)
│   ├── preferences/       # DataStore UserPreferencesRepository
│   ├── security/          # Android Keystore AES-256-GCM secret vault
│   └── seed/              # A0–C2 vocabulary, grammar, lessons, DW & media seed data
├── domain/
│   ├── pronunciation/     # PronunciationAnalyzer
│   └── sm2/               # Sm2Scheduler
└── ui/                    # Material 3 theme, SprachWegViewModel, Jetpack Compose screens

native/llama_jni/          # CMakeLists.txt & sprachweg_llama_jni.cpp (JNI wrapper for llama.cpp)
scripts/
└── build-llama-android.sh # Cross-compiles ggml-org/llama.cpp into app/src/main/jniLibs/<abi>/
.github/workflows/
└── android-build-llama.yml # CI workflow compiling llama.cpp, running unit tests, building APK
```

---

## Building with `llama.cpp` (On-Device GGUF Inference)

Cloud pure-Kotlin builds compile quickly without requiring Android NDK or a pre-cloned `llama.cpp` checkout. To enable real on-device `.gguf` inference, compile the native JNI library `libsprachweg_llama.so` (which statically links `llama` and `ggml` with 16 KB page-size alignment and no `libomp.so` dependency).

### Option A: Build Locally with `scripts/build-llama-android.sh`

Prerequisites:
- Android SDK & **Android NDK** (e.g., r27+)
- **CMake 3.22+** (and optionally Ninja)
- `git` and JDK 17+ (JDK 21 recommended for AGP 9.1 / Gradle 9.3)

```bash
chmod +x scripts/build-llama-android.sh

# Build arm64-v8a native library (default)
./scripts/build-llama-android.sh

# Build both arm64-v8a and x86_64 and assemble the debug APK
./scripts/build-llama-android.sh --abis "arm64-v8a,x86_64" --build-apk

# Optionally pin a specific ggml-org/llama.cpp tag or commit
./scripts/build-llama-android.sh --ref b4800 --build-apk
```

The script places the compiled library at:
```text
app/src/main/jniLibs/<abi>/libsprachweg_llama.so
```
Gradle automatically packages `jniLibs/` into the APK/AAB on the next build.

### Option B: Build Automatically on GitHub Actions

Push this repository to GitHub — the included workflow (`.github/workflows/android-build-llama.yml`) automatically:
1. Installs JDK 21, Android SDK (`platforms;android-37.0`), NDK, and CMake.
2. Caches Gradle, `third_party/llama.cpp`, and compiled `jniLibs`.
3. Runs `scripts/build-llama-android.sh` to compile `libsprachweg_llama.so`.
4. Runs `./gradlew :app:testDebugUnitTest`.
5. Builds the debug APK with the bundled native library and uploads both the APK and `.so` artifacts for download.

You can also trigger it manually from the **Actions** tab (`workflow_dispatch`) to pick custom `llama_cpp_ref` or `abis`.

### Importing a `.gguf` Model in the App

1. Open **Profile → Downloads & Storage** (or the **Offline** quick tile on Home).
2. Download a catalog entry or tap **Import local .gguf file from device** to select a quantized `.gguf` model (e.g., Q4_K_M compact instruction models compatible with ChatML prompts).
3. Tap **Set as active GGUF**, then switch **AI Tutor provider** to **Local GGUF**.
4. When `libsprachweg_llama.so` is bundled, the status shows `llama.cpp runtime ready`. If running a pure-Kotlin build without the `.so`, SprachWeg preserves your file and transparently explains how to enable native inference.

---

## Firebase AI Logic & Optional API Keys

- **Built-in Gemini** uses Firebase AI Logic with App Check (`app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml`) — no hardcoded API key is required.
- **Third-party / Custom API keys** can be entered directly inside the app under **Profile → Settings → AI Tutor provider**; keys are encrypted locally using Android Keystore (`AES-256-GCM`) and are never logged or stored in source control.
- Do **not** store API keys in `local.properties` or commit secrets to Git.

---

## Releases & In-App Updates

1. Add the repository secrets `KEYSTORE_BASE64`, `STORE_PASSWORD` and `KEY_PASSWORD` (key alias: `upload`).
2. Commit your changes.
3. In **Actions**, start the build workflow with **Run workflow**, or just push code to `main`. Either publishes a release tagged `v<run number>` with the signed APK. Pushes that change only `downloadables/` or Markdown files build nothing.

The run number becomes the app's `versionCode`, and the app offers a release only if its number is higher. Android installs an update only if it is signed with the same key, so users of a debug build must back up, uninstall and install the release APK once.

For a local signed build, run `scripts/release-apk.sh`.

---

## Testing

Run the JVM unit test suite:

```bash
./gradlew :app:testDebugUnitTest
```

`SprachWegDomainTest` verifies SM-2 interval scheduling, pronunciation umlaut detection, deterministic German grammar checking, multilingual localization/sync strings, safe non-native `StandardLocalGgufBridge` behavior, AI Tutor scenario isolation, Anki TSV import/export, and Goethe-style JSON exam pack round-tripping.

---

## Copyright & Disclaimers

- SprachWeg is not affiliated with Goethe-Institut or Deutsche Welle. Their materials remain their property and are subject to their terms of use.

- **Deutsche Welle:** SprachWeg links directly to official `learngerman.dw.com` pages and does not scrape, re-host, or bypass DRM on DW media.
- **Exam Prep:** Practice tasks are original simulations inspired by CEFR exam formats and are not official Goethe, TELC, or ÖSD exams.
- **Pronunciation:** Feedback uses Android's speech recognition and character alignment — it is an educational approximation, not laboratory phoneme analysis.
