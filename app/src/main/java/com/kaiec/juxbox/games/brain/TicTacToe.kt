package com.kaiec.juxbox.games.brain

import com.kaiec.juxbox.R
import com.kaiec.juxbox.core.tr
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaiec.juxbox.core.GameContext
import com.kaiec.juxbox.core.Sound
import com.kaiec.juxbox.ui.Display
import com.kaiec.juxbox.ui.GameScreen
import com.kaiec.juxbox.ui.Jux
import com.kaiec.juxbox.ui.Pill
import com.kaiec.juxbox.ui.PlayerColors
import com.kaiec.juxbox.ui.ResultOverlay
import com.kaiec.juxbox.ui.bouncyClick
import kotlinx.coroutines.delay
import kotlin.random.Random

// Marks: 1 = X (player 0, Rot / the human), 2 = O (player 1, Blau / the computer).

private val TTT_LINES = arrayOf(
    intArrayOf(0, 1, 2), intArrayOf(3, 4, 5), intArrayOf(6, 7, 8),
    intArrayOf(0, 3, 6), intArrayOf(1, 4, 7), intArrayOf(2, 5, 8),
    intArrayOf(0, 4, 8), intArrayOf(2, 4, 6),
)

private fun tttWinLine(b: IntArray): IntArray? =
    TTT_LINES.firstOrNull { (a, c, d) -> b[a] != 0 && b[a] == b[c] && b[a] == b[d] }

/** Minimax score from [me]'s point of view (quicker wins / slower losses score better). */
private fun tttScore(b: IntArray, toMove: Int, me: Int, depth: Int): Int {
    tttWinLine(b)?.let { return if (b[it[0]] == me) 10 - depth else depth - 10 }
    if (b.none { it == 0 }) return 0
    var best = if (toMove == me) Int.MIN_VALUE else Int.MAX_VALUE
    for (i in 0 until 9) {
        if (b[i] != 0) continue
        b[i] = toMove
        val s = tttScore(b, 3 - toMove, me, depth + 1)
        b[i] = 0
        best = if (toMove == me) maxOf(best, s) else minOf(best, s)
    }
    return best
}

private fun tttBestMove(b: IntArray, me: Int): Int {
    var best = Int.MIN_VALUE
    val moves = mutableListOf<Int>()
    for (i in 0 until 9) {
        if (b[i] != 0) continue
        b[i] = me
        val s = tttScore(b, 3 - me, me, 1)
        b[i] = 0
        if (s > best) { best = s; moves.clear() }
        if (s == best) moves += i
    }
    return moves.random()
}

/** Level 0 = Leicht (mostly random), 1 = Mittel (sometimes optimal), 2 = Schwer (minimax). */
private fun tttCpuMove(b: IntArray, level: Int): Int {
    val smart = when (level) { 0 -> 0.2f; 1 -> 0.6f; else -> 1f }
    return if (Random.nextFloat() < smart) tttBestMove(b, 2)
    else (0 until 9).filter { b[it] == 0 }.random()
}

private val LEVELS get() = listOf(tr(R.string.easy_e), tr(R.string.medium_e), tr(R.string.hard_e))

