# 🎹 Toddler Piano & Melody Learning (Piano Star)

[![Platform](https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white)](https://www.android.com)
[![minSdk](https://img.shields.io/badge/minSdk-24-blue)](https://developer.android.com/tools/releases/platforms)
[![targetSdk](https://img.shields.io/badge/targetSdk-36-blue)](https://developer.android.com/tools/releases/platforms)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Offline](https://img.shields.io/badge/100%25-Offline-success)](#-technical-mandates--optimizations)

A playful, engaging, high-contrast pastel-themed Android application designed to introduce toddlers to the joy of music. The app provides a zero-latency interactive piano, cute character vocalizers, nursery rhyme trainers, and composition recording — all wrapped inside a secure, child-safe sandbox. It runs **fully offline** and requests **no internet permission**, so nothing a child does ever leaves the device.

---

## 📑 Table of Contents
- [Creative Theme](#-creative-theme-cheerful-pastel-playroom)
- [Key Features](#-key-features)
- [Tech Stack](#-tech-stack)
- [Architectural Design](#%EF%B8%8F-architectural-design-solid--clean-architecture)
- [Project Structure](#-project-structure)
- [Technical Mandates & Optimizations](#-technical-mandates--optimizations)
- [Local Development & Setup](#%EF%B8%8F-local-development--setup)
- [Testing](#-testing)
- [Building a Release](#-building-a-release)
- [License](#-license)

---

## 🎨 Creative Theme: "Cheerful Pastel Playroom"
Designed specifically for toddler engagement and visual safety:
* **Interactive 3D Keys:** Color-coded pastel keys with friendly toddler-accessible musical syllables (**Do, Re, Mi, Fa, Sol, La, Si, Do**) that travel down dynamically on press.
* **Micro-interactions:** Bouncy spring-physics scale animations, cute animal avatars, and colorful visual sparkles / confetti star bursts on successful notes.
* **Parental Lock / Safe Space:** A simple passcode caregiver dialog gate prevents toddlers from wandering out of free-play mode into parent dashboards or system settings.

---

## 🚀 Key Features

* **Free Play Mode:** An open sandbox piano for creative exploration, triggering programmatic toy-piano waves on touch-down.
* **Giggle Pets:** Playful animal characters (🐶, 🐱, 🐥, 🐰, 🐸) that vocalize musical notes.
* **Nursery Rhymes Practice Module:** Interactive visual trainers with guiding star markers to teach timeless classics:
  * ⭐ *Twinkle Twinkle Little Star*
  * 🐑 *Mary Had a Little Lamb*
  * 🛶 *Row Row Your Boat*
  * 🚜 *Old MacDonald's Farm*
* **Parent Dashboard & Statistics:** Detailed offline progress graphs tracking active playtime, correct notes hit, completed songs, and daily login streaks.
* **Melody Recording & Playback:** Save toddler compositions as serialized note sequences and replay them beautifully with a retro vinyl record animation.

---

## 🧰 Tech Stack

| Layer | Technology |
|---|---|
| Language | Kotlin 2.2.10 |
| UI | Jetpack Compose (BOM 2024.09.00), Material 3 |
| Architecture | MVVM + Clean Architecture (domain / data / ui) |
| Persistence | Room 2.7.0 (SQLite, offline) |
| Audio | Android `AudioTrack` PCM synthesizer (no asset files) |
| Navigation | Navigation Compose 2.8.9 |
| Build | Android Gradle Plugin 9.2.1, Gradle 9.4.1 |
| JDK | 21 (Android Studio embedded JBR) |
| Testing | JUnit 4, Robolectric, Compose screenshot tests |

---

## 🏗️ Architectural Design (SOLID & Clean Architecture)

The project strictly follows MVVM and Clean Architecture divided into clean, decoupled packages:

1. **`com.example.piano.domain` (Core Business Layer)**
   - Plain-Kotlin models, repository interfaces, and use cases.
   - Absolutely no framework or system library dependencies (pure decoupled logic).
2. **`com.example.piano.data` (Data Access Layer)**
   - Local SQLite database using Room, including DAOs, entity mapping, and repository contracts.
   - Segregated database interfaces (e.g. `ProgressDao` for stats logs, `RecordingDao` for melody compositions).
3. **`com.example.piano.ui` (Presentation Layer)**
   - Custom low-latency multi-touch pointer input scopes (`awaitPointerEventScope`).
   - Declarative layouts and animations using Jetpack Compose.
   - Audio synthesizer engine and UI state ViewModels.

---

## 📂 Project Structure

```
app/src/main/java/com/example/
├── MainActivity.kt              # Entry point, enableEdgeToEdge()
├── piano/
│   ├── domain/DomainCore.kt     # Pure models, repository interfaces, use cases
│   ├── data/PianoDatabase.kt    # Room DB, DAOs, repository implementations
│   ├── audio/PianoSynth.kt      # AudioTrack PCM synthesizer engine
│   └── ui/
│       ├── PianoScreen.kt       # Compose UI, keys, animations
│       └── PianoViewModel.kt    # UI state + interaction logic
└── ui/theme/                    # Color, Theme, Type (Material 3)
```

---

## 🔧 Technical Mandates & Optimizations

* **Low-Latency Synth Engine:** Built on Android's `AudioTrack` API in `MODE_STATIC` using synthesised warm PCM waves layered with natural overtone harmonics. No bulky or corruptible external file assets are needed.
* **True Multi-Touch Polyphony:** Implements a rotating pool of `AudioTrack` instances per note, allowing rapid repeated taps and concurrent multi-key chords to decay naturally without popping or speaker click transients.
* **Non-Blocking Touch Input:** Implements low-level Compose `pointerInput` event processing to support seamless finger-slide play (glissando) and multi-finger chords.
* **Offline Persistence:** Room persistence manages streaks, streak-claiming window calculations, and daily activity minutes — entirely on-device.

---

## 🛠️ Local Development & Setup

### Prerequisites
* **Android Studio** (Ladybug / Meerkat or newer recommended)
* **Android SDK 36** (compile & target)
* **JDK 21** — the Android Studio embedded JBR is recommended; set `JAVA_HOME` to it to avoid spawning duplicate Gradle daemons

### Steps
1. Clone this repository:
   ```bash
   git clone https://github.com/fahimfoysal2/piano-star.git
   ```
2. Open Android Studio, choose **Open**, and select the project's root folder.
3. Gradle will automatically sync and fetch dependencies from the version catalog (`gradle/libs.versions.toml`).
4. Select a virtual emulator or a physical device (`minSdk 24`, Android 7.0+).
5. Click **Run** (`Shift + F10`) to build and deploy.

You can also build from the command line:
```bash
./gradlew assembleDebug      # build a debug APK
./gradlew installDebug       # build and install on a connected device
```

---

## 🧪 Testing

Unit and JVM-side UI tests run without a device via Robolectric:

```bash
./gradlew test                       # JUnit + Robolectric + screenshot tests
./gradlew connectedAndroidTest       # instrumented tests (requires a device/emulator)
```

| Type | Location |
|---|---|
| Unit | `app/src/test/java/com/example/ExampleUnitTest.kt` |
| Robolectric | `app/src/test/java/com/example/ExampleRobolectricTest.kt` |
| Screenshot | `app/src/test/java/com/example/GreetingScreenshotTest.kt` |
| Instrumented | `app/src/androidTest/java/com/example/ExampleInstrumentedTest.kt` |

---

## 📦 Building a Release

Release signing is configured to read credentials from **environment variables** — no keystore or password is ever committed to the repository:

```bash
export KEYSTORE_PATH=/path/to/my-upload-key.jks
export STORE_PASSWORD=••••••
export KEY_PASSWORD=••••••
./gradlew assembleRelease
```

If `KEYSTORE_PATH` is unset, it defaults to `my-upload-key.jks` in the project root (git-ignored). The debug build uses the standard Android debug keystore.

---

## 📄 License

No license has been declared yet. Until one is added, this project is **all rights reserved** by the author. Add a `LICENSE` file (e.g. MIT or Apache-2.0) if you intend others to reuse the code.
