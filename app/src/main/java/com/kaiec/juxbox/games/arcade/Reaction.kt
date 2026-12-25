package com.kaiec.juxbox.games.arcade

import com.kaiec.juxbox.R
import com.kaiec.juxbox.core.tr
import com.kaiec.juxbox.ui.topBarPadding
import com.kaiec.juxbox.ui.bottomBarPadding
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaiec.juxbox.core.GameContext
import com.kaiec.juxbox.core.Sound
import com.kaiec.juxbox.ui.BigLabel
import com.kaiec.juxbox.ui.Countdown
import com.kaiec.juxbox.ui.FloatingExit
import com.kaiec.juxbox.ui.Jux
import com.kaiec.juxbox.ui.PlayerColors
import com.kaiec.juxbox.ui.PlayerZones
import com.kaiec.juxbox.ui.ResultOverlay
import com.kaiec.juxbox.ui.ScoreChip
import kotlinx.coroutines.delay
import kotlin.random.Random

private enum class RPhase { COUNTDOWN, WAIT, DECOY, GO, RESULT, OVER }

private const val TARGET = 5
private const val SOLO_TRIES = 5

private class ReactionState(val players: Int) {
    var phase by mutableStateOf(RPhase.COUNTDOWN)
    var round by mutableIntStateOf(0)
    var decoyColor by mutableStateOf(Jux.Sun)
    var goAt = 0L
    var winner by mutableIntStateOf(-1)
    var winnerMs by mutableIntStateOf(0)
    val scores = mutableStateListOf<Int>().apply { repeat(players) { add(0) } }
    val messages = mutableStateListOf<String?>().apply { repeat(players) { add(null) } }
    val locked = BooleanArray(players)
    val times = mutableStateListOf<Int>() // solo mode

    fun nextRound() {
        for (i in 0 until players) { messages[i] = null; locked[i] = false }
        winner = -1
        round++
    }

    fun reset() {
        for (i in 0 until players) scores[i] = 0
        times.clear()
        phase = RPhase.COUNTDOWN
        nextRound()
    }
}

@Composable
fun ReactionGame(ctx: GameContext) {
    val n = ctx.players.coerceIn(1, 4)
    val st = remember { ReactionState(n) }
    val solo = n == 1

    // Drives one round: wait a random time (sometimes with a fake-out colour), then go green.
    LaunchedEffect(st.round, st.phase == RPhase.COUNTDOWN) {
        if (st.phase == RPhase.COUNTDOWN || st.phase == RPhase.OVER) return@LaunchedEffect
        if (st.messages.any { it != null }) { // show "zu früh" a moment before restarting
            delay(1000)
            for (i in 0 until n) st.messages[i] = null
        }
        st.phase = RPhase.WAIT
        val wait = Random.nextLong(1500, 4200)
        if (!solo && Random.nextFloat() < 0.35f) {
            val before = Random.nextLong(500, wait - 600)
            delay(before)
            st.decoyColor = listOf(Jux.Sun, Jux.Sky, Jux.Coral, Jux.Grape).random()
            st.phase = RPhase.DECOY
            delay(550)
            st.phase = RPhase.WAIT
            delay(wait - before - 550 + 400)
        } else {
            delay(wait)
        }
        st.phase = RPhase.GO
        st.goAt = System.nanoTime()
        ctx.sfx.play(Sound.GO, 0.6f)
        delay(3000)
        if (st.phase == RPhase.GO) { // nobody pressed
            st.phase = RPhase.RESULT
            for (i in 0 until n) st.messages[i] = tr(R.string.too_slow)
            delay(1300)
            st.nextRound()
        }
    }

    fun tap(p: Int) {
        when (st.phase) {
            RPhase.WAIT, RPhase.DECOY -> {
                if (st.locked[p]) return
                st.locked[p] = true
                if (!solo) st.scores[p] = maxOf(0, st.scores[p] - 1)
                st.messages[p] = if (solo) tr(R.string.too_early) else tr(R.string.too_early_minus)
                ctx.sfx.play(Sound.BAD); ctx.sfx.buzz(120)
                if (solo || st.locked.all { it }) {
                    // everyone jumped the gun → restart this round
                    st.phase = RPhase.RESULT
                    st.winner = -1
                    st.locked.fill(false)
                    st.round++
                }
            }
            RPhase.GO -> {
                if (st.locked[p]) return
                val ms = ((System.nanoTime() - st.goAt) / 1_000_000).toInt()
                st.winner = p; st.winnerMs = ms
                st.phase = RPhase.RESULT
                ctx.sfx.play(Sound.GOOD); ctx.sfx.buzz(40)
                if (solo) {
                    st.times.add(ms)
                    st.messages[0] = "$ms ms"
                } else {
                    st.scores[p]++
                    for (i in 0 until n) st.messages[i] = if (i == p) "+1  ⚡ $ms ms" else tr(R.string.x_was_faster, PlayerColors.name(p))
                }
            }
            else -> {}
        }
    }

    // After a result, go on (or end the game).
    LaunchedEffect(st.phase, st.winner) {
        if (st.phase != RPhase.RESULT || st.winner < 0) return@LaunchedEffect
        delay(1400)
        val over = if (solo) st.times.size >= SOLO_TRIES else st.scores.any { it >= TARGET }
        if (over) {
            st.phase = RPhase.OVER
            if (solo) {
                val avg = st.times.average().toInt()
                val best = ctx.prefs.getInt("best_reaction_ms", 0)
                if (best == 0 || avg < best) ctx.prefs.putInt("best_reaction_ms", avg)
            }
        } else st.nextRound()
    }

    Box(Modifier.fillMaxSize().background(Jux.Bg2).topBarPadding().bottomBarPadding()) {
        PlayerZones(n, Modifier.padding(6.dp)) { p ->
            ReactionZone(st, p, solo) { tap(p) }
        }
        FloatingExit(ctx.onExit)

        if (st.phase == RPhase.COUNTDOWN) {
            Countdown(ctx.sfx, onDone = { st.phase = RPhase.WAIT; st.nextRound() }, mirrored = n >= 2)
        }
        if (st.phase == RPhase.OVER) {
            if (solo) {
                val avg = st.times.average().toInt()
                val best = ctx.prefs.getInt("best_reaction_ms", avg)
                ResultOverlay(
                    "Ø $avg ms", Jux.Mint, onAgain = st::reset, onExit = ctx.onExit, sfx = ctx.sfx,
                    subtitle = rating(avg) + tr(R.string.best_ms, best),
                    scores = st.times.map { Jux.Muted to "$it" },
                )
            } else {
                val w = st.scores.indices.maxBy { st.scores[it] }
                ResultOverlay(
                    tr(R.string.x_wins, PlayerColors.name(w)), PlayerColors[w], onAgain = st::reset, onExit = ctx.onExit,
                    sfx = ctx.sfx, mirrored = n >= 2,
                    scores = st.scores.mapIndexed { i, s -> PlayerColors[i] to "$s" },
                )
            }
        }
    }
}

