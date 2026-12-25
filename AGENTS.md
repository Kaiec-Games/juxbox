# AGENTS.md

This file provides guidance to AI coding agents (e.g. Claude Code) when working with code in this repository.

## Project

Juxbox is a collection of offline party, duel and puzzle games played by 1–20 people on **one** Android phone. It is written in Kotlin with Jetpack Compose (single module `:app`, package `com.kaiec.juxbox`, minSdk 26, compileSdk 36). Licensed GPL-3.0-or-later.

Ground rules that the code depends on:
- **Offline only.** The manifest deliberately has no `INTERNET` permission, only `VIBRATE`. Don't add network features, analytics or ads.
- **German UI only.** All user-facing text is German and hard-coded in Kotlin (there are no `strings.xml` translations). Comments and identifiers are English.
- **Audience is 8–16 years old.** Party content (word lists, truth/dare, "never have I ever") must stay kid- and teen-friendly: no drinking rules, no 18+ content.
- Use generic German names for games, not trademarked ones. For example, the pairs game is called "Pärchenjagd".

`GAMES.md` explains the current game lineup and has the backlog: tier B is next, tier C is later.

## Build & run

Gradle 8.13 / AGP 8.11 needs JDK 17 or 21. The default `java` and Android Studio's bundled JBR (Java 25) don't work:

```sh
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
./gradlew :app:installDebug       # build + install on connected device/emulator
./gradlew :app:assembleRelease    # minified release APK
./gradlew :app:bundleRelease      # AAB for Play upload
./gradlew :app:lint
```

There are no unit or instrumented tests. To verify a change, install it on the emulator and look at it, e.g. `adb exec-out screencap -p > shot.png`.

Release signing: if `JUXBOX_UPLOAD_*` properties are set in `~/.gradle/gradle.properties`, release builds use the Play upload key; otherwise they fall back to the debug key. Bump `versionCode` in `app/build.gradle.kts` for every Play upload. `dist/` (release APKs) is gitignored.

## Architecture

**There is no navigation library.** `MainActivity` holds a single `running: Running?` state. When it is `null`, `HomeScreen` is shown. Otherwise the activity calls `game.content(GameContext)` directly, keeps the screen on, and maps Back to "exit game". Each launch gets a fresh `session` key, so "play again from the home screen" always resets the game's state.

**Adding a game** takes a `@Composable fun XyzGame(ctx: GameContext)` in the right `games/<category>/` package plus a `GameInfo` entry in `core/Games.kt`. Entries there are ordered by priority within each category, and that order is the home-screen order. `GameInfo` holds the title, emoji, tagline, category, tile colour, the how-to text shown in the start sheet, and `players`:
- an `IntRange` makes the start sheet show a player-count picker, and the game reads `ctx.players`. If `soloLabel` is set, `players == 1` means "vs. computer".
- `null` is used for party games that run their own setup (names via `PlayerNamesSetup`). Then `ctx.players == 0`.

The whole app runs fullscreen: `MainActivity` hides the system bars (immersive mode: a swipe only shows them briefly). Bottom sheets and dialogs have their own window, so their content must call `HideSystemBarsInDialog()`, or the bars come back while they are open. The normal `statusBarsPadding()` / `navigationBarsPadding()` drop to zero, so screens use `topBarPadding()` / `bottomBarPadding()` / `barsPadding()` from `ui/Insets.kt`. These keep the bars' space and stay clear of camera cutouts.

**`GameContext`** is the only thing a game receives: `players`, `onExit`, `sfx` (sound + haptics) and `prefs`. Games keep their state in local `remember` state. There are no ViewModels.

