package com.kaiec.juxbox.core

import com.kaiec.juxbox.games.arcade.HockeyGame
import com.kaiec.juxbox.games.arcade.MolesGame
import com.kaiec.juxbox.games.arcade.PinballGame
import com.kaiec.juxbox.games.arcade.ReactionGame
import com.kaiec.juxbox.games.arcade.SnakesGame
import com.kaiec.juxbox.games.arcade.TileGame
import com.kaiec.juxbox.games.arcade.TugGame
import com.kaiec.juxbox.games.brain.ColorChaosGame
import com.kaiec.juxbox.games.brain.FourRowGame
import com.kaiec.juxbox.games.brain.MathDuelGame
import com.kaiec.juxbox.games.brain.MemoryGame
import com.kaiec.juxbox.games.brain.SequenceGame
import com.kaiec.juxbox.games.brain.TicTacToeGame
import com.kaiec.juxbox.games.party.BombGame
import com.kaiec.juxbox.games.party.CharadesGame
import com.kaiec.juxbox.games.party.FingerPickGame
import com.kaiec.juxbox.games.party.ImposterGame
import com.kaiec.juxbox.games.party.LetterBlitzGame
import com.kaiec.juxbox.games.party.NeverHaveGame
import com.kaiec.juxbox.games.party.SketchGame
import com.kaiec.juxbox.games.party.TruthDareGame
import com.kaiec.juxbox.games.party.WerewolfGame
import com.kaiec.juxbox.games.party.WhoAmIGame
import com.kaiec.juxbox.ui.Jux

