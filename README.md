<p align="center">
  <img src="docs/images/app_logo.png" alt="Tebak Kata Logo" width="220" />
</p>

<h1 align="center">Tebak Kata (Wordle App)</h1>

<p align="center">
  A cross-platform Flutter word-guessing game inspired by Wordle, featuring 4- and 5-letter English words, hints, dictionary-powered Word Facts, persistent theming, and Cubit state management.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Flutter-Cross--Platform-02569B?logo=flutter&logoColor=white" alt="Flutter" />
  <img src="https://img.shields.io/badge/Dart-%3E%3D3.4.1%20%3C4.0.0-0175C2?logo=dart&logoColor=white" alt="Dart" />
  <img src="https://img.shields.io/badge/State-flutter__bloc%20%2F%20Cubit-00BCD4" alt="Cubit" />
  <img src="https://img.shields.io/badge/License-Private-lightgrey" alt="Private Package" />
</p>

---

## Table of Contents

- [Screenshots](#screenshots)
- [Game Explanation](#game-explanation)
  - [Core Rules](#core-rules)
  - [Tile Color Feedback](#tile-color-feedback)
  - [Hints & Give Up](#hints--give-up)
  - [Word Facts (Post-Round Dictionary)](#word-facts-post-round-dictionary)
  - [Game Loop Flow](#game-loop-flow)
- [Architecture](#architecture)
  - [Layer Diagram](#layer-diagram)
  - [State Management & Dependency Injection](#state-management--dependency-injection)
  - [Navigation & Routes](#navigation--routes)
  - [Project Structure](#project-structure)
- [Technical Details](#technical-details)
  - [Guess Evaluation Algorithm](#guess-evaluation-algorithm)
  - [Word Bank & Dictionary API](#word-bank--dictionary-api)
  - [Local Persistence](#local-persistence)
  - [Theming & Custom UI](#theming--custom-ui)
  - [Tech Stack & Dependencies](#tech-stack--dependencies)
  - [Bundled Assets](#bundled-assets)
- [Getting Started](#getting-started)
- [How to Add Images to This README](#how-to-add-images-to-this-readme)
- [Known Limitations & Roadmap](#known-limitations--roadmap)

---

## Screenshots

All documentation images live in [`docs/images/`](docs/images/), outside `assets/`, so Flutter does not bundle them into the compiled app binary.

| Gameplay Board | Max Hint / Give Up Dialog | Stage Completed |
| :---: | :---: | :---: |
| <img src="docs/images/wordle2_page.png" alt="Wordle Gameplay Board" width="220" /> | <img src="docs/images/max_hint_used_wordle_dialog.png" alt="Max Hint Used Give Up Dialog" width="220" /> | <img src="docs/images/finished_stage_wordle.png" alt="Finished Stage with Word Fact Card" width="220" /> |

| Word Facts (Dictionary) | Settings Dialog |
| :---: | :---: |
| <img src="docs/images/word_dictionary.png" alt="Word Facts Dictionary Page" width="220" /> | <img src="docs/images/settings_dialog.png" alt="Settings Dialog" width="220" /> |

---

## Game Explanation

**Tebak Kata** (Indonesian for *"guess the word"*) is a Wordle-style puzzle game built with Flutter. Each round selects a hidden English word and challenges the player to deduce it through letter-by-letter color feedback.

### Core Rules

- **Word length:** Randomly chosen **4-letter or 5-letter** English word.
- **Attempts:** **5 guesses** per round (`_tried = 5` in `WordleCubit`).
- **Word pool:** Filtered from [`assets/words.json`](assets/words.json) (**6,674** total entries → **3,384** playable words: **1,343** four-letter and **2,041** five-letter words).
- **Input validation:** Players type letters using the built-in QWERTY keypad and press **Submit** once the row is full. If the submitted word is not in the playable word list, a toast notification (`"Kata Tidak Ada"`) appears and the attempt does not advance.
- **Winning & ending a round:** A stage finishes when:
  1. Every letter in the submitted row matches the target word in the right position,
  2. All 5 attempts have been used, or
  3. The player confirms **Give Up**.

### Tile Color Feedback

After each valid submission, each tile in the submitted row is highlighted according to `CharacterStatus`:

| Status | Color | Meaning |
| :--- | :--- | :--- |
| `CharacterStatus.exist` | Green (`Colors.green`) | Letter is correct and in the **right position**. |
| `CharacterStatus.existDifferentIndex` | Gold (`#FFD700`) | Letter is in the target word but in the **wrong position**. |
| `CharacterStatus.notExist` | Default card surface | Letter is **not in the word** (or all occurrences are already matched). |

### Hints & Give Up

- Players start each round with **2 hints** (`_hintLimit = 2`) triggered via the lightbulb button beside **Submit**.
- Each hint reveals one random unrevealed character in the underlined hint row (`HintWordSection`) above the grid.
- Once hints are exhausted, the next tap turns the icon into a **flag** (`Icons.flag`) and opens a **Finish Stage / Giving up?** confirmation dialog. Confirming reveals the full answer and ends the round.

### Word Facts (Post-Round Dictionary)

When a stage ends:

1. The hidden word is revealed in the hint row.
2. The on-screen QWERTY keyboard is replaced by a **Word Fact summary card** fetched from the Free Dictionary API (`phonetic`, `partOfSpeech`, and first `definition`).
3. Tapping the summary card opens **Word Facts** (`FactWordsPage`), displaying all returned entries, phonetic text, part-of-speech chips, and expandable definition lists.
4. If the network request fails or times out, a retry button lets the player re-fetch without leaving the stage.
5. Pressing **Next** starts a fresh round with a new random word.

### Game Loop Flow

```mermaid
flowchart LR
    A["HomePage (/)"] -->|"Tap Play"| B["WordlePage2 (/wordle_page2)"]
    B --> C["Load & filter assets/words.json"]
    C --> D["Pick random 4- or 5-letter word"]
    D --> E["Player enters letters on QWERTY keypad"]
    E --> F{"Valid word in list?"}
    F -- "No" --> G["Show toast: 'Kata Tidak Ada'"]
    G --> E
    F -- "Yes" --> H["Two-pass letter status check"]
    H --> I{"Solved or 5th try?"}
    I -- "No" --> E
    E -->|"Hint (max 2)"| J["Reveal random letter"]
    J --> E
    E -->|"After hints exhausted"| K["Give Up dialog"]
    K -- "Yes" --> L["Stage Completed"]
    I -- "Yes" --> L
    L --> M["Reveal word + fetch Dictionary API"]
    M --> N["Word Fact Summary Card"]
    N -->|"Tap card"| O["FactWordsPage (/fact_words)"]
    N -->|"Tap Next"| B
```

---

## Architecture

The codebase follows a **feature-first, layered architecture** (loosely aligned with Clean Architecture principles) that separates UI, state management, domain models/repositories, and local/remote data sources.

### Layer Diagram

```mermaid
flowchart TD
    subgraph UI["Presentation Layer (lib/feature/)"]
        Home["HomePage\n(+ HelpDialog)"]
        WordleUI["WordlePage2 & FactWordsPage\n(HintWordSection, GuessedWordsGrid,\nActionButtonsWordle, BottomSection, KeyBoard)"]
        SettingsUI["SettingsDialog\n(DiagonalSplitCirclePainter)"]
    end

    subgraph State["State Management (Cubit + Equatable)"]
        SettingsCubit["SettingsCubit\n(App-scoped)"]
        WordleCubit["WordleCubit\n(Route-scoped)"]
    end

    subgraph Domain["Domain Layer (lib/domain/)"]
        SettingsRepo["SettingsRepository"]
        WordleRepo["WordleRepository"]
        Models["WordFact Models\n(WordFact, Phonetic, Meaning, Definition, License)"]
    end

    subgraph Data["Data Layer (lib/data/)"]
        ThemeStore["ThemeLocalStorage\n(SharedPreferencesWithCache)"]
        AudioStore["AudioLocalStorage\n(SharedPreferencesWithCache)"]
        WordLocal["RandomWordLocal\n(rootBundle: assets/words.json)"]
        FactRemote["FactsWordRemote\n(HTTP GET: api.dictionaryapi.dev)"]
    end

    Home --> SettingsUI
    WordleUI --> SettingsUI
    SettingsUI --> SettingsCubit
    WordleUI --> WordleCubit

    SettingsCubit --> SettingsRepo
    WordleCubit --> WordleRepo
    WordleRepo --> Models

    SettingsRepo --> ThemeStore
    SettingsRepo --> AudioStore
    WordleRepo --> WordLocal
    WordleRepo --> FactRemote
```

### State Management & Dependency Injection

- **Root dependency injection (`lib/main.dart`):** `SharedPreferencesWithCache` is initialized asynchronously before `runApp`, then `WordleRepository` and `SettingsRepository` are injected via `MultiRepositoryProvider`.
- **Global settings state:** `SettingsCubit` sits above `MaterialApp`. A `BlocSelector` listens only to `state.theme`, so theme switches rebuild `MaterialApp` cleanly without recreating unrelated state.
- **Route-scoped game state:** `WordleCubit` is created inside the `/wordle_page2` route builder with `..getWord()`. Starting a new game via `Navigator.pushReplacementNamed` cleanly disposes the previous cubit and spins up fresh round state.
- **Selective UI rebuilds & side effects:**
  - `BlocSelector` and `BlocBuilder(buildWhen: ...)` keep grid, hint bar, buttons, and bottom panel rebuilds granular.
  - `MultiBlocListener` in `WordlePage2` handles one-shot side effects: invalid-word toast (`fluttertoast`), give-up confirmation dialog, and triggering `getWordFacts()` when `isStageCompleted` flips to `true`.
- **Immutable states:** Both `WordleState` and `SettingsState` extend `Equatable` and expose `copyWith` methods for predictable equality checks.

### Navigation & Routes

Named routes are configured in `MaterialApp.routes` (`lib/main.dart`):

| Route | Constant | Screen | Arguments |
| :--- | :--- | :--- | :--- |
| `/` | `HomePage.route` | `HomePage` | — |
| `/wordle_page2` | `WordlePage2.route` | `WordlePage2` (wrapped in `BlocProvider<WordleCubit>`) | — |
| `/fact_words` | `FactWordsPage.route` | `FactWordsPage` | `List<WordFact>` |

### Project Structure

```text
wordle_app/
├── assets/                              # Runtime assets bundled by Flutter (pubspec.yaml)
│   ├── Blocks@1x-1.0s-200px-200px.gif   # Loading indicator while preparing a word
│   ├── words.json                       # Local English word bank (6,674 words)
│   ├── arcade-party.mp3                 # Background music asset
│   ├── click.mp3                        # SFX asset
│   ├── coin-drop-2.wav                  # SFX asset
│   └── spacebar.mp3                     # SFX asset
├── docs/
│   └── images/                          # README-only images (NOT bundled in app build)
│       ├── app_logo.png
│       ├── wordle2_page.png
│       ├── max_hint_used_wordle_dialog.png
│       ├── finished_stage_wordle.png
│       ├── word_dictionary.png
│       └── settings_dialog.png
├── lib/
│   ├── main.dart                        # App bootstrap, DI, global theme & routes
│   ├── data/
│   │   ├── local/
│   │   │   ├── audio_local_storage.dart # SharedPreferences wrapper for audio prefs
│   │   │   ├── random_word_remote.dart  # RandomWordLocal reading assets/words.json
│   │   │   └── theme_local_storage.dart # SharedPreferences wrapper for theme index
│   │   └── remote/
│   │       └── facts_word_remote.dart   # Free Dictionary API HTTP client
│   ├── domain/
│   │   ├── models/
│   │   │   └── word_fact.dart           # WordFact, Phonetic, Meaning, Definition, License
│   │   └── repository/
│   │       ├── settings_repository.dart # Facade over theme & audio local storage
│   │       └── wordle_repository.dart   # Filters 4-5 letter words & fetches definitions
│   ├── feature/
│   │   ├── home/
│   │   │   └── home_page.dart           # Home screen & _HelpDialog
│   │   ├── settings/
│   │   │   ├── cubit/
│   │   │   │   ├── settings_cubit.dart  # Theme & audio settings state logic
│   │   │   │   └── settings_state.dart  # Immutable SettingsState
│   │   │   └── widgets/
│   │   │       └── settings_dialog.dart # Settings UI & DiagonalSplitCirclePainter
│   │   └── wordle/
│   │       ├── cubit/
│   │       │   ├── wordle_cubit.dart    # Core game loop, hint logic & evaluation
│   │       │   └── wordle_state.dart    # Immutable WordleState
│   │       ├── presentation/
│   │       │   ├── wordle_page.dart     # Main game screen & _GiveUpAlert
│   │       │   └── fact_words_page.dart # Full dictionary details screen
│   │       └── widget/
│   │           ├── action_button_wordle.dart  # Submit/Next & Hint/Give-Up buttons
│   │           ├── guessed_words_grid.dart    # 5-row letter grid & color mapper
│   │           ├── hint_word_section.dart     # Underlined hint/answer display
│   │           ├── keyboard.dart              # Full 3-row QWERTY keyboard layout
│   │           ├── letter_card.dart           # Single letter tile widget
│   │           ├── qwerty_keypad.dart         # Individual key button widget
│   │           └── word_fact_section.dart     # BottomSection: keyboard or fact card
│   └── helper/
│       ├── app_theme.dart               # FlexColorScheme dark theme definitions
│       └── qwerty.dart                  # QwertyKey enum
├── test/
│   └── widget_test.dart
├── android/                             # Android project (Gradle Kotlin DSL, JVM 17)
├── ios/                                 # iOS project
├── web/                                 # Web target
├── macos/                               # macOS target
├── linux/                               # Linux target
├── windows/                             # Windows target
└── pubspec.yaml
```

---

## Technical Details

### Guess Evaluation Algorithm

`WordleCubit.changeCharacterStatus()` evaluates guesses using a **two-pass frequency map** built by `countWordOccurrences(_word)` so duplicate letters behave accurately:

1. **Pass 1 (Exact matches):** Iterates through each index `i`. When `target[i] == guess[i]` and the remaining occurrence count is non-zero, marks the tile `CharacterStatus.exist` and decrements the letter's remaining count.
2. **Pass 2 (Misplaced matches):** Iterates again. When `target.contains(guess[i])`, `target[i] != guess[i]`, and the remaining count is still non-zero, marks the tile `CharacterStatus.existDifferentIndex` and decrements the count.
3. **Reset:** Rebuilds `_wordOccurrences` after each submitted row so the next guess is evaluated cleanly against the original target letter counts.

### Word Bank & Dictionary API

- **Local Word Source (`RandomWordLocal`):** Loads `assets/words.json` through `rootBundle.loadString`, decodes it as `List<String>`, and `WordleRepository.getRandomWord()` filters entries to `length == 4 || length == 5` (after a 2-second delay so the loading animation displays smoothly).
- **Remote Dictionary Source (`FactsWordRemote`):** Sends a `GET` request to:
  ```text
  https://api.dictionaryapi.dev/api/v2/entries/en/{word}
  ```
  with a **10-second timeout**, deserializing responses into `List<WordFact>`. Non-200 responses and `SocketException` errors are mapped to user-facing exceptions displayed in the retry panel inside `BottomSection`.

### Local Persistence

`SharedPreferencesWithCache` is configured in `main.dart` with an explicit `allowList` containing three keys:

| Key | Type | Storage Class | Default | Purpose |
| :--- | :--- | :--- | :--- | :--- |
| `__theme__` | `int` | `ThemeLocalStorage` | `0` (`Themes.sakuraTheme`) | Selected `Themes` enum index |
| `___volume___` | `double` | `AudioLocalStorage` | `0.0` | BGM volume (`0.0` – `0.05` slider range) |
| `___bgm___` | `bool` | `AudioLocalStorage` | `false` | BGM mute checkbox state |

### Theming & Custom UI

- Built with `flex_color_scheme` (`FlexThemeData.dark`) and `material_ui`:
  - `Themes.sakuraTheme` (`FlexScheme.sakura`)
  - `Themes.blueTheme` (`FlexScheme.blue`)
- The theme picker in `SettingsDialog` uses a custom `DiagonalSplitCirclePainter` (`CustomPainter`) to render split-color swatches with a green selection ring.

### Tech Stack & Dependencies

| Package | Version (`pubspec.yaml`) | Role |
| :--- | :--- | :--- |
| `flutter_bloc` | `^9.1.4` | Cubit state management & DI (`RepositoryProvider`, `BlocProvider`, `BlocSelector`, `MultiBlocListener`) |
| `equatable` | `^3.0.0` | Value-based equality for immutable `Cubit` states |
| `flex_color_scheme` | `^9.0.0` | Dark Material color schemes (`sakura`, `blue`) |
| `material_ui` | `^1.14.0` | Material UI widgets used across `lib/` |
| `shared_preferences` | `^2.3.2` | `SharedPreferencesWithCache` for persisting theme and audio settings |
| `http` | `^1.2.2` | Fetching word definitions from Free Dictionary API |
| `audioplayers` | `^6.8.1` | Audio playback engine for background music |
| `fluttertoast` | `^10.0.3` | Toast feedback for invalid guesses |
| `cupertino_icons` | `^2.0.0` | iOS-style icon font |
| `flutter_lints` | `^6.0.0` (dev) | Recommended Dart/Flutter lint rules |

> **Android Build:** Uses Gradle Kotlin DSL (`android/app/build.gradle.kts`) targeting Java / Kotlin JVM 17.

### Bundled Assets

All files in `assets/` are registered in `pubspec.yaml`:

- **Animations:** `Blocks@1x-1.0s-200px-200px.gif` (loading state on `WordlePage2`).
- **Data:** `words.json` (English dictionary list).
- **Audio:** `arcade-party.mp3` (referenced by `SettingsCubit.playAudio()`), plus `click.mp3`, `coin-drop-2.wav`, and `spacebar.mp3`.

> Documentation images (`app_logo.png` and app screenshots) are stored in `docs/images/` rather than `assets/` so they are excluded from the compiled app bundle.

---

## Getting Started

### Prerequisites

- Flutter SDK (with Dart `>=3.4.1 <4.0.0`)
- An emulator, simulator, desktop target, or physical device
- Internet connection (only required for post-round Word Facts lookup)

### Installation & Run

```bash
# 1. Clone the repository
git clone https://github.com/Rafi1702/wordle_app.git
cd wordle_app

# 2. Fetch dependencies
flutter pub get

# 3. Run the app
flutter run
```

### Analysis & Tests

```bash
flutter analyze
flutter test
```

---

## How to Add Images to This README

You can embed any image committed to this repository using a relative path:

- **Standard Markdown:**
  ```markdown
  ![Tebak Kata Logo](docs/images/app_logo.png)
  ```
- **HTML `<img>` (recommended when controlling size or alignment):**
  ```html
  <p align="center">
    <img src="docs/images/app_logo.png" alt="Tebak Kata Logo" width="220" />
  </p>
  ```

> **Note:** Keep README images inside `docs/images/` instead of `assets/`. Because `pubspec.yaml` declares `- assets/`, anything placed there is bundled into your APK/IPA/web builds and increases app size, whereas `docs/images/` is completely ignored by the Flutter asset bundler.

---

## Known Limitations & Roadmap

- **Help dialog copy mismatch:** `_HelpDialog` in `home_page.dart` currently describes a 5-letter word with 6 attempts, while the implemented gameplay uses **4- or 5-letter words** with **5 attempts**.
- **Audio wiring:** `SettingsCubit.playAudio()` is defined for `arcade-party.mp3`, but automatic BGM playback and key-press SFX (`click.mp3`, `spacebar.mp3`, `coin-drop-2.wav`) are not yet hooked into user interactions.
- **Pronunciation button:** The speaker icon (`Icons.volume_up`) on the Word Fact summary card and `FactWordsPage` currently has an empty `onPressed` callback.
- **Keyboard feedback:** The on-screen QWERTY keys do not yet reflect discovered letter statuses (`exist`, `existDifferentIndex`, `notExist`).
- **Widget test:** `test/widget_test.dart` still contains the default Flutter counter smoke test and should be replaced with `WordleCubit` unit tests and widget tests.
- **Minor naming cleanup:** `RandomWordLocal` currently resides in `lib/data/local/random_word_remote.dart`.