private fun rating(ms: Int) = when {
    ms < 220 -> tr(R.string.react_1)
    ms < 280 -> tr(R.string.react_2)
    ms < 350 -> tr(R.string.react_3)
    ms < 450 -> tr(R.string.react_4)
    else -> tr(R.string.react_5)
}

@Composable
private fun ReactionZone(st: ReactionState, p: Int, solo: Boolean, onTap: () -> Unit) {
    val pc = PlayerColors[p]
    val target = when (st.phase) {
        RPhase.GO -> Jux.Mint
        RPhase.DECOY -> st.decoyColor
        RPhase.RESULT -> if (st.winner == p) pc else Jux.Surface
        else -> Jux.Surface
    }
    val bg by animateColorAsState(target, tween(if (st.phase == RPhase.GO) 0 else 180), label = "bg")
    val msg = st.messages[p]
    val main = when {
        msg != null -> msg
        st.phase == RPhase.GO -> tr(R.string.now)
        st.phase == RPhase.WAIT || st.phase == RPhase.DECOY -> tr(R.string.wait_green)
        else -> ""
    }
    Box(
        Modifier.fillMaxSize().background(bg).border(4.dp, pc, RoundedCornerShape(18.dp)).onTouchDown { onTap() },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier.align(Alignment.TopStart).padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            if (solo) {
                Text(tr(R.string.try_x_of, minOf(st.times.size + 1, SOLO_TRIES), SOLO_TRIES), style = MaterialTheme.typography.titleMedium, color = Color.White)
            } else {
                ScoreChip(p, st.scores[p], active = true)
                Text("/ $TARGET", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.titleMedium)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                when {
                    msg == tr(R.string.too_early) || msg == tr(R.string.too_early_minus) -> "🙈"
                    msg == tr(R.string.too_slow) -> "🐌"
                    else -> when (st.phase) {
                    RPhase.GO -> "👆"
                    RPhase.DECOY -> "🤨"
                    RPhase.RESULT -> if (st.winner == p) "🏆" else "⏱️"
                    else -> "🚦"
                    }
                },
                fontSize = 54.sp,
            )
            BigLabel(
                main, Modifier.padding(horizontal = 12.dp),
                color = if (st.phase == RPhase.GO || st.phase == RPhase.DECOY) Jux.Bg else Color.White,
                size = if (main.length > 14) 24 else 34,
            )
            if (solo && st.times.isNotEmpty() && st.phase != RPhase.GO) {
                Text(
                    st.times.joinToString("  ·  ") { "$it" }, color = Jux.Muted, textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
    }
}
