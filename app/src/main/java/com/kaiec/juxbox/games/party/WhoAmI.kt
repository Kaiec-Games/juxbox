package com.kaiec.juxbox.games.party

import androidx.compose.runtime.Composable
import com.kaiec.juxbox.core.GameContext

/** "Wer bin ich?" – Stirnraten mechanics with a deck of characters, famous people and roles. */
@Composable
fun WhoAmIGame(ctx: GameContext) = ForeheadGame(
    ctx, title = "Wer bin ich?", emoji = "🎭", decks = WhoAmIDecks, prefKey = "whoami",
    intro = "Halte das Handy quer an deine Stirn. Die anderen sehen, wer du bist, und geben dir Tipps – " +
        "oder du stellst Ja/Nein-Fragen. Wer bin ich?",
)
