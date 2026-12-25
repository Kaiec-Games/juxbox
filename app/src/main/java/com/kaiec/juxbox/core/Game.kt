package com.kaiec.juxbox.core

import com.kaiec.juxbox.R
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class Category(@StringRes private val labelId: Int, val emoji: String) {
    DUEL(R.string.cat_action, "⚡"),
    BRAIN(R.string.cat_brain, "🧠"),
    PARTY(R.string.cat_party, "🎉");

    val label get() = tr(labelId)
}

/**
 * Everything a game screen gets from the app.
 *
 * @param players number of players chosen in the start sheet. For games that set
 *   [GameInfo.players] to null (party games that manage their own setup) this is 0.
 *   Player i (0-based) always uses colour `PlayerColors[i]`.
 *   For games that allow 1 player against the computer, `players == 1` means "vs. KI".
 * @param onExit go back to the game list.
 */
class GameContext(
    val players: Int,
    val onExit: () -> Unit,
    val sfx: Sfx,
    val prefs: Prefs,
)

class GameInfo(
    val id: String,
    @StringRes private val titleId: Int,
    val emoji: String,
    @StringRes private val taglineId: Int,
    val category: Category,
    val color: Color,
    /** Allowed player counts for the picker in the start sheet, or null if the game sets up players itself. */
    val players: IntRange?,
    /** Short label for the tile, e.g. "2–4" or "3+". */
    val playersLabel: String,
    /** How-to-play text shown in the start sheet (2-5 short sentences). */
    @StringRes private val howToId: Int,
    /** Label for "1 player" in the picker when 1 means "against the computer". */
    val soloLabel: String? = null,
    val content: @Composable (GameContext) -> Unit,
) {
    val title get() = tr(titleId)
    val tagline get() = tr(taglineId)
    val howTo get() = tr(howToId)
}
