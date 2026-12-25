package com.kaiec.juxbox.games.arcade

import com.kaiec.juxbox.R
import com.kaiec.juxbox.core.tr
import com.kaiec.juxbox.ui.topBarPadding
import com.kaiec.juxbox.ui.bottomBarPadding
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.kaiec.juxbox.core.GameContext
import com.kaiec.juxbox.core.Sound
import com.kaiec.juxbox.ui.Countdown
import com.kaiec.juxbox.ui.FloatingExit
import com.kaiec.juxbox.ui.GameLoop
import com.kaiec.juxbox.ui.Jux
import com.kaiec.juxbox.ui.PlayerColors
import com.kaiec.juxbox.ui.PlayerZones
import com.kaiec.juxbox.ui.ResultOverlay
import com.kaiec.juxbox.ui.ScoreChip
import kotlin.random.Random

private const val DURATION = 30f
private const val HOLES = 9

private enum class MoleType(val emoji: String, val points: Int) {
    MOLE("🐹", 1), GOLD("🐹", 2), BOMB("💣", -3)
}

private class Pop(val id: Int, val hole: Int, val type: MoleType, val start: Float, val end: Float)

private class MoleState(val players: Int) {
    var running by mutableStateOf(false)
    var over by mutableStateOf(false)
    var time by mutableFloatStateOf(0f)
    var nextSpawn = 0.6f
    var nextId = 0
    val pops = mutableStateListOf<Pop>()
    val scores = mutableStateListOf<Int>().apply { repeat(players) { add(0) } }
    /** pop ids each player has already hit (so every player can hit every mole once). */
    val hits = List(players) { mutableStateListOf<Int>() }

    fun reset() {
        running = false; over = false; time = 0f; nextSpawn = 0.6f
        pops.clear()
        for (i in 0 until players) { scores[i] = 0; hits[i].clear() }
    }

    fun update(dt: Float) {
        time += dt
        pops.removeAll { it.end < time }
        if (time >= DURATION) { running = false; over = true; return }
        if (time >= nextSpawn) {
            val busy = pops.map { it.hole }.toSet()
            val free = (0 until HOLES).filter { it !in busy }
            if (free.isNotEmpty() && pops.size < 4) {
                val r = Random.nextFloat()
                val type = when { r < 0.12f -> MoleType.GOLD; r < 0.28f -> MoleType.BOMB; else -> MoleType.MOLE }
                val progress = time / DURATION // gets faster over time
                val life = (1.25f - 0.5f * progress) * (if (type == MoleType.GOLD) 0.75f else 1f)
                pops += Pop(nextId++, free.random(), type, time, time + life)
            }
            nextSpawn = time + Random.nextFloat() * 0.35f + 0.55f - 0.25f * (time / DURATION)
        }
    }
}

