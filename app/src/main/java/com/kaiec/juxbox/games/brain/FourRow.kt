package com.kaiec.juxbox.games.brain

import com.kaiec.juxbox.R
import com.kaiec.juxbox.core.tr
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaiec.juxbox.core.GameContext
import com.kaiec.juxbox.core.Sound
import com.kaiec.juxbox.ui.Pill
import com.kaiec.juxbox.ui.Display
import com.kaiec.juxbox.ui.GameScreen
import com.kaiec.juxbox.ui.Jux
import com.kaiec.juxbox.ui.PlayerColors
import com.kaiec.juxbox.ui.ResultOverlay
import com.kaiec.juxbox.ui.shade
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

private const val COLS = 7
private const val ROWS = 6

// Board: index = row * COLS + col, row 0 at the top. 0 = empty, 1 = Rot (player 0), 2 = Blau (player 1 / computer).

private fun dropRow(b: IntArray, c: Int): Int {
    for (r in ROWS - 1 downTo 0) if (b[r * COLS + c] == 0) return r
    return -1
}

/** The four (or more) winning cells through (r, c), or null. */
private fun winCells(b: IntArray, r: Int, c: Int): List<Int>? {
    val p = b[r * COLS + c]
    if (p == 0) return null
    for ((dr, dc) in arrayOf(0 to 1, 1 to 0, 1 to 1, 1 to -1)) {
        val cells = mutableListOf(r * COLS + c)
        for (sign in intArrayOf(1, -1)) {
            var rr = r + dr * sign
            var cc = c + dc * sign
            while (rr in 0 until ROWS && cc in 0 until COLS && b[rr * COLS + cc] == p) {
                cells += rr * COLS + cc
                rr += dr * sign; cc += dc * sign
            }
        }
        if (cells.size >= 4) return cells
    }
    return null
}

/** Minimax (negamax) with alpha-beta pruning and a window heuristic. */
private object FourRowAi {
    private const val WIN = 1_000_000
    private val ORDER = intArrayOf(3, 2, 4, 1, 5, 0, 6)
    private val WINDOWS: List<IntArray> = buildList {
        for (r in 0 until ROWS) for (c in 0 until COLS) {
            for ((dr, dc) in arrayOf(0 to 1, 1 to 0, 1 to 1, 1 to -1)) {
                val er = r + dr * 3
                val ec = c + dc * 3
                if (er in 0 until ROWS && ec in 0 until COLS) {
                    add(IntArray(4) { (r + dr * it) * COLS + (c + dc * it) })
                }
            }
        }
    }

    private fun isWinAt(b: IntArray, r: Int, c: Int): Boolean = winCells(b, r, c) != null

    private fun evaluate(b: IntArray, p: Int): Int {
        val o = 3 - p
        var s = 0
        for (r in 0 until ROWS) {
            val v = b[r * COLS + 3]
            if (v == p) s += 3 else if (v == o) s -= 3
        }
        for (w in WINDOWS) {
            var mine = 0
            var theirs = 0
            for (i in w) { val v = b[i]; if (v == p) mine++ else if (v == o) theirs++ }
            if (theirs == 0) s += when (mine) { 3 -> 6; 2 -> 2; else -> 0 }
            else if (mine == 0) s -= when (theirs) { 3 -> 8; 2 -> 2; else -> 0 }
        }
        return s
    }

    private fun negamax(b: IntArray, depth: Int, alpha0: Int, beta: Int, p: Int, filled: Int, ply: Int): Int {
        if (filled == ROWS * COLS) return 0
        if (depth == 0) return evaluate(b, p)
        var alpha = alpha0
        var best = Int.MIN_VALUE + 1
        for (c in ORDER) {
            val r = dropRow(b, c)
            if (r < 0) continue
            val i = r * COLS + c
            b[i] = p
            val s = if (isWinAt(b, r, c)) WIN - ply
            else -negamax(b, depth - 1, -beta, -alpha, 3 - p, filled + 1, ply + 1)
            b[i] = 0
            if (s > best) best = s
            if (best > alpha) alpha = best
            if (alpha >= beta) break
        }
        return best
    }

    fun bestMove(board: IntArray, me: Int, depth: Int = 6): Int {
        val b = board.copyOf()
        val filled = b.count { it != 0 }
        var best = Int.MIN_VALUE + 1
        val moves = mutableListOf<Int>()
        for (c in ORDER) {
            val r = dropRow(b, c)
            if (r < 0) continue
            val i = r * COLS + c
            b[i] = me
            // Window (best-1, +inf): every score >= best comes back exact, so ties are real ties.
            val s = if (isWinAt(b, r, c)) WIN
            // First move: full window (best - 1 would overflow Int.MIN_VALUE and collapse the search).
            else -negamax(b, depth - 1, -WIN * 2, if (moves.isEmpty()) WIN * 2 else -(best - 1), 3 - me, filled + 1, 1)
            b[i] = 0
            if (s > best) { best = s; moves.clear() }
            if (s == best) moves += c
        }
        return if (moves.isEmpty()) (0 until COLS).first { dropRow(b, it) >= 0 } else moves.random()
    }
}

