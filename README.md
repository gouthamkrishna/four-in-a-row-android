# Four in a Row (Android)

A modern native Android **Four in a Row (Connect 4)** game built with **Kotlin** and **Jetpack Compose (Material 3 / Material You)**, supporting both **vs AI** (Easy, Medium, Hard) and **2-Player** local play.

## Features

- **Classic Connect 4 Rules**: Standard 7×6 vertical grid, 21 discs per player (Red vs Yellow), gravity-based drops, 4-in-a-row win detection (horizontal, vertical, diagonal), draw detection, and alternating first player each round.
- **Intelligent AI Opponent**:
  - Powered by a pure-Kotlin 49-bit bitboard **Negamax + Alpha-Beta Pruning** engine with center-outward move ordering, 69-window threat/fork heuristics, and a 65,536-entry transposition table.
  - Three difficulty levels: **Easy** (depth 2), **Medium** (depth 5–6), and **Hard** (depth 8–11 adaptive search).
- **Material 3 / Material You UI**:
  - Dynamic Color support on Android 12+ with tonal Cobalt/Indigo Light & Dark fallback palettes and an in-app **System / Light / Dark** theme toggle.
  - Layered Canvas board with circular cutouts so discs visibly fall behind the blue rack with gravity + bounce animation, tap or press-and-drag column targeting, landing-slot ghost preview, last-move marker, haptic feedback, and pulsing win highlights.
  - Mode-aware **Undo**, editable player names, cumulative score tracking, adaptive portrait/landscape layouts, and an in-app Rules dialog.

## Project Structure

```text
app/src/main/java/com/fourinarow/game/
├── MainActivity.kt
├── engine/
│   ├── BoardState.kt           # Immutable 6x7 board, gravity drops, 4+ in-a-row detection
│   ├── GameEngine.kt           # Pure functional state transitions & mode-aware undo
│   ├── GameModels.kt           # Player, Cell, Move, GameStatus, GameMode, AiDifficulty, ScoreBoard
│   └── ai/
│       └── ConnectFourAi.kt    # Bitboard Negamax + Alpha-Beta + Transposition Table AI
└── ui/
    ├── FourInARowScreen.kt     # Material 3 Scaffold & adaptive portrait/landscape layout
    ├── GameViewModel.kt        # StateFlow state holder & async AI turn scheduling
    ├── components/
    │   ├── ConnectFourBoard.kt # Layered Canvas board, drag preview, drop physics & win glow
    │   ├── GameDialogs.kt      # Rules, Rename Players, and Reset Match dialogs
    │   └── GameHud.kt          # TopAppBar, SegmentedButton mode switcher, score cards & controls
    └── theme/
        ├── Color.kt            # Material 3 Light/Dark palettes & GameColors
        └── Theme.kt            # Dynamic Color + Material 3 theme
```

## Build & Test

```bash
# Run unit tests (25 engine + AI tests)
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
