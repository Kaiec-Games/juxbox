package com.kaiec.juxbox.games.arcade

import com.kaiec.juxbox.R
import com.kaiec.juxbox.core.tr
import com.kaiec.juxbox.ui.topBarPadding
import com.kaiec.juxbox.ui.bottomBarPadding
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaiec.juxbox.core.GameContext
import com.kaiec.juxbox.core.Sound
import com.kaiec.juxbox.ui.BigLabel
import com.kaiec.juxbox.ui.Countdown
import com.kaiec.juxbox.ui.FloatingExit
import com.kaiec.juxbox.ui.GameLoop
import com.kaiec.juxbox.ui.Jux
import com.kaiec.juxbox.ui.PlayerColors
import com.kaiec.juxbox.ui.ResultOverlay
import com.kaiec.juxbox.ui.shade
import kotlinx.coroutines.delay

private const val COLS = 34
private const val POINTS_TO_WIN = 3
private val DX = intArrayOf(0, 1, 0, -1) // up, right, down, left
private val DY = intArrayOf(-1, 0, 1, 0)

private enum class SPhase { COUNTDOWN, RUN, ROUND_END, OVER }

private class Snake(val id: Int) {
    var x = 0; var y = 0; var dir = 0
    var alive = true
    val turns = ArrayDeque<Int>() // queued relative turns: -1 left, +1 right
}

private class Arena(val players: Int) {
    var rows = 60
    var grid = IntArray(COLS * rows) { -1 }
    val snakes = List(players) { Snake(it) }
    var tickLen = 0.11f
    var acc = 0f

    fun reset(rows: Int) {
        this.rows = rows
        grid = IntArray(COLS * rows) { -1 }
        tickLen = 0.11f; acc = 0f
        // seat positions (see PlayerZones): 0 bottom-left, 1 top-right, 2 bottom-right, 3 top-left
        val starts = if (players == 2) listOf(0.32f to 0.88f, 0.68f to 0.12f)
        // staggered columns so opposite snakes don't drive head-on into each other
        else listOf(0.2f to 0.88f, 0.8f to 0.12f, 0.7f to 0.88f, 0.3f to 0.12f)
        for (s in snakes) {
            val (fx, fy) = starts[s.id]
            s.x = (fx * COLS).toInt(); s.y = (fy * rows).toInt()
            s.dir = if (fy > 0.5f) 0 else 2
            s.alive = true
            s.turns.clear()
            grid[s.y * COLS + s.x] = s.id
        }
    }

    /** One movement step. Returns the ids that crashed in this step. */
    fun tick(): List<Int> {
        val alive = snakes.filter { it.alive }
        for (s in alive) s.turns.removeFirstOrNull()?.let { s.dir = (s.dir + it + 4) % 4 }
        val next = alive.associateWith { (it.x + DX[it.dir]) to (it.y + DY[it.dir]) }
        val crashed = HashSet<Int>()
        for ((s, pos) in next) {
            val (nx, ny) = pos
            if (nx !in 0 until COLS || ny !in 0 until rows || grid[ny * COLS + nx] != -1) crashed += s.id
            if (next.any { (o, op) -> o !== s && op == pos }) crashed += s.id // head-on into the same cell
        }
        for ((s, pos) in next) {
            if (s.id in crashed) { s.alive = false; continue }
            s.x = pos.first; s.y = pos.second
            grid[s.y * COLS + s.x] = s.id
        }
        tickLen = maxOf(0.055f, tickLen * 0.997f)
        return crashed.toList()
    }
}

