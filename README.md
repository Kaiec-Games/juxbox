# Juxbox – Spielesammlung für ein Handy

23 Spiele für 1 bis 20 Spieler an **einem** Android-Handy, komplett offline, ohne Werbung und ohne Datensammlung, auf Deutsch und Englisch. Gedacht für Kinder und Jugendliche: Duelle, bei denen alle gleichzeitig spielen, Knobelspiele und Partyspiele zum Herumreichen.

Welche Spiele es gibt und warum genau diese, steht in [GAMES.md](GAMES.md).

## Spiele

| Action ⚡ | Knobeln 🧠 | Party 🎉 |
|---|---|---|
| Reaktion (1–4) | Tic-Tac-Toe (1–2, Computer) | Imposter (3–20) |
| Tauziehen (2) | Viererreihe (1–2, Computer) | Bombe (2+) |
| Air Hockey (1–2, Computer) | Pärchenjagd (1–4) | Stirnraten (2+, Kippsteuerung) |
| Schlangen (2–4) | Farbfolge (1–4) | Malen & Raten (3+) |
| Hamster hauen (1–4) | Rechenduell (1–4) | Wahrheit oder Pflicht (2+) |
| Flipper (1–4, zu zweit auch als Duell) | Farbchaos (1–4) | Ich hab noch nie … (3+) |
| Taktfieber (1–2, abwechselnd, Duell oder Duett) | | Werwolf (5–20, mit Sprachausgabe) |
| | | Wer bin ich? (2+) |
| | | Buchstabenblitz (2+) |
| | | Fingerwahl (2–8) |

## Build

Voraussetzungen: Android SDK (API 36) und JDK 17 oder 21. Das JDK in Android Studio (Java 25) ist für Gradle 8.13 zu neu.

```sh
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
./gradlew :app:installDebug      # bauen und auf Gerät/Emulator installieren
./gradlew :app:assembleRelease   # Test-Release (mit Debug-Key signiert)
```

Die App fordert keine Internet-Berechtigung an, nur `VIBRATE`.

## Aufbau

| Pfad | Inhalt |
|---|---|
| `core/Games.kt` | Spiele-Registry: Titel, Kategorie, Spielerzahl, Spielanleitung, Einstieg |
| `core/Game.kt` | `GameInfo`, `GameContext` (Spielerzahl, Exit, Sound, Einstellungen) |
| `core/Sfx.kt` | Soundeffekte, beim ersten Start synthetisiert (keine Audiodateien), Vibration |
| `core/Prefs.kt` | Einstellungen, Spielernamen, Rekorde (SharedPreferences) |
| `ui/Theme.kt` | Farben (`Jux`, `PlayerColors`), Schriften (Fredoka, Luckiest Guy) |
| `ui/Widgets.kt` | `ChunkyButton`, `Pill`, `GameScreen`, `PlayerZones` (Bildschirm-Aufteilung für 1–4 Spieler mit gedrehten Feldern) |
| `ui/Overlays.kt` | Countdown, Sieger-Bildschirm mit Konfetti, Game-Loop |
| `ui/PartyKit.kt` | Namenseingabe und „Gib das Handy an …“-Bildschirm |
| `ui/Home.kt` | Startseite, Startblatt mit Anleitung und Spielerzahl, Einstellungen |
| `core/Text.kt`, `res/values*/strings.xml` | Texte auf Englisch (Standard) und Deutsch; Wortlisten je Sprache in `*.kt` und `*En.kt` |
| `music/` | Musik für Taktfieber, live berechnet: Instrumente, Songs, Begleitung, Endlos-Generator, Ausgabe |
| `games/arcade/` | Action-Spiele und Hilfsfunktionen; `PinballEngine.kt` ist die Flipper-Physik (Kugel, Wände, Bumper, Flipper) |
| `games/brain/` | Brett- und Denkspiele (inkl. Computergegner) |
| `games/party/` | Partyspiele und ihre Wort- und Fragenlisten |

Ein neues Spiel braucht nur eine `@Composable fun XyzGame(ctx: GameContext)` und einen Eintrag in `core/Games.kt`.

Die Schriften in `res/font` stammen von Google Fonts: Fredoka (SIL Open Font License 1.1) und Luckiest Guy (Apache 2.0). Die Lizenztexte liegen in `res/raw` und sind in der App unter Einstellungen → Lizenzen abrufbar.

## Lizenz

Copyright © 2026 Kai Eckert

Juxbox ist freie Software: Du kannst sie unter den Bedingungen der GNU General Public License, Version 3 oder (nach deiner Wahl) jeder späteren Version, wie von der Free Software Foundation veröffentlicht, weitergeben und/oder verändern. Den vollständigen Lizenztext findest du in [LICENSE](LICENSE).