@Composable
fun FourRowGame(ctx: GameContext) {
    val vsCpu = ctx.players == 1
    // 0 = Leicht, 1 = Mittel, 2 = Schwer (search depth 2 / 4 / 6; Leicht also plays some random moves)
    var level by remember { mutableIntStateOf(ctx.prefs.getInt("fourrow_level", 1).coerceIn(0, 2)) }
    val board = remember { mutableStateListOf(*Array(ROWS * COLS) { 0 }) }
    val score = remember { mutableStateListOf(0, 0, 0) } // Rot, Blau, draws
    var round by remember { mutableIntStateOf(0) }
    var turn by remember { mutableIntStateOf(1) }
    var winner by remember { mutableIntStateOf(-1) } // -1 running, 0 draw, 1/2
    var winning by remember { mutableStateOf<List<Int>>(emptyList()) }
    var showResult by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var lastIdx by remember { mutableIntStateOf(-1) }
    val dropY = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    fun name(p: Int) = when {
        vsCpu && p == 1 -> tr(R.string.you)
        vsCpu -> tr(R.string.computer)
        else -> PlayerColors.name(p - 1)
    }

    suspend fun drop(c: Int) {
        if (busy || winner != -1) return
        val b = board.toIntArray()
        val r = dropRow(b, c)
        if (r < 0) { ctx.sfx.play(Sound.BAD, 0.4f); ctx.sfx.buzz(20); return }
        busy = true
        val i = r * COLS + c
        dropY.snapTo(-0.6f)
        lastIdx = i
        board[i] = turn
        ctx.sfx.play(Sound.FLIP, rate = 1.3f)
        dropY.animateTo(r.toFloat(), spring(dampingRatio = 0.45f, stiffness = 420f + r * 60f))
        ctx.sfx.play(Sound.POP, 0.8f, rate = if (turn == 1) 1.1f else 0.8f)
        ctx.sfx.buzz(18)
        val nb = board.toIntArray()
        val cells = winCells(nb, r, c)
        when {
            cells != null -> { winning = cells; winner = turn; score[turn - 1]++; ctx.sfx.buzz(70) }
            nb.none { it == 0 } -> { winner = 0; score[2]++ }
            else -> turn = 3 - turn
        }
        busy = false
    }

    fun newRound() {
        round++
        for (i in board.indices) board[i] = 0
        winning = emptyList()
        winner = -1
        lastIdx = -1
        showResult = false
        turn = if (round % 2 == 0) 1 else 2
    }

    LaunchedEffect(winner, round) {
        if (winner != -1) { delay(1400); showResult = true }
    }

    val cpuTurn = vsCpu && turn == 2 && winner == -1
    LaunchedEffect(cpuTurn, round) {
        if (!cpuTurn) return@LaunchedEffect
        while (busy) delay(30)
        val t0 = System.currentTimeMillis()
        val snapshot = board.toIntArray()
        val lvl = level
        val move = withContext(Dispatchers.Default) {
            val legal = (0 until COLS).filter { dropRow(snapshot, it) >= 0 }
            if (lvl == 0 && Random.nextFloat() < 0.35f) legal.random()
            else FourRowAi.bestMove(snapshot, 2, listOf(2, 4, 6)[lvl])
        }
        val thinking = Random.nextLong(550, 900)
        delay((thinking - (System.currentTimeMillis() - t0)).coerceAtLeast(0))
        drop(move)
    }

    Box(Modifier.fillMaxSize()) {
        GameScreen(tr(R.string.g_fourrow), ctx.onExit) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (vsCpu) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("🤖", fontSize = 24.sp)
                        listOf(tr(R.string.easy), tr(R.string.medium), tr(R.string.hard)).forEachIndexed { i, l ->
                            Pill(l, level == i, {
                                level = i
                                ctx.prefs.putInt("fourrow_level", i)
                                ctx.sfx.play(Sound.TAP)
                            }, color = listOf(Jux.Mint, Jux.Sun, Jux.Coral)[i])
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PlayerBadge(0, "${score[0]}", turn == 1 && winner == -1, label = "🔴 " + name(1))
                    Text("🤝 ${score[2]}", color = Jux.Muted, style = MaterialTheme.typography.titleMedium)
                    PlayerBadge(1, "${score[1]}", turn == 2 && winner == -1, label = if (vsCpu) "🤖" else "🔵 " + name(2))
                }
                val dots by rememberInfiniteTransition(label = "dots").animateFloat(
                    0f, 3.99f, infiniteRepeatable(tween(1200, easing = LinearEasing)), label = "d",
                )
                val status = when {
                    winner == 0 -> tr(R.string.draw_hands)
                    winner > 0 && vsCpu && winner == 2 -> tr(R.string.computer_wins_bot)
                    winner > 0 -> if (vsCpu) tr(R.string.you_win_party) else tr(R.string.x_wins_party, name(winner))
                    cpuTurn -> tr(R.string.bot_thinking) + ".".repeat(dots.toInt())
                    vsCpu -> tr(R.string.your_turn_down)
                    else -> tr(R.string.x_turn_mark, name(turn), if (turn == 1) "🔴" else "🔵")
                }
                Text(
                    status, textAlign = TextAlign.Center, fontFamily = Display, fontSize = 28.sp,
                    color = when {
                        winner > 0 -> PlayerColors[winner - 1]
                        winner == 0 -> Jux.Muted
                        else -> PlayerColors[turn - 1]
                    },
                )
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    FourBoard(
                        board = board,
                        lastIdx = lastIdx,
                        dropY = dropY.value,
                        dropping = busy,
                        winning = winning,
                        onColumn = { c ->
                            if (!cpuTurn && !busy && winner == -1) scope.launch { if (!(vsCpu && turn == 2)) drop(c) }
                        },
                    )
                }
            }
        }
        if (showResult) {
            ResultOverlay(
                title = when {
                    winner == 0 -> tr(R.string.draw)
                    vsCpu && winner == 1 -> tr(R.string.you_win_party)
                    vsCpu -> tr(R.string.computer_wins_big)
                    else -> tr(R.string.x_wins_party, name(winner))
                },
                color = if (winner == 0) Jux.Muted else PlayerColors[winner - 1],
                onAgain = ::newRound,
                onExit = ctx.onExit,
                sfx = ctx.sfx,
                subtitle = tr(R.string.standings),
                confetti = winner > 0 && !(vsCpu && winner == 2),
                scores = listOf(
                    PlayerColors[0] to "🔴 ${score[0]}",
                    Jux.Muted to "🤝 ${score[2]}",
                    PlayerColors[1] to "${if (vsCpu) "🤖" else "🔵"} ${score[1]}",
                ),
            )
        }
    }
}