@Composable
fun SnakesGame(ctx: GameContext) {
    val n = ctx.players.coerceIn(2, 4)
    val arena = remember { Arena(n) }
    var phase by remember { mutableStateOf(SPhase.COUNTDOWN) }
    val scores = remember { mutableStateListOf<Int>().apply { repeat(n) { add(0) } } }
    var roundWinner by remember { mutableIntStateOf(-1) }
    var frame by remember { mutableLongStateOf(0L) }
    var rowsForSize by remember { mutableIntStateOf(0) }

    fun newRound() {
        if (rowsForSize > 0) arena.reset(rowsForSize)
        phase = SPhase.COUNTDOWN
    }

    GameLoop(phase == SPhase.RUN) { dt ->
        arena.acc += dt
        while (arena.acc >= arena.tickLen && phase == SPhase.RUN) {
            arena.acc -= arena.tickLen
            val crashed = arena.tick()
            if (crashed.isNotEmpty()) { ctx.sfx.play(Sound.BAD); ctx.sfx.buzz(90) }
            val alive = arena.snakes.filter { it.alive }
            if (alive.size <= 1) {
                roundWinner = alive.firstOrNull()?.id ?: -1
                if (roundWinner >= 0) scores[roundWinner]++
                phase = SPhase.ROUND_END
            }
        }
        frame++
    }

    LaunchedEffect(phase) {
        if (phase == SPhase.ROUND_END) {
            ctx.sfx.play(Sound.GOOD)
            delay(1700)
            if (scores.any { it >= POINTS_TO_WIN }) phase = SPhase.OVER else newRound()
        }
    }

    fun turn(p: Int, d: Int) {
        val s = arena.snakes[p]
        if (phase != SPhase.RUN || !s.alive) return
        if (s.turns.size < 2) s.turns.addLast(d)
        ctx.sfx.play(Sound.TICK, 0.4f)
    }

    Box(Modifier.fillMaxSize().background(Jux.Bg2).topBarPadding().bottomBarPadding()) {
        Column(Modifier.fillMaxSize().padding(6.dp)) {
            ControlStrip(if (n >= 4) listOf(1, 3) else listOf(1), scores, Modifier.rotate(180f), ::turn)
            Canvas(
                Modifier.weight(1f).fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0B0826))
                    .onSizeChanged {
                        val rows = (it.height / (it.width / COLS.toFloat())).toInt()
                        if (rows != rowsForSize) { rowsForSize = rows; arena.reset(rows) }
                    }
            ) {
                val cell = size.width / COLS
                val rows = arena.rows
                if (frame < 0) return@Canvas
                // faint grid dots
                for (gx in 0 until COLS step 2) for (gy in 0 until rows step 2) {
                    drawCircle(Color.White.copy(alpha = 0.05f), cell * 0.12f, Offset((gx + 0.5f) * cell, (gy + 0.5f) * cell))
                }
                // trails
                val g = arena.grid
                for (i in g.indices) {
                    val id = g[i]
                    if (id < 0) continue
                    val c = PlayerColors[id]
                    val dead = !arena.snakes[id].alive
                    drawRoundRect(
                        if (dead) c.copy(alpha = 0.3f) else c.shade(0.85f),
                        Offset((i % COLS) * cell + 1f, (i / COLS) * cell + 1f),
                        Size(cell - 2f, cell - 2f), CornerRadius(cell * 0.3f),
                    )
                }
                // heads
                for (s in arena.snakes) {
                    val o = Offset((s.x + 0.5f) * cell, (s.y + 0.5f) * cell)
                    val c = PlayerColors[s.id]
                    if (s.alive) {
                        drawCircle(c.copy(alpha = 0.35f), cell * 1.3f, o)
                        drawCircle(c, cell * 0.8f, o)
                        drawCircle(Color.White, cell * 0.32f, o)
                    } else {
                        drawCircle(Color.White.copy(alpha = 0.6f), cell * 0.9f, o, style = Stroke(cell * 0.25f))
                    }
                }
            }
            ControlStrip(if (n >= 3) listOf(0, 2) else listOf(0), scores, Modifier, ::turn)
        }
        FloatingExit(ctx.onExit)

        if (phase == SPhase.COUNTDOWN) Countdown(ctx.sfx, onDone = { phase = SPhase.RUN })
        if (phase == SPhase.ROUND_END) {
            val label = if (roundWinner >= 0) tr(R.string.point_for, PlayerColors.name(roundWinner)) else tr(R.string.draw)
            val color = if (roundWinner >= 0) PlayerColors[roundWinner] else Color.White
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f))) {
                BigLabel(label, Modifier.align(Alignment.Center).padding(bottom = 200.dp).rotate(180f), color, 36)
                BigLabel(label, Modifier.align(Alignment.Center).padding(top = 200.dp), color, 36)
            }
        }
        if (phase == SPhase.OVER) {
            val w = scores.indices.maxBy { scores[it] }
            ResultOverlay(
                tr(R.string.x_wins, PlayerColors.name(w)), PlayerColors[w],
                onAgain = { for (i in scores.indices) scores[i] = 0; newRound() },
                onExit = ctx.onExit, sfx = ctx.sfx, mirrored = n >= 2,
                scores = scores.mapIndexed { i, s -> PlayerColors[i] to "$s" },
            )
        }
    }
}

/** Turn buttons for one or two players sitting on the same side of the phone. */
@Composable
private fun ControlStrip(players: List<Int>, scores: List<Int>, modifier: Modifier, onTurn: (Int, Int) -> Unit) {
    Row(modifier.fillMaxWidth().height(104.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (p in players) {
            val c = PlayerColors[p]
            Row(Modifier.weight(1f).fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (d in listOf(-1, 1)) {
                    Box(
                        Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(18.dp))
                            .background(c.copy(alpha = if (d < 0) 0.85f else 0.65f))
                            .onTouchDown { onTurn(p, d) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(if (d < 0) "◀" else "▶", fontSize = 46.sp, color = Color.White)
                        if (d < 0) Text(
                            "★ ${scores[p]}", color = Color.White, style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                        )
                    }
                }
            }
        }
    }
}
