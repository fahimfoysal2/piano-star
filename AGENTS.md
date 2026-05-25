# Playful Piano Project Code Conventions

This document outlines the coding conventions, design guidelines, and architectural decisions for the Child Piano & Melody Learning Application. 

The application is structured following the **SOLID principles** and Clean Architecture within a modular, package-structured setup to support maintainability, local database isolation, and testability.

---

## 🏗️ Architectural Foundations (SOLID)

We implement clean MVVM architecture separated strictly by packages:
1. **`com.example.piano.domain` (Core Business Logic - Dependency Inversion & Single Responsibility)**
   - Contains raw models, repository interfaces, and use-cases.
   - Depends on absolutely nothing. Pure Kotlin. No framework dependencies (neither Room nor UI/Jetpack Compose).
2. **`com.example.piano.data` (Data Access Systems - Interface Segregation & Single Responsibility)**
   - Houses the local SQLite Room Database, Data Access Objects (DAOs), and Repository Implementations.
   - Maps database entities to pure domain models.
3. **`com.example.piano.ui` (Presentation Systems - Open/Closed & Liskov Substitution)**
   - Handles the custom piano audio dynamic synthesizer, standard user view models, Jetpack Compose layouts, animations, and child/parent interactions.

### Conforming to SOLID:
- **Single Responsibility Principle (SRP):** Each class does exactly one thing. E.g., `PianoSynth` is solely responsible for low-latency programmatically synthesised toy-piano tones, while `NoteRecorder` manages in-memory composition buffering.
- **Open-Closed Principle (OCP):** UI screens consume generic state objects. Nursery rhymes are represented as an open list config, allowing adding new songs without altering core melody gameplay code.
- **Liskov Substitution Principle (LSP):** Standard interfaces (e.g., `PianoRepository`) can be swapped seamlessly (e.g., SQLite state persistence vs in-memory mock testing repository) without breaking client ViewModels.
- **Interface Segregation Principle (ISP):** Daos and repository APIs are segregated (e.g., `ProgressDao` only handles progress statistics; `RecordingDao` only handles toddler recordings).
- **Dependency Inversion Principle (DIP):** ViewModels interact with interfaces (e.g., Repository contracts defined in domain) rather than concrete database components. Dependencies are supplied via constructor injection.

---

## 🎨 Creative Theme: "Cheerful Pastel Playroom"
To capture the attention of a 2-year old toddler and meet the design instructions, we implement **playful, bright, eye-safe high-contrast pastel colors**, chunky rounded buttons, smooth transition states, animated particles, and rewarding visual bursts:
- **Active Interactive Keys:** Individual high-contrast, beautiful pastel keys with child-accessible labels (Do, Re, Mi, Fa, Sol, La, Si, Do) that change colors and launch confetti stars on tap.
- **Micro-interactions:** Spring physics (`spring()`) scale transitions for buttons, bounce animations for keys, and cute animal character avatars.
- **Parental Lock / Safe Space:** A simple math/passcode verification gate to prevent toddlers from accidentally wandering out of piano mode, keeping them fully engaged.

---

## 🔧 Technical Mandates
- **Local Persistence (Room):** SQLite database to track streaks, minutes active, correct records, and compositions offline.
- **Synthesizer Engine:** Clean `AudioTrack` PCM multi-frequency sampler matching actual C4-C5 keys, enabling offline zero-latency play without bloat assets.
- **Edge-to-Edge:** Set `enableEdgeToEdge()` and respect WindowInsets safely.
- **Testability:** Structured components easily targeted by standard JUnit unit tests and Robolectric layout tests.