private fun DrawScope.chip(color: Color, center: Offset, radius: Float) {
    drawCircle(color.shade(0.7f), radius, center)
    drawCircle(color, radius * 0.86f, center)
    drawCircle(color.shade(0.85f), radius * 0.55f, center, style = Stroke(radius * 0.09f))
    drawCircle(Color.White.copy(alpha = 0.35f), radius * 0.18f, center + Offset(-radius * 0.38f, -radius * 0.38f))
}

@Composable
private fun FourBoard(
    board: List<Int>,
    lastIdx: Int,
    dropY: Float,
    dropping: Boolean,
    winning: List<Int>,
    onColumn: (Int) -> Unit,
) {
    val tap by rememberUpdatedState(onColumn)
    val pulse by rememberInfiniteTransition(label = "win").animateFloat(
        0.6f, 1f, infiniteRepeatable(tween(450), RepeatMode.Reverse), label = "p",
    )
    Canvas(
        Modifier.widthIn(max = 460.dp).fillMaxWidth().aspectRatio(COLS / ROWS.toFloat())
            .pointerInput(Unit) {
                detectTapGestures { off -> tap((off.x / (size.width / COLS.toFloat())).toInt().coerceIn(0, COLS - 1)) }
            },
    ) {
        val cell = size.width / COLS
        val rad = cell * 0.4f
        fun center(c: Int, r: Float) = Offset((c + 0.5f) * cell, (r + 0.5f) * cell)
        val corner = CornerRadius(cell * 0.35f)

        clipRect {
            // holes background
            drawRoundRect(Jux.Bg2, cornerRadius = corner)
            for (i in board.indices) {
                val v = board[i]
                if (v == 0 || (i == lastIdx && dropping)) continue
                chip(PlayerColors[v - 1], center(i % COLS, (i / COLS).toFloat()), rad)
            }
            if (dropping && lastIdx >= 0 && board[lastIdx] != 0) {
                chip(PlayerColors[board[lastIdx] - 1], center(lastIdx % COLS, dropY), rad)
            }
        }
        // the frame with round holes, drawn on top so chips appear to fall "behind" it
        val frame = Path().apply {
            fillType = PathFillType.EvenOdd
            addRoundRect(RoundRect(Rect(Offset.Zero, size), corner))
            for (r in 0 until ROWS) for (c in 0 until COLS) {
                val ctr = center(c, r.toFloat())
                addOval(Rect(ctr, rad))
            }
        }
        drawPath(frame, Jux.Surface3)
        drawPath(
            Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), corner)) },
            Jux.Grape.copy(alpha = 0.6f), style = Stroke(cell * 0.06f),
        )

        if (winning.size >= 4) {
            val sorted = winning.sortedWith(compareBy({ it / COLS }, { it % COLS }))
            val a = center(sorted.first() % COLS, (sorted.first() / COLS).toFloat())
            val b = center(sorted.last() % COLS, (sorted.last() / COLS).toFloat())
            for (i in winning) {
                drawCircle(Color.White.copy(alpha = pulse), rad * 1.02f, center(i % COLS, (i / COLS).toFloat()), style = Stroke(cell * 0.09f))
            }
            drawLine(Color.White.copy(alpha = 0.85f * pulse), a, b, cell * 0.12f, StrokeCap.Round)
        }
    }
}