**Three families of games, each with its own shared kit:**
- *Action / simultaneous* (`games/arcade/`, plus the "everyone at once" brain games): `ui/Widgets.kt` `PlayerZones` splits the screen into one zone per player. Zones facing the far side of the table are rotated 180°, and touch coordinates arrive in each zone's own upright system. The seat order is non-obvious and documented on `PlayerZones`. Player `i` always uses `PlayerColors[i]`. Use `Modifier.onTouchDown` (`ArcadeKit.kt`) instead of `clickable` so that presses register on finger-down and several fingers work at once. Real-time games drive physics with `GameLoop` (`ui/Overlays.kt`), which hands a `dt` capped at 50 ms to `onFrame`. `PinballEngine.kt` holds the pinball physics, kept separate from its UI. `FloatingExit` places the back button at the one screen spot no zone needs.
  "Taktfieber" (`TileGame.kt`) is the rhythm game; its rules (tiles from notes, hit windows, hearts) are in `TileEngine.kt`, free of Android and UI. All its times are seconds of music *as heard*, which `MusicPlayer.time()` derives from the audio timestamps; never use a frame clock there.
- *Brain / turn-based* (`games/brain/`): `BrainKit.kt` has the shared `ZonePhase`, winner titles and score entries. Tic-Tac-Toe and four-in-a-row have computer opponents with three difficulty levels; four-in-a-row uses minimax.
- *Party / pass-the-phone* (`games/party/`): `ui/PartyKit.kt` has `PlayerNamesSetup` (names are remembered across games via `Prefs.playerNames`) and `PassScreen`, a curtain that keeps the next player from peeking. `PartyCommon.kt` has `ShuffleDeck` (no repeats until the list is exhausted), timer bars, the ranking and the winner screen. Word, question and card content lives in separate `*Words.kt` / `*Decks.kt` / `*Cards.kt` / `*Categories.kt` files. "Wer bin ich?" (`WhoAmI.kt`) is only a different deck and intro for the generic tilt-controlled forehead game in `Charades.kt`.

**Shared UI** (`ui/`): `Theme.kt` defines the `Jux` palette, `PlayerColors` (with German colour names, used in texts like "Rot gewinnt!") and the Fredoka / Luckiest Guy fonts. `Overlays.kt` has `Countdown`, `ResultOverlay` + `Confetti`, `GameLoop` and `rememberTimerProgress`. `Widgets.kt` has `ChunkyButton`, `Pill`, `GameScreen` (the standard top-bar frame for turn-based and party games) and `ScoreChip`.

**Sound** (`core/Sfx.kt`): there are no audio assets. Each `Sound` enum entry is synthesised into a WAV in the cache dir on first launch and played through `SoundPool`. The file name carries a version suffix (`_v1`), so bump it after changing a synth so old cached WAVs get regenerated. `sfx.play()` / `sfx.buzz()` already respect the sound and vibration settings.

**Music** (`music/`, for Taktfieber): computed live, no assets. `Synth.kt` (instruments, from the sister app Snyda), `Songs.kt` (songs in a small text notation that is checked when the list loads: every bar has 16 sixteenths), `Piece.kt` (songs and the endless generator as a stream of bars), `Band.kt` (accompaniment patterns per style, layered by energy), `MusicPlayer.kt` (mixing and low-latency output). The tune is not part of the backing: each tile plays its own notes. Everything except `MusicPlayer.kt` runs on a plain JVM, so songs can be rendered to WAV off the device. A new song is just another entry in `Songs`; only use melodies that are in the public domain.

**Persistence** (`core/Prefs.kt`): a single SharedPreferences file `juxbox`, holding settings, remembered player names, the last player count per game, recently played games and free-form keys for highscores and per-game options (convention: `best_<game>`, `<gameId>_<option>`).

**Device features:** some party and arcade games use the gravity/accelerometer sensor (tilt answers, shake to nudge the pinball), and Werwolf uses Android `TextToSpeech` to narrate.

**Licenses screen** (`ui/Licenses.kt`): the list of fonts and libraries is maintained by hand in `COMPONENTS`, with license texts in `res/raw`. Add an entry whenever you add a dependency or a font.

## Store assets

`store/` holds the Play listing (`listing.md`, de-DE only), the icon and feature graphic (sources in `store/src/`) and screenshots. `store/frame.sh screens/raw/x.png "Caption"` frames a raw emulator screenshot into a 1080×1920 store image. It needs headless Google Chrome and ImageMagick.
