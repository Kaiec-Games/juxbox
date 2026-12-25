package com.kaiec.juxbox.games.brain

import com.kaiec.juxbox.R
import com.kaiec.juxbox.core.tr
import com.kaiec.juxbox.ui.barsPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaiec.juxbox.core.GameContext
import com.kaiec.juxbox.core.Sound
import com.kaiec.juxbox.ui.Countdown
import com.kaiec.juxbox.ui.Display
import com.kaiec.juxbox.ui.FloatingExit
import com.kaiec.juxbox.ui.Jux
import com.kaiec.juxbox.ui.PlayerColors
import com.kaiec.juxbox.ui.PlayerZones
import com.kaiec.juxbox.ui.ResultOverlay
import com.kaiec.juxbox.ui.shade
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private const val MATH_TARGET = 10
private const val SOLO_MS = 60_000L

private class MathTask(val text: String, val answer: Int, val options: List<Int>)

/** Level 0: + − up to 20 · level 1: + − up to 50, small times tables · level 2: up to 100, 1×1. */
private fun makeTask(level: Int, previous: MathTask?): MathTask {
    while (true) {
        val ops = if (level == 0) listOf('+', '-') else listOf('+', '-', '×')
        val (a, op, b) = when (ops.random()) {
            '+' -> when (level) {
                0 -> Triple(Random.nextInt(1, 11), '+', Random.nextInt(1, 11))
                1 -> Triple(Random.nextInt(5, 36), '+', Random.nextInt(2, 16))
                else -> Triple(Random.nextInt(12, 61), '+', Random.nextInt(8, 40))
            }
            '-' -> {
                val a = when (level) { 0 -> Random.nextInt(5, 21); 1 -> Random.nextInt(15, 51); else -> Random.nextInt(30, 101) }
                Triple(a, '-', Random.nextInt(1, (if (level == 0) a else minOf(a, 40)) + 1))
            }
            else -> if (level == 1) Triple(Random.nextInt(2, 6), '×', Random.nextInt(1, 11))
            else Triple(Random.nextInt(2, 11), '×', Random.nextInt(2, 11))
        }
        val answer = when (op) { '+' -> a + b; '-' -> a - b; else -> a * b }
        val text = "$a $op $b"
        if (previous != null && previous.text == text) continue

        val candidates = buildList {
            addAll(listOf(answer + 1, answer - 1, answer + 2, answer - 2, answer + 10, answer - 10))
            if (op == '×') addAll(listOf(answer + a, answer - a, answer + b, answer - b))
            else addAll(listOf(answer + 3, answer - 3))
        }.filter { it >= 0 && it != answer }.distinct().shuffled()
        val wrong = candidates.take(3).toMutableList()
        var extra = answer + 4
        while (wrong.size < 3) { if (extra != answer && extra !in wrong) wrong += extra; extra++ }
        return MathTask(text, answer, (wrong + answer).shuffled())
    }
}

@Composable
fun MathDuelGame(ctx: GameContext) {
    var game by remember { mutableIntStateOf(0) }
    key(game) { MathRound(ctx) { game++ } }
}

