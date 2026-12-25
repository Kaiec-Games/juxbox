package com.kaiec.juxbox.games.party

import com.kaiec.juxbox.R
import com.kaiec.juxbox.core.tr
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaiec.juxbox.core.Sfx
import com.kaiec.juxbox.core.Sound
import com.kaiec.juxbox.ui.BigLabel
import com.kaiec.juxbox.ui.ChunkyButton
import com.kaiec.juxbox.ui.Confetti
import com.kaiec.juxbox.ui.Gap
import com.kaiec.juxbox.ui.Jux
import com.kaiec.juxbox.ui.Pill
import com.kaiec.juxbox.ui.PlayerColors

/** Shuffle bag: hands out the items in random order without repeats until all were used. */
class ShuffleDeck<T>(items: List<T>) {
    private val all = items.distinct()
    private val bag = ArrayDeque<T>()
    private var last: T? = null

    fun next(): T {
        if (bag.isEmpty()) {
            bag.addAll(all.shuffled())
            // never show the same card twice in a row across a reshuffle
            if (all.size > 1 && bag.first() == last) bag.addLast(bag.removeFirst())
        }
        return bag.removeFirst().also { last = it }
    }
}

/** "Hund, Katze, Maus" → list of trimmed entries. */
internal fun commaList(s: String): List<String> = s.split(',').map { it.trim() }.filter { it.isNotEmpty() }

/** One entry per non-empty line. */
internal fun lineList(s: String): List<String> = s.lines().map { it.trim() }.filter { it.isNotEmpty() }

/** Small caption above a group of options. */
@Composable
internal fun PartyLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, color = Jux.Muted, style = MaterialTheme.typography.labelLarge)
}

/** Horizontally scrollable row of single-choice pills (compact, for setup screens). */
@Composable
internal fun <T> PartyPillRow(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Jux.Sun,
    enabled: (T) -> Boolean = { true },
) {
    Row(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (o in options) {
            val on = enabled(o)
            Pill(
                label(o), o == selected && on, { if (on) onSelect(o) },
                if (on) Modifier else Modifier.alpha(0.35f),
                color = color,
            )
        }
    }
}

/** Thin rounded progress bar for turn timers (1 = full, 0 = empty). */
@Composable
internal fun PartyTimerBar(progress: Float, modifier: Modifier = Modifier, color: Color = Jux.Sky) {
    val p = progress.coerceIn(0f, 1f)
    val c = if (p < 0.2f) Jux.Coral else color
    BoxWithConstraints(modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(50)).background(Jux.Surface)) {
        Box(Modifier.fillMaxHeight().width(maxWidth * p).clip(RoundedCornerShape(50)).background(c))
    }
}

/** Ranking list: rank medal, colour dot, name and score. */
@Composable
internal fun PartyRanking(
    names: List<String>,
    scores: List<Int>,
    unit: String,
    modifier: Modifier = Modifier,
) {
    val order = names.indices.sortedWith(compareByDescending<Int> { scores.getOrElse(it) { 0 } }.thenBy { it })
    val best = scores.maxOrNull() ?: 0
    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(order) { i ->
            val s = scores.getOrElse(i) { 0 }
            val rank = order.count { scores.getOrElse(it) { 0 } > s } + 1
            val medal = when {
                s == 0 && best > 0 -> "  "
                rank == 1 -> "🥇"
                rank == 2 -> "🥈"
                rank == 3 -> "🥉"
                else -> "  "
            }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                    .background(if (s == best && best > 0) PlayerColors[i].copy(alpha = 0.25f) else Jux.Surface)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(medal, fontSize = 24.sp, modifier = Modifier.width(36.dp))
                Box(Modifier.size(14.dp).clip(CircleShape).background(PlayerColors[i]))
                Spacer(Modifier.width(10.dp))
                Text(
                    names[i], style = MaterialTheme.typography.titleMedium, color = Color.White,
                    modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text("$s", style = MaterialTheme.typography.headlineSmall, color = PlayerColors[i])
                Spacer(Modifier.width(6.dp))
                Text(unit, style = MaterialTheme.typography.bodyMedium, color = Jux.Muted)
            }
        }
    }
}

/** Final screen with winner headline, ranking, confetti and Nochmal / Beenden. */
@Composable
internal fun PartyWinnerScreen(
    names: List<String>,
    scores: List<Int>,
    unit: String,
    sfx: Sfx,
    onAgain: () -> Unit,
    onExit: () -> Unit,
    againLabel: String = tr(R.string.again),
) {
    val best = scores.maxOrNull() ?: 0
    val winners = names.indices.filter { scores.getOrElse(it) { 0 } == best }
    val pop = remember { Animatable(0.3f) }
    LaunchedEffect(Unit) {
        sfx.play(Sound.WIN)
        sfx.buzz(120)
        pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 300f))
    }
    Box(Modifier.fillMaxSize()) {
        if (best > 0) Confetti()
        Column(
            Modifier.fillMaxSize().padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Gap(8.dp)
            Text(if (best > 0) "🏆" else "🤷", fontSize = 64.sp, modifier = Modifier.scale(pop.value))
            when {
                best == 0 -> BigLabel(tr(R.string.nobody_scored), color = Jux.Sun, size = 34)
                winners.size == 1 -> {
                    BigLabel(names[winners[0]], Modifier.scale(pop.value), PlayerColors[winners[0]], 46)
                    BigLabel(tr(R.string.wins), color = Jux.Sun, size = 30)
                }
                else -> {
                    BigLabel(tr(R.string.draw), Modifier.scale(pop.value), Jux.Sun, 40)
                    Text(
                        winners.joinToString(" & ") { names[it] }, color = Jux.Muted,
                        style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
                    )
                }
            }
            Gap(14.dp)
            PartyRanking(names, scores, unit, Modifier.weight(1f).fillMaxWidth())
            Gap(10.dp)
            ChunkyButton(againLabel, onAgain, Modifier.fillMaxWidth(), color = Jux.Mint, emoji = "🔁")
            Gap(6.dp)
            ChunkyButton(tr(R.string.quit), onExit, Modifier.fillMaxWidth(), color = Jux.Surface3, emoji = "🏠")
            Gap(12.dp)
        }
    }
}

/** Keeps the display awake while this is in the composition (rounds without touches). */
@Composable
internal fun PartyKeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}