@Composable
fun MolesGame(ctx: GameContext) {
    val n = ctx.players.coerceIn(1, 4)
    val st = remember { MoleState(n) }

    GameLoop(st.running) { dt -> st.update(dt) }

    fun hit(p: Int, pop: Pop) {
        if (!st.running || pop.id in st.hits[p]) return
        st.hits[p] += pop.id
        st.scores[p] = maxOf(0, st.scores[p] + pop.type.points)
        if (pop.type == MoleType.BOMB) { ctx.sfx.play(Sound.BOOM, 0.6f); ctx.sfx.buzz(150) }
        else { ctx.sfx.play(Sound.POP, 0.8f, if (pop.type == MoleType.GOLD) 1.4f else 1f); ctx.sfx.buzz(20) }
    }

    Box(Modifier.fillMaxSize().background(Jux.Bg2).topBarPadding().bottomBarPadding()) {
        PlayerZones(n, Modifier.padding(6.dp)) { p -> MoleZone(st, p) { pop -> hit(p, pop) } }
        FloatingExit(ctx.onExit)

        if (!st.running && !st.over) Countdown(ctx.sfx, onDone = { st.running = true }, mirrored = n >= 2)
        if (st.over) {
            if (n == 1) {
                val s = st.scores[0]
                // read the old record once per game end – a recomposition must not flip "Neuer Rekord" to "Rekord: s"
                val best = remember { ctx.prefs.getInt("best_moles", 0).also { if (s > it) ctx.prefs.putInt("best_moles", s) } }
                ResultOverlay(
                    tr(R.string.score_big, s), Jux.Sun, onAgain = st::reset, onExit = ctx.onExit, sfx = ctx.sfx,
                    subtitle = if (s > best) tr(R.string.new_record) else tr(R.string.record_x, best),
                )
            } else {
                val top = st.scores.max()
                val winners = st.scores.indices.filter { st.scores[it] == top }
                ResultOverlay(
                    if (winners.size > 1) tr(R.string.draw) else tr(R.string.x_wins, PlayerColors.name(winners[0])),
                    if (winners.size > 1) Color.White else PlayerColors[winners[0]],
                    onAgain = st::reset, onExit = ctx.onExit, sfx = ctx.sfx, mirrored = n >= 2,
                    scores = st.scores.mapIndexed { i, s -> PlayerColors[i] to "$s" },
                )
            }
        }
    }
}

@Composable
private fun MoleZone(st: MoleState, p: Int, onHit: (Pop) -> Unit) {
    val c = PlayerColors[p]
    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF3E8E41), Color(0xFF2D6A31))))
            .border(4.dp, c, RoundedCornerShape(18.dp))
            .padding(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ScoreChip(p, st.scores[p], active = true)
            Box(Modifier.weight(1f))
            val left = (DURATION - st.time).coerceAtLeast(0f)
            Text(
                "⏱ ${left.toInt() + if (st.running) 1 else 0}",
                color = if (left < 5f) Jux.Sun else Color.White, style = MaterialTheme.typography.titleLarge,
            )
        }
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val hole = min(maxWidth / 3, maxHeight / 3) - 8.dp
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (r in 0 until 3) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (col in 0 until 3) {
                        val h = r * 3 + col
                        val pop = st.pops.firstOrNull { it.hole == h }
                        Hole(pop, pop != null && pop.id in st.hits[p], Modifier.size(hole), (hole.value * 0.62f).coerceIn(20f, 44f)) { pop?.let(onHit) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Hole(pop: Pop?, hit: Boolean, modifier: Modifier, emojiSp: Float, onTap: () -> Unit) {
    var lastPop by remember { mutableStateOf<Pop?>(null) }
    if (pop != null) lastPop = pop
    val shown = lastPop
    val up by animateFloatAsState(if (pop != null && !hit) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 700f), label = "up")
    Box(modifier.aspectRatio(1f).onTouchDown(pop?.id ?: -1) { onTap() }, contentAlignment = Alignment.Center) {
        // hole
        Box(
            Modifier.fillMaxWidth(0.9f).aspectRatio(1.8f).align(Alignment.BottomCenter)
                .clip(CircleShape).background(Color(0xFF3B2A1A))
        )
        if (shown != null) {
            if (shown.type == MoleType.GOLD && up > 0.05f) {
                Box(Modifier.fillMaxSize(0.82f).scale(up).clip(CircleShape).background(Jux.Sun.copy(alpha = 0.55f)))
            }
            Text(
                shown.type.emoji, fontSize = emojiSp.sp,
                modifier = Modifier.offset(y = (-8).dp + 26.dp * (1f - up)).scale(0.4f + 0.6f * up).alpha(up.coerceIn(0f, 1f)),
            )
        }
        if (hit && pop != null) {
            Text(
                if (pop.type == MoleType.BOMB) "💥" else if (pop.type == MoleType.GOLD) "+2" else "+1",
                fontSize = 30.sp, color = Color.White, style = MaterialTheme.typography.headlineMedium,
            )
        }
    }
}