/** All games, in the order they appear on the home screen (priority order within a category). */
val Games: List<GameInfo> = listOf(
    // ---- Action: everyone plays at the same time on one screen --------------------------
    GameInfo(
        "reaction", "Reaktion", "🚦", "Wer drückt zuerst, wenn's grün wird?",
        Category.DUEL, Jux.Mint, 1..4, "1–4",
        "Jeder hat ein eigenes Feld. Sobald der Bildschirm grün wird, so schnell wie möglich aufs eigene Feld tippen. " +
            "Wer zu früh tippt, kassiert einen Punkt Abzug! Wer zuerst 5 Punkte hat, gewinnt. Allein misst du deine Reaktionszeit.",
        content = { ReactionGame(it) },
    ),
    GameInfo(
        "tug", "Tauziehen", "🪢", "Tippen, tippen, tippen!",
        Category.DUEL, Jux.Orange, 2..2, "2",
        "Tippt so schnell ihr könnt auf eure Hälfte. Jeder Tipp zieht das Seil ein Stück zu euch. " +
            "Wer die Markierung über die eigene Linie zieht, gewinnt.",
        content = { TugGame(it) },
    ),
    GameInfo(
        "hockey", "Air Hockey", "🏒", "Schnelles Puck-Duell",
        Category.DUEL, Jux.Sky, 1..2, "1–2",
        "Zieht euren Schläger mit dem Finger über eure Hälfte und schießt den Puck ins gegnerische Tor. " +
            "Wer zuerst 7 Tore hat, gewinnt. Allein spielst du gegen den Computer.",
        soloLabel = "vs. 🤖",
        content = { HockeyGame(it) },
    ),
    GameInfo(
        "snakes", "Schlangen", "🐍", "Weich aus und schneid den anderen den Weg ab",
        Category.DUEL, Jux.Coral, 2..4, "2–4",
        "Jede Schlange zieht eine Spur hinter sich her. Mit deinen zwei Knöpfen lenkst du nach links oder rechts. " +
            "Wer gegen eine Spur oder den Rand fährt, ist raus. Wer als Letzter übrig ist, bekommt den Punkt – 3 Punkte gewinnen.",
        content = { SnakesGame(it) },
    ),
    GameInfo(
        "moles", "Hamster hauen", "🐹", "Hau die Hamster – aber nicht die Bomben!",
        Category.DUEL, Jux.Sun, 1..4, "1–4",
        "In 30 Sekunden so viele Hamster wie möglich hauen. Jeder spielt auf seinem eigenen Feld. " +
            "Goldene Hamster zählen doppelt, Bomben kosten 3 Punkte.",
        content = { MolesGame(it) },
    ),

    GameInfo(
        "pinball", "Flipper", "🕹️", "Halte die Kugel im Spiel!",
        Category.DUEL, Jux.Pink, 1..4, "1–4",
        "Gedrückt halten und loslassen schießt die Kugel ab. Tippe links oder rechts, um die Flipper zu bewegen – " +
            "Handy schütteln gibt einen Rempler. Triff die Bumper und sammle J-U-X-B-O-X für einen Multiball! " +
            "Mehrere Spieler wechseln sich ab, jeder hat 3 Kugeln. Zu zweit gibt es zusätzlich das Flipper-Duell.",
        content = { PinballGame(it) },
    ),
    GameInfo(
        "tiles", "Taktfieber", "🎹", "Triff die Kacheln und spiel den Song!",
        Category.DUEL, Jux.Grape, 1..2, "1–2",
        "Kacheln fallen im Takt der Musik. Tippe sie an, wenn sie die Linie erreichen – jede spielt ein Stück der Melodie. " +
            "Lange Kacheln hältst du gedrückt. Ein Fehler kostet ein Herz, 25 Treffer am Stück bringen eins zurück. " +
            "Zu zweit spielt ihr abwechselnd, als Duell oder als Duett gegenüber. Mit Ton macht es am meisten Spaß!",
        content = { TileGame(it) },
    ),

    // ---- Knobeln: board, memory and quick-thinking games -----------------------------
    GameInfo(
        "tictactoe", "Tic-Tac-Toe", "❌", "Drei in einer Reihe",
        Category.BRAIN, Jux.Coral, 1..2, "1–2",
        "Abwechselnd ein Zeichen setzen. Wer zuerst drei in einer Reihe hat – waagrecht, senkrecht oder diagonal – gewinnt. " +
            "Allein spielst du gegen den Computer (mit drei Schwierigkeitsstufen).",
        soloLabel = "vs. 🤖",
        content = { TicTacToeGame(it) },
    ),
    GameInfo(
        "fourrow", "Viererreihe", "🔴", "Vier Chips in eine Reihe",
        Category.BRAIN, Jux.Sky, 1..2, "1–2",
        "Werft abwechselnd Chips in eine Spalte – sie fallen nach unten. Wer zuerst vier in einer Reihe hat, gewinnt. " +
            "Allein spielst du gegen den Computer (mit drei Schwierigkeitsstufen).",
        soloLabel = "vs. 🤖",
        content = { FourRowGame(it) },
    ),
    GameInfo(
        "memory", "Pärchenjagd", "🃏", "Finde die Pärchen",
        Category.BRAIN, Jux.Grape, 1..4, "1–4",
        "Deckt abwechselnd zwei Karten auf. Ein Pärchen darfst du behalten und nochmal ziehen. " +
            "Wer am Ende die meisten Pärchen hat, gewinnt. Allein spielst du auf Zeit und Züge.",
        content = { MemoryGame(it) },
    ),
    GameInfo(
        "sequence", "Farbfolge", "🎵", "Merk dir die Reihenfolge",
        Category.BRAIN, Jux.Pink, 1..4, "1–4",
        "Die Farben leuchten in einer Reihenfolge auf – tippe sie genau so nach. Jede Runde kommt eine Farbe dazu. " +
            "Mit mehreren Spielern geht das Handy reihum; wer sich vertippt, ist raus.",
        content = { SequenceGame(it) },
    ),
    GameInfo(
        "math", "Rechenduell", "➗", "Wer rechnet am schnellsten?",
        Category.BRAIN, Jux.Sun, 1..4, "1–4",
        "Alle sehen dieselbe Aufgabe. Tippe in deinem Feld so schnell wie möglich die richtige Lösung. " +
            "Richtig gibt einen Punkt, falsch einen Punkt Abzug. Wer zuerst 10 Punkte hat, gewinnt. " +
            "Allein spielst du 60 Sekunden auf Rekordjagd.",
        content = { MathDuelGame(it) },
    ),
    GameInfo(
        "colors", "Farbchaos", "🌈", "Passt das Wort zur Farbe?",
        Category.BRAIN, Jux.Mint, 1..4, "1–4",
        "Ein Farbwort erscheint in einer Farbe – z. B. ROT in Blau. Tippe nur, wenn Wort und Farbe zusammenpassen! " +
            "Richtig gibt einen Punkt, falsch einen Abzug. Wer zuerst 7 Punkte hat, gewinnt. " +
            "Allein spielst du 60 Sekunden auf Rekordjagd.",
        content = { ColorChaosGame(it) },
    ),

    // ---- Party: pass the phone around -------------------------------------------------
    GameInfo(
        "imposter", "Imposter", "🕵️", "Wer kennt das geheime Wort nicht?",
        Category.PARTY, Jux.Coral, null, "3–20",
        "Alle bekommen dasselbe geheime Wort – nur der Imposter nicht. Reihum sagt jeder ein Wort, das dazu passt, " +
            "ohne es zu verraten. Danach zeigen alle gleichzeitig auf ihren Verdächtigen. Wird der Imposter nicht erwischt, gewinnt " +
            "der Imposter. Wird der Imposter erwischt, gibt es noch eine letzte Chance: Wer das Wort errät, gewinnt trotzdem.",
        content = { ImposterGame(it) },
    ),
    GameInfo(
        "werewolf", "Werwolf", "🐺", "Wer im Dorf ist heimlich ein Werwolf?",
        Category.PARTY, Jux.Grape, null, "5–20",
        "Jeder bekommt heimlich eine Rolle: Dorfbewohner, Werwolf, Seherin, Hexe oder Jäger. Nachts suchen sich die Werwölfe ein Opfer, " +
            "tagsüber stimmt das Dorf ab, wen es rauswirft. Die Spielleitung hält das Handy – die App führt durch jede Nacht und liest auf Wunsch vor.",
        content = { WerewolfGame(it) },
    ),
    GameInfo(
        "bomb", "Bombe", "💣", "Schnell ein Wort – und weitergeben!",
        Category.PARTY, Jux.Orange, null, "2+",
        "Es erscheint eine Kategorie. Wer das Handy hat, sagt einen passenden Begriff und gibt es schnell weiter. " +
            "Niemand weiß, wann die Bombe explodiert – wer sie dann in der Hand hat, verliert die Runde.",
        content = { BombGame(it) },
    ),
    GameInfo(
        "charades", "Stirnraten", "🤔", "Handy an die Stirn – die anderen erklären",
        Category.PARTY, Jux.Pink, null, "2+",
        "Halte das Handy an deine Stirn, sodass die anderen den Begriff sehen. Sie erklären oder spielen ihn vor. " +
            "Erraten? Handy nach unten kippen. Passen? Nach oben kippen. Wie viele schaffst du in 60 Sekunden?",
        content = { CharadesGame(it) },
    ),
    GameInfo(
        "whoami", "Wer bin ich?", "🎭", "Errate, wer auf deiner Stirn steht",
        Category.PARTY, Jux.Sun, null, "2+",
        "Halte das Handy an die Stirn – alle anderen sehen eine Figur oder berühmte Person. Stell Ja/Nein-Fragen " +
            "oder lass sie dir erklären. Erraten? Handy nach unten kippen. Passen? Nach oben kippen. Wie viele schaffst du?",
        content = { WhoAmIGame(it) },
    ),
    GameInfo(
        "sketch", "Malen & Raten", "🎨", "Einer malt, alle raten",
        Category.PARTY, Jux.Sky, null, "3+",
        "Wer dran ist, sieht heimlich einen Begriff und malt ihn auf dem Handy – ohne Buchstaben oder Zahlen. " +
            "Die anderen raten. Wer richtig rät, bekommt einen Punkt, der Maler auch.",
        content = { SketchGame(it) },
    ),
    GameInfo(
        "truthdare", "Wahrheit oder Pflicht", "😇", "Ehrlich antworten oder Aufgabe machen",
        Category.PARTY, Jux.Grape, null, "2+",
        "Reihum wählt jeder Wahrheit oder Pflicht. Bei Wahrheit beantwortest du die Frage ehrlich, " +
            "bei Pflicht machst du die Aufgabe. Alles kinder- und jugendfreundlich!",
        content = { TruthDareGame(it) },
    ),
    GameInfo(
        "neverhave", "Ich hab noch nie …", "🙋", "Wer hat schon mal …?",
        Category.PARTY, Jux.Mint, null, "3+",
        "Alle halten 5 Finger hoch. Eine Aussage wird vorgelesen – wer das schon mal gemacht hat, nimmt einen Finger runter. " +
            "Wer zuerst keine Finger mehr hat, verliert. Oft gibt's dabei lustige Geschichten!",
        content = { NeverHaveGame(it) },
    ),
    GameInfo(
        "letters", "Buchstabenblitz", "🔤", "Kategorie + Buchstabe + Zeit",
        Category.PARTY, Jux.Sun, null, "2+",
        "Es erscheinen eine Kategorie und ein Buchstabe, z. B. „Tier mit B“. Wer zuerst einen passenden Begriff ruft, " +
            "bekommt die Karte. Wer am Ende die meisten Karten hat, gewinnt.",
        content = { LetterBlitzGame(it) },
    ),
    GameInfo(
        "fingerpick", "Fingerwahl", "👆", "Wer fängt an? Das Handy entscheidet",
        Category.PARTY, Jux.Coral, null, "2–8",
        "Alle legen einen Finger aufs Display und lassen ihn liegen. Nach kurzer Zeit wählt Juxbox zufällig einen Finger aus. " +
            "Perfekt, um zu entscheiden, wer anfängt – oder wer abwaschen muss.",
        content = { FingerPickGame(it) },
    ),
)
