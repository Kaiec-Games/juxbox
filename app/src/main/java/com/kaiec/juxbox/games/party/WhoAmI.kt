package com.kaiec.juxbox.games.party

import com.kaiec.juxbox.R
import com.kaiec.juxbox.core.tr
import androidx.compose.runtime.Composable
import com.kaiec.juxbox.core.GameContext

/** "Wer bin ich?" – Stirnraten mechanics with a deck of characters, famous people and roles. */
@Composable
fun WhoAmIGame(ctx: GameContext) = ForeheadGame(
    ctx, title = tr(R.string.g_whoami), emoji = "🎭", decks = WhoAmIDecks, prefKey = "whoami",
    intro = tr(R.string.whoami_intro),
)