@Composable
fun TicTacToeGame(ctx: GameContext) {
    val vsCpu = ctx.players == 1
    var level by remember { mutableIntStateOf(ctx.prefs.getInt("tictactoe_level", 1).coerceIn(0, 2)) }
    val board = remember { mutableStateListOf(0, 0, 0, 0, 0, 0, 0, 0, 0) }
    val score = remember { mutableStateListOf(0, 0, 0) } // X wins, O wins, draws
    var round by remember { mutableIntStateOf(0) }
    var turn by remember { mutableIntStateOf(1) }
    var winLine by remember { mutableStateOf<IntArray?>(null) }
    var winner by remember { mutableIntStateOf(-1) } // -1 running, 0 draw, 1/2 mark
    var showResult by remember { mutableStateOf(false) }

    fun name(mark: Int) = when {
        vsCpu && mark == 1 -> tr(R.string.you)
        vsCpu -> tr(R.string.computer)
        else -> PlayerColors.name(mark - 1)
    }

    fun place(i: Int) {
        if (winner != -1 || board[i] != 0) return
        board[i] = turn
        ctx.sfx.play(Sound.POP, rate = if (turn == 1) 1.1f else 0.85f)
        ctx.sfx.buzz(15)
        val b = board.toIntArray()
        val line = tttWinLine(b)
        when {
            line != null -> { winLine = line; winner = turn; score[turn - 1]++; ctx.sfx.buzz(60) }
            b.none { it == 0 } -> { winner = 0; score[2]++ }
            else -> turn = 3 - turn
        }
    }

    fun newRound() {
        round++
        for (i in 0 until 9) board[i] = 0
        winLine = null
        winner = -1
        showResult = false
        turn = if (round % 2 == 0) 1 else 2 // who starts alternates every round
    }

    LaunchedEffect(winner, round) {
        if (winner != -1) {
            delay(1100)
            showResult = true
        }
    }

    val cpuTurn = vsCpu && turn == 2 && winner == -1
    LaunchedEffect(cpuTurn, round) {
        if (cpuTurn) {
            delay(Random.nextLong(450, 800))
            place(tttCpuMove(board.toIntArray(), level))
        }
    }

    Box(Modifier.fillMaxSize()) {
        GameScreen(tr(R.string.g_tictactoe), ctx.onExit) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (vsCpu) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("🤖", fontSize = 24.sp)
                        LEVELS.forEachIndexed { i, l ->
                            Pill(l.substringAfter(' '), level == i, {
                                level = i
                                ctx.prefs.putInt("tictactoe_level", i)
                                ctx.sfx.play(Sound.TAP)
                            }, color = listOf(Jux.Mint, Jux.Sun, Jux.Coral)[i])
                        }
                    }
                }
                // Scoreboard
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PlayerBadge(0, "${score[0]}", turn == 1 && winner == -1, label = "❌ " + name(1))
                    Text("🤝 ${score[2]}", color = Jux.Muted, style = MaterialTheme.typography.titleMedium)
                    PlayerBadge(1, "${score[1]}", turn == 2 && winner == -1, label = if (vsCpu) "🤖" else "⭕ " + name(2))
                }
                val status = when {
                    winner == 0 -> tr(R.string.draw_hands)
                    winner > 0 -> if (vsCpu && winner == 2) tr(R.string.computer_wins_bot) else if (vsCpu) tr(R.string.you_win_party) else tr(R.string.x_wins_party, name(winner))
                    vsCpu && turn == 2 -> tr(R.string.bot_thinking_dots)
                    vsCpu -> tr(R.string.your_turn_up)
                    else -> tr(R.string.x_turn_mark, name(turn), if (turn == 1) "❌" else "⭕")
                }
                Text(
                    status, textAlign = TextAlign.Center, fontFamily = Display, fontSize = 28.sp,
                    color = when {
                        winner > 0 -> PlayerColors[winner - 1]
                        winner == 0 -> Jux.Muted
                        else -> PlayerColors[turn - 1]
                    },
                )
                Box(
                    Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    TttBoard(
                        board = board,
                        winLine = winLine,
                        canTap = winner == -1 && !cpuTurn,
                        onTap = { if (!(vsCpu && turn == 2)) place(it) }, // multi-touch: never place the computer's mark
                    )
                }
            }
        }
        if (showResult) {
            val title = when {
                winner == 0 -> tr(R.string.draw)
                vsCpu && winner == 1 -> tr(R.string.you_win_party)
                vsCpu -> tr(R.string.computer_wins_big)
                else -> tr(R.string.x_wins_party, name(winner))
            }
            ResultOverlay(
                title = title,
                color = if (winner == 0) Jux.Muted else PlayerColors[winner - 1],
                onAgain = ::newRound,
                onExit = ctx.onExit,
                sfx = ctx.sfx,
                subtitle = if (vsCpu) tr(R.string.standings_level, LEVELS[level]) else tr(R.string.standings),
                confetti = winner != 0 && !(vsCpu && winner == 2),
                scores = listOf(
                    PlayerColors[0] to "❌ ${score[0]}",
                    Jux.Muted to "🤝 ${score[2]}",
                    PlayerColors[1] to "${if (vsCpu) "🤖" else "⭕"} ${score[1]}",
                ),
            )
        }
    }
}

