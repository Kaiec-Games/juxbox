package com.kaiec.juxbox.core

import com.kaiec.juxbox.R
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
        "reaction", R.string.g_reaction, "🚦", R.string.g_reaction_tag,
        Category.DUEL, Jux.Mint, 1..4, "1–4",
        R.string.g_reaction_how,
        content = { ReactionGame(it) },
    ),
    GameInfo(
        "tug", R.string.g_tug, "🪢", R.string.g_tug_tag,
        Category.DUEL, Jux.Orange, 2..2, "2",
        R.string.g_tug_how,
        content = { TugGame(it) },
    ),
    GameInfo(
        "hockey", R.string.g_hockey, "🏒", R.string.g_hockey_tag,
        Category.DUEL, Jux.Sky, 1..2, "1–2",
        R.string.g_hockey_how,
        soloLabel = "vs. 🤖",
        content = { HockeyGame(it) },
    ),
    GameInfo(
        "snakes", R.string.g_snakes, "🐍", R.string.g_snakes_tag,
        Category.DUEL, Jux.Coral, 2..4, "2–4",
        R.string.g_snakes_how,
        content = { SnakesGame(it) },
    ),
    GameInfo(
        "moles", R.string.g_moles, "🐹", R.string.g_moles_tag,
        Category.DUEL, Jux.Sun, 1..4, "1–4",
        R.string.g_moles_how,
        content = { MolesGame(it) },
    ),

    GameInfo(
        "pinball", R.string.g_pinball, "🕹️", R.string.g_pinball_tag,
        Category.DUEL, Jux.Pink, 1..4, "1–4",
        R.string.g_pinball_how,
        content = { PinballGame(it) },
    ),
    GameInfo(
        "tiles", R.string.g_tiles, "🎹", R.string.g_tiles_tag,
        Category.DUEL, Jux.Grape, 1..2, "1–2",
        R.string.g_tiles_how,
        content = { TileGame(it) },
    ),

    // ---- Knobeln: board, memory and quick-thinking games -----------------------------
    GameInfo(
        "tictactoe", R.string.g_tictactoe, "❌", R.string.g_tictactoe_tag,
        Category.BRAIN, Jux.Coral, 1..2, "1–2",
        R.string.g_tictactoe_how,
        soloLabel = "vs. 🤖",
        content = { TicTacToeGame(it) },
    ),
    GameInfo(
        "fourrow", R.string.g_fourrow, "🔴", R.string.g_fourrow_tag,
        Category.BRAIN, Jux.Sky, 1..2, "1–2",
        R.string.g_fourrow_how,
        soloLabel = "vs. 🤖",
        content = { FourRowGame(it) },
    ),
    GameInfo(
        "memory", R.string.g_memory, "🃏", R.string.g_memory_tag,
        Category.BRAIN, Jux.Grape, 1..4, "1–4",
        R.string.g_memory_how,
        content = { MemoryGame(it) },
    ),
    GameInfo(
        "sequence", R.string.g_sequence, "🎵", R.string.g_sequence_tag,
        Category.BRAIN, Jux.Pink, 1..4, "1–4",
        R.string.g_sequence_how,
        content = { SequenceGame(it) },
    ),
    GameInfo(
        "math", R.string.g_math, "➗", R.string.g_math_tag,
        Category.BRAIN, Jux.Sun, 1..4, "1–4",
        R.string.g_math_how,
        content = { MathDuelGame(it) },
    ),
    GameInfo(
        "colors", R.string.g_colors, "🌈", R.string.g_colors_tag,
        Category.BRAIN, Jux.Mint, 1..4, "1–4",
        R.string.g_colors_how,
        content = { ColorChaosGame(it) },
    ),

    // ---- Party: pass the phone around -------------------------------------------------
    GameInfo(
        "imposter", R.string.g_imposter, "🕵️", R.string.g_imposter_tag,
        Category.PARTY, Jux.Coral, null, "3–20",
        R.string.g_imposter_how,
        content = { ImposterGame(it) },
    ),
    GameInfo(
        "werewolf", R.string.g_werewolf, "🐺", R.string.g_werewolf_tag,
        Category.PARTY, Jux.Grape, null, "5–20",
        R.string.g_werewolf_how,
        content = { WerewolfGame(it) },
    ),
    GameInfo(
        "bomb", R.string.g_bomb, "💣", R.string.g_bomb_tag,
        Category.PARTY, Jux.Orange, null, "2+",
        R.string.g_bomb_how,
        content = { BombGame(it) },
    ),
    GameInfo(
        "charades", R.string.g_charades, "🤔", R.string.g_charades_tag,
        Category.PARTY, Jux.Pink, null, "2+",
        R.string.g_charades_how,
        content = { CharadesGame(it) },
    ),
    GameInfo(
        "whoami", R.string.g_whoami, "🎭", R.string.g_whoami_tag,
        Category.PARTY, Jux.Sun, null, "2+",
        R.string.g_whoami_how,
        content = { WhoAmIGame(it) },
    ),
    GameInfo(
        "sketch", R.string.g_sketch, "🎨", R.string.g_sketch_tag,
        Category.PARTY, Jux.Sky, null, "3+",
        R.string.g_sketch_how,
        content = { SketchGame(it) },
    ),
    GameInfo(
        "truthdare", R.string.g_truthdare, "😇", R.string.g_truthdare_tag,
        Category.PARTY, Jux.Grape, null, "2+",
        R.string.g_truthdare_how,
        content = { TruthDareGame(it) },
    ),
    GameInfo(
        "neverhave", R.string.g_neverhave, "🙋", R.string.g_neverhave_tag,
        Category.PARTY, Jux.Mint, null, "3+",
        R.string.g_neverhave_how,
        content = { NeverHaveGame(it) },
    ),
    GameInfo(
        "letters", R.string.g_letters, "🔤", R.string.g_letters_tag,
        Category.PARTY, Jux.Sun, null, "2+",
        R.string.g_letters_how,
        content = { LetterBlitzGame(it) },
    ),
    GameInfo(
        "fingerpick", R.string.g_fingerpick, "👆", R.string.g_fingerpick_tag,
        Category.PARTY, Jux.Coral, null, "2–8",
        R.string.g_fingerpick_how,
        content = { FingerPickGame(it) },
    ),
)