@Composable
private fun MathRound(ctx: GameContext, restart: () -> Unit) {
    val solo = ctx.players <= 1
    val players = ctx.players.coerceAtLeast(1)
    val scores = remember { mutableStateListOf(*Array(players) { 0 }) }
    val locked = remember { mutableStateListOf(*Array(players) { false }) }
    val wrongPick = remember { mutableStateListOf(*Array(players) { Int.MIN_VALUE }) }
    var task by remember { mutableStateOf(makeTask(0, null)) }
    var orders by remember { mutableStateOf(List(players) { task.options.shuffled() }) }
    var taskId by remember { mutableIntStateOf(0) }
    var solver by remember { mutableIntStateOf(-1) } // -1 open, player index, -2 nobody
    var phase by remember { mutableStateOf(ZonePhase.COUNTDOWN) }
    var endMs by remember { mutableLongStateOf(0L) }
    var leftMs by remember { mutableLongStateOf(SOLO_MS) }
    val best = remember { ctx.prefs.getInt("best_math_solo", 0) }
    var newRecord by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun level(): Int {
        val top = scores.max()
        return if (solo) when { top < 6 -> 0; top < 14 -> 1; else -> 2 }
        else when { top < 3 -> 0; top < 7 -> 1; else -> 2 }
    }

    fun next() {
        val t = makeTask(level(), task)
        task = t
        orders = List(players) { t.options.shuffled() }
        for (i in 0 until players) { locked[i] = false; wrongPick[i] = Int.MIN_VALUE }
        solver = -1
        taskId++
    }

    fun finishSolo() {
        if (phase != ZonePhase.PLAY) return
        if (scores[0] > best) { newRecord = true; ctx.prefs.putInt("best_math_solo", scores[0]) }
        phase = ZonePhase.OVER
    }

    fun answer(p: Int, value: Int) {
        if (phase != ZonePhase.PLAY || solver != -1 || locked[p]) return
        val id = taskId
        if (value == task.answer) {
            scores[p]++
            solver = p
            ctx.sfx.play(Sound.GOOD)
            ctx.sfx.buzz(40)
            if (!solo && scores[p] >= MATH_TARGET) {
                scope.launch { delay(700); phase = ZonePhase.OVER }
            } else {
                scope.launch { delay(if (solo) 500 else 1200); if (taskId == id && phase == ZonePhase.PLAY) next() }
            }
        } else {
            scores[p] = (scores[p] - 1).coerceAtLeast(0)
            locked[p] = true
            wrongPick[p] = value
            ctx.sfx.play(Sound.BAD)
            ctx.sfx.buzz(140)
            if (locked.all { it }) {
                solver = -2
                scope.launch { delay(if (solo) 1000 else 1500); if (taskId == id && phase == ZonePhase.PLAY) next() }
            }
        }
    }

    // Solo time attack clock
    LaunchedEffect(phase) {
        if (!solo || phase != ZonePhase.PLAY) return@LaunchedEffect
        endMs = System.currentTimeMillis() + SOLO_MS
        var lastSec = -1L
        while (true) {
            leftMs = (endMs - System.currentTimeMillis()).coerceAtLeast(0)
            if (leftMs == 0L) { finishSolo(); break }
            val sec = (leftMs + 999) / 1000
            if (sec <= 5 && sec != lastSec) { ctx.sfx.play(Sound.TICK); lastSec = sec }
            delay(50)
        }
    }

    Box(Modifier.fillMaxSize().background(Jux.Bg2)) {
        PlayerZones(players, Modifier.barsPadding().padding(6.dp)) { p ->
            MathZone(
                player = p,
                compact = players > 2,
                solo = solo,
                score = scores[p],
                task = task,
                order = orders[p],
                solver = solver,
                locked = locked[p],
                wrongPick = wrongPick[p],
                leftMs = leftMs,
                best = best,
                active = phase == ZonePhase.PLAY,
                onAnswer = { answer(p, it) },
            )
        }
        FloatingExit(ctx.onExit)
        if (phase == ZonePhase.COUNTDOWN) {
            Countdown(ctx.sfx, { phase = ZonePhase.PLAY }, mirrored = !solo)
        }
        if (phase == ZonePhase.OVER) {
            if (solo) {
                ResultOverlay(
                    title = if (newRecord) tr(R.string.new_record_cup) else tr(R.string.time_up),
                    color = if (newRecord) Jux.Sun else Jux.Sky,
                    onAgain = restart,
                    onExit = ctx.onExit,
                    sfx = ctx.sfx,
                    subtitle = tr(R.string.score_60_math, scores[0]) + if (!newRecord) tr(R.string.nl_record, best) else "",
                    confetti = newRecord || scores[0] > 0,
                )
            } else {
                val top = scores.max()
                val winners = scores.indices.filter { scores[it] == top }
                ResultOverlay(
                    title = winnersTitle(winners),
                    color = PlayerColors[winners.first()],
                    onAgain = restart,
                    onExit = ctx.onExit,
                    sfx = ctx.sfx,
                    subtitle = tr(R.string.math_champion),
                    mirrored = players >= 2,
                    scores = scoreEntries(scores),
                )
            }
        }
    }
}

