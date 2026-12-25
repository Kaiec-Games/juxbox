package com.kaiec.juxbox.games.brain

import com.kaiec.juxbox.R
import com.kaiec.juxbox.core.tr
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaiec.juxbox.ui.Display
import com.kaiec.juxbox.ui.Jux
import com.kaiec.juxbox.ui.PlayerColors
import com.kaiec.juxbox.ui.luminance
import kotlinx.coroutines.launch

/** Phases shared by the "everyone at once" games (Rechenduell, Farbchaos). */
internal enum class ZonePhase { COUNTDOWN, PLAY, OVER }

/** Coloured squares that match the player colours Rot / Blau / Grün / Gelb. */
internal val PlayerSquares = listOf("🟥", "🟦", "🟩", "🟨")

internal fun playerSquare(i: Int) = PlayerSquares[i % PlayerSquares.size]

/** Readable text colour on top of [c]. */
internal fun textOn(c: Color): Color = if (c.luminance() > 0.55f) Jux.Bg else Color.White

/** Scoreboard entries for [com.kaiec.juxbox.ui.ResultOverlay]. */
internal fun scoreEntries(scores: List<Int>): List<Pair<Color, String>> =
    scores.mapIndexed { i, s -> PlayerColors[i] to "${playerSquare(i)} $s" }

/** "Rot gewinnt! 🏆" or "Rot & Blau gewinnen! 🏆" for ties. */
internal fun winnersTitle(winners: List<Int>): String = when (winners.size) {
    0 -> tr(R.string.draw_hands)
    1 -> tr(R.string.x_wins_cup, PlayerColors.name(winners[0]))
    else -> {
        val names = winners.map { PlayerColors.name(it) }
        names.dropLast(1).joinToString(", ") + " & " + names.last() + tr(R.string.win_cup_suffix)
    }
}

/** 83 s → "1:23". */
internal fun formatTime(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)

/**
 * Fires on finger-DOWN instead of release (fairer and snappier for racing games) and squishes the
 * element a little. Works with several fingers on different elements at the same time.
 */
@Composable
internal fun Modifier.pressDown(enabled: Boolean = true, onPress: () -> Unit): Modifier {
    val action by rememberUpdatedState(onPress)
    val isEnabled by rememberUpdatedState(enabled)
    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    return this
        .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown()
                if (!isEnabled) return@awaitEachGesture
                down.consume()
                action()
                scope.launch { scale.animateTo(0.9f, spring(stiffness = 1400f)) }
                waitForUpOrCancellation()
                scope.launch { scale.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 500f)) }
            }
        }
}

/** Player name + score badge; the active player is filled with their colour and slightly bigger. */
@Composable
internal fun PlayerBadge(
    player: Int,
    score: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    label: String = PlayerColors.name(player),
    dimmed: Boolean = false,
) {
    val c = PlayerColors[player]
    val s by animateFloatAsState(if (active) 1.08f else 1f, spring(dampingRatio = 0.45f), label = "badge")
    Row(
        modifier
            .graphicsLayer { scaleX = s; scaleY = s; alpha = if (dimmed) 0.35f else 1f }
            .clip(RoundedCornerShape(50))
            .background(if (active) c else c.copy(alpha = 0.18f))
            .border(3.dp, if (active) Color.White else Color.Transparent, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label, color = if (active) textOn(c) else c, maxLines = 1,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        )
        Spacer(Modifier.width(8.dp))
        Text(score, color = if (active) textOn(c) else Color.White, fontFamily = Display, fontSize = 22.sp, maxLines = 1)
    }
}

/** Horizontal shrinking time bar (progress 1 → 0). */
@Composable
internal fun TimeBar(progress: Float, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.3f)),
    ) {
        Box(
            Modifier.fillMaxHeight().fillMaxWidth(progress.coerceIn(0f, 1f))
                .clip(RoundedCornerShape(50))
                .background(if (progress < 0.25f) Jux.Coral else color),
        )
    }
}

/** Small label + big number, e.g. "⏱️ Zeit / 1:23". */
@Composable
internal fun StatBlock(label: String, value: String, modifier: Modifier = Modifier, color: Color = Color.White) {
    androidx.compose.foundation.layout.Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Jux.Muted, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        Text(value, fontFamily = Display, fontSize = 26.sp, color = color, maxLines = 1)
    }
}