@Composable
private fun TttBoard(board: List<Int>, winLine: IntArray?, canTap: Boolean, onTap: (Int) -> Unit) {
    val lineProgress = remember(winLine) { Animatable(0f) }
    LaunchedEffect(winLine) {
        if (winLine != null) lineProgress.animateTo(1f, tween(420, delayMillis = 200, easing = FastOutSlowInEasing))
    }
    Box(Modifier.widthIn(max = 420.dp).fillMaxWidth().aspectRatio(1f)) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (r in 0 until 3) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (c in 0 until 3) {
                        val i = r * 3 + c
                        val mark = board[i]
                        val inWin = winLine?.contains(i) == true
                        Box(
                            Modifier.weight(1f).fillMaxHeight()
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    if (inWin) PlayerColors[mark - 1].copy(alpha = 0.3f) else Jux.Surface,
                                )
                                .bouncyClick(enabled = canTap && mark == 0) { onTap(i) },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (mark != 0) TttMark(mark)
                        }
                    }
                }
            }
        }
        if (winLine != null) {
            val color = PlayerColors[board[winLine[0]].coerceAtLeast(1) - 1]
            Canvas(Modifier.fillMaxSize()) {
                val cell = size.width / 3f
                fun center(i: Int) = Offset((i % 3 + 0.5f) * cell, (i / 3 + 0.5f) * cell)
                val a = center(winLine.first())
                val b = center(winLine.last())
                val dir = (b - a) / (b - a).getDistance()
                val start = a - dir * cell * 0.38f
                val end = b + dir * cell * 0.38f
                val cur = start + (end - start) * lineProgress.value
                drawLine(Color.White, start, cur, strokeWidth = cell * 0.17f, cap = StrokeCap.Round)
                drawLine(color, start, cur, strokeWidth = cell * 0.10f, cap = StrokeCap.Round)
            }
        }
    }
}

/** X or O that pops in and draws itself. */
@Composable
private fun TttMark(mark: Int) {
    val draw = remember { Animatable(0f) }
    val pop = remember { Animatable(0.3f) }
    LaunchedEffect(Unit) { draw.animateTo(1f, tween(300)) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.38f, stiffness = 420f)) }
    val color = PlayerColors[mark - 1]
    Canvas(
        Modifier.fillMaxSize().padding(16.dp)
            .graphicsLayer { scaleX = pop.value; scaleY = pop.value },
    ) {
        val sw = size.minDimension * 0.17f
        val p = draw.value
        if (mark == 1) {
            val pad = sw / 2
            val p1 = (p * 2f).coerceIn(0f, 1f)
            val p2 = (p * 2f - 1f).coerceIn(0f, 1f)
            val a = Offset(pad, pad)
            val b = Offset(size.width - pad, size.height - pad)
            drawLine(color, a, a + (b - a) * p1, sw, StrokeCap.Round)
            if (p2 > 0f) {
                val c = Offset(size.width - pad, pad)
                val d = Offset(pad, size.height - pad)
                drawLine(color, c, c + (d - c) * p2, sw, StrokeCap.Round)
            }
        } else {
            drawArc(
                color, -90f, 360f * p, false,
                topLeft = Offset(sw / 2, sw / 2),
                size = androidx.compose.ui.geometry.Size(size.width - sw, size.height - sw),
                style = Stroke(sw, cap = StrokeCap.Round),
            )
        }
    }
}