@Composable
private fun MathZone(
    player: Int,
    compact: Boolean,
    solo: Boolean,
    score: Int,
    task: MathTask,
    order: List<Int>,
    solver: Int,
    locked: Boolean,
    wrongPick: Int,
    leftMs: Long,
    best: Int,
    active: Boolean,
    onAnswer: (Int) -> Unit,
) {
    val c = if (solo) Jux.Sun else PlayerColors[player]
    BoxWithConstraints(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(c.copy(alpha = 0.32f), Jux.Surface)))
            .padding(horizontal = if (compact) 10.dp else 16.dp, vertical = 10.dp),
    ) {
        val taskSize = minOf(maxWidth.value / 6.2f, maxHeight.value / 7f, 54f).sp
        val btnSize = minOf(maxWidth.value / 8f, maxHeight.value / 11f, 36f).sp
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // header
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (solo) {
                    Text("⏱️ ${(leftMs + 999) / 1000}s", color = Color.White, fontFamily = Display, fontSize = 22.sp)
                    Box(Modifier.weight(1f))
                    Text("🏆 $best", color = Jux.Muted, fontFamily = Display, fontSize = 18.sp)
                    Box(Modifier.weight(1f))
                    Text("⭐ $score", color = Jux.Sun, fontFamily = Display, fontSize = 26.sp)
                } else {
                    Text(
                        if (compact) playerSquare(player) else "${playerSquare(player)} ${PlayerColors.name(player)}",
                        color = c, fontFamily = Display, fontSize = 20.sp, maxLines = 1,
                    )
                    Box(Modifier.weight(1f))
                    Text("$score / $MATH_TARGET", color = Color.White, fontFamily = Display, fontSize = 24.sp, maxLines = 1)
                }
            }
            if (solo) TimeBar(leftMs / SOLO_MS.toFloat(), Jux.Mint)
            else TimeBar(score / MATH_TARGET.toFloat(), c)

            // task
            val solved = solver != -1
            Box(
                Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(20.dp)).background(Jux.Bg2.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (solved) "${task.text} = ${task.answer}" else "${task.text} = ?",
                        color = if (solved) Jux.Mint else Color.White,
                        fontFamily = Display, fontSize = taskSize, maxLines = 1, textAlign = TextAlign.Center,
                    )
                    val note = when {
                        solver == player -> if (solo) tr(R.string.correct_check) else tr(R.string.you_fastest)
                        solver >= 0 -> tr(R.string.x_was_faster_bolt, PlayerColors.name(solver))
                        solver == -2 -> if (solo) tr(R.string.sadly_wrong) else tr(R.string.nobody_right)
                        locked -> tr(R.string.wrong_wait)
                        else -> null
                    }
                    if (note != null) {
                        Text(
                            note, color = if (solver == player) Jux.Mint else Jux.Muted,
                            fontSize = if (compact) 13.sp else 16.sp, textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            // 2×2 answers
            Column(Modifier.fillMaxWidth().weight(1.3f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (r in 0 until 2) {
                    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (k in 0 until 2) {
                            val v = order.getOrElse(r * 2 + k) { 0 }
                            val isAnswer = v == task.answer
                            val bg = when {
                                solved && isAnswer -> Jux.Mint
                                v == wrongPick -> Jux.Coral
                                locked || solved -> Jux.Surface
                                else -> Jux.Surface3
                            }
                            Box(
                                Modifier.weight(1f).fillMaxHeight()
                                    .pressDown(active && !locked && !solved) { onAnswer(v) }
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(bg)
                                    .border(3.dp, if (locked || solved) Color.Transparent else c.shade(0.9f), RoundedCornerShape(18.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "$v", fontFamily = Display, fontSize = btnSize, maxLines = 1,
                                    color = if (solved && isAnswer) Jux.Bg else if (locked && v != wrongPick) Jux.Faint else Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
