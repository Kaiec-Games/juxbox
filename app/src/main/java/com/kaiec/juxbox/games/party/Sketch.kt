package com.kaiec.juxbox.games.party

import com.kaiec.juxbox.R
import com.kaiec.juxbox.core.tr
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaiec.juxbox.core.GameContext
import com.kaiec.juxbox.core.Sound
import com.kaiec.juxbox.ui.BigLabel
import com.kaiec.juxbox.ui.ChunkyButton
import com.kaiec.juxbox.ui.GameScreen
import com.kaiec.juxbox.ui.Gap
import com.kaiec.juxbox.ui.Jux
import com.kaiec.juxbox.ui.PassScreen
import com.kaiec.juxbox.ui.PlayerColors
import com.kaiec.juxbox.ui.PlayerNamesSetup
import kotlinx.coroutines.delay

private enum class SkPhase { SETUP, PASS, SECRET, DRAW, REVEAL, WINNER }

private enum class SkEnd { GUESSED, GAVE_UP, TIME }

private const val SKETCH_SECONDS = 60

private class SketchLine(val color: Color, val width: Float) {
    val points = mutableStateListOf<Offset>()
}

private val SketchPalette = listOf(
    Color(0xFF222222), Color(0xFFE63946), Color(0xFFFF8A3D), Color(0xFFFFC93C),
    Color(0xFF2EC47E), Color(0xFF3A86FF), Color(0xFF9B5DE5), Color(0xFF8B5A2B),
)
private val SketchWidths = listOf(6.dp, 14.dp, 28.dp)
private val Paper = Color(0xFFFFFDF7)

@Composable
fun SketchGame(ctx: GameContext) {
    var phase by remember { mutableStateOf(SkPhase.SETUP) }
    var names by remember { mutableStateOf(listOf<String>()) }
    val scores = remember { mutableStateListOf<Int>() }
    var drawer by remember { mutableIntStateOf(0) }
    var turn by remember { mutableIntStateOf(0) }
    var term by remember { mutableStateOf("") }
    var swapUsed by remember { mutableStateOf(false) }
    var guesser by remember { mutableIntStateOf(-1) }
    var end by remember { mutableStateOf(SkEnd.GUESSED) }
    val deck = remember { ShuffleDeck(SketchWords) }

    fun beginTurn() {
        term = deck.next()
        swapUsed = false
        guesser = -1
        turn++
        phase = SkPhase.PASS
    }

    fun startGame(n: List<String>) {
        names = n
        scores.clear()
        scores.addAll(List(n.size) { 0 })
        drawer = 0
        beginTurn()
    }

    GameScreen(tr(R.string.g_sketch), ctx.onExit) {
        when (phase) {
            SkPhase.SETUP -> PlayerNamesSetup(ctx.prefs, min = 3, max = 12, onStart = { ctx.sfx.play(Sound.GO); startGame(it) })

            SkPhase.PASS -> PassScreen(
                names[drawer], PlayerColors[drawer],
                onReady = { ctx.sfx.play(Sound.POP); phase = SkPhase.SECRET },
                hint = tr(R.string.sketch_you_draw),
                button = tr(R.string.sketch_show),
            )

            SkPhase.SECRET -> Column(
                Modifier.fillMaxSize().padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Gap(20.dp)
                Text("🤫", fontSize = 56.sp)
                Text(tr(R.string.sketch_psst, names[drawer]), color = Jux.Muted, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Gap(14.dp)
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Jux.Surface2).padding(vertical = 34.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) { BigLabel(term, color = Jux.Sun, size = if (term.length > 12) 40 else 54) }
                Gap(14.dp)
                Text(
                    tr(R.string.sketch_rules, SKETCH_SECONDS),
                    color = Color.White, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
                )
                Box(Modifier.weight(1f))
                if (!swapUsed) {
                    ChunkyButton(
                        tr(R.string.sketch_swap), {
                            term = deck.next()
                            swapUsed = true
                            ctx.sfx.play(Sound.FLIP)
                        },
                        Modifier.fillMaxWidth(), color = Jux.Surface3, emoji = "🔄",
                    )
                    Gap(8.dp)
                }
                ChunkyButton(
                    tr(R.string.sketch_go), { ctx.sfx.play(Sound.GO); ctx.sfx.buzz(40); phase = SkPhase.DRAW },
                    Modifier.fillMaxWidth(), color = Jux.Mint, emoji = "✏️", height = 60.dp,
                )
                Gap(16.dp)
            }

            SkPhase.DRAW -> SketchBoard(
                ctx, turn, names, drawer, term,
                onGuessed = { g ->
                    guesser = g
                    scores[g] = scores[g] + 1
                    scores[drawer] = scores[drawer] + 1
                    end = SkEnd.GUESSED
                    ctx.sfx.play(Sound.WIN)
                    ctx.sfx.buzz(120)
                    phase = SkPhase.REVEAL
                },
                onGiveUp = {
                    end = SkEnd.GAVE_UP
                    ctx.sfx.play(Sound.BAD)
                    phase = SkPhase.REVEAL
                },
                onTimeUp = {
                    end = SkEnd.TIME
                    ctx.sfx.play(Sound.BAD)
                    ctx.sfx.buzz(400)
                    phase = SkPhase.REVEAL
                },
            )

            SkPhase.REVEAL -> {
                val pop = remember(turn) { Animatable(0.4f) }
                LaunchedEffect(turn) { pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 300f)) }
                val next = (drawer + 1) % names.size
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Gap(6.dp)
                    BigLabel(
                        when (end) {
                            SkEnd.GUESSED -> tr(R.string.correct_party)
                            SkEnd.GAVE_UP -> tr(R.string.gave_up)
                            SkEnd.TIME -> tr(R.string.time_up)
                        },
                        Modifier.scale(pop.value), if (end == SkEnd.GUESSED) Jux.Mint else Jux.Coral, 40,
                    )
                    Text(tr(R.string.word_was), color = Jux.Muted, style = MaterialTheme.typography.titleMedium)
                    BigLabel(term, Modifier.scale(pop.value), Jux.Sun, if (term.length > 12) 36 else 46)
                    if (end == SkEnd.GUESSED && guesser >= 0) {
                        Gap(4.dp)
                        Text(
                            tr(R.string.plus_one_for, names[guesser], names[drawer]),
                            color = Color.White, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
                        )
                    }
                    Gap(12.dp)
                    PartyLabel(tr(R.string.scoreboard), Modifier.fillMaxWidth())
                    Gap(6.dp)
                    PartyRanking(names, scores.toList(), tr(R.string.pts), Modifier.weight(1f).fillMaxWidth())
                    Gap(10.dp)
                    ChunkyButton(
                        tr(R.string.next_draws, names[next]), {
                            ctx.sfx.play(Sound.TAP)
                            drawer = next
                            beginTurn()
                        },
                        Modifier.fillMaxWidth(), color = PlayerColors[next], emoji = "🎨",
                    )
                    Gap(6.dp)
                    ChunkyButton(
                        tr(R.string.end_game), { phase = SkPhase.WINNER },
                        Modifier.fillMaxWidth(), color = Jux.Surface3, emoji = "🏁",
                    )
                    Gap(12.dp)
                }
            }

            SkPhase.WINNER -> PartyWinnerScreen(
                names, scores.toList(), tr(R.string.pts), ctx.sfx,
                onAgain = { ctx.sfx.play(Sound.GO); startGame(names) },
                onExit = ctx.onExit,
            )
        }
    }
}

@Composable
private fun SketchBoard(
    ctx: GameContext,
    turn: Int,
    names: List<String>,
    drawer: Int,
    term: String,
    onGuessed: (Int) -> Unit,
    onGiveUp: () -> Unit,
    onTimeUp: () -> Unit,
) {
    PartyKeepScreenOn()
    val lines = remember(turn) { mutableStateListOf<SketchLine>() }
    var colorIdx by remember { mutableIntStateOf(0) }
    var widthIdx by remember { mutableIntStateOf(1) }
    var eraser by remember { mutableStateOf(false) }
    var picking by remember(turn) { mutableStateOf(false) }
    var peek by remember(turn) { mutableStateOf(false) }
    var left by remember(turn) { mutableIntStateOf(SKETCH_SECONDS) }

    LaunchedEffect(turn, picking) {
        if (picking) return@LaunchedEffect
        while (left > 0) {
            delay(1000)
            left--
            if (left in 1..5) {
                ctx.sfx.play(Sound.TICK)
                ctx.sfx.buzz(15)
            }
        }
        onTimeUp()
    }
    val progress by animateFloatAsState(left / SKETCH_SECONDS.toFloat(), tween(1000, easing = LinearEasing), label = "t")

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(PlayerColors[drawer]))
                Spacer(Modifier.width(6.dp))
                Text(
                    tr(R.string.x_draws, names[drawer]), color = Color.White, style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f), maxLines = 1,
                )
                Text(
                    "⏱ $left s", color = if (left <= 10) Jux.Coral else Jux.Muted,
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.width(10.dp))
                // hold to peek at the term (only the drawer should look)
                Box(
                    Modifier.clip(RoundedCornerShape(50)).background(if (peek) Jux.Sun else Jux.Surface2)
                        .pointerInput(turn) {
                            detectTapGestures(onPress = { peek = true; tryAwaitRelease(); peek = false })
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        if (peek) term else tr(R.string.show_word), style = MaterialTheme.typography.labelLarge,
                        color = if (peek) Jux.Bg else Jux.Muted, maxLines = 1,
                    )
                }
            }
            Gap(6.dp)
            PartyTimerBar(progress)
            Gap(8.dp)
            // Canvas
            Canvas(
                Modifier.fillMaxWidth().weight(1f)
                    .clip(RoundedCornerShape(20.dp)).background(Paper).clipToBounds()
                    .pointerInput(turn) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            val w = SketchWidths[widthIdx].toPx() * (if (eraser) 1.6f else 1f)
                            val line = SketchLine(if (eraser) Paper else SketchPalette[colorIdx], w)
                            line.points.add(down.position)
                            lines.add(line)
                            down.consume()
                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                if (!ch.pressed) break
                                line.points.add(ch.position)
                                ch.consume()
                            }
                        }
                    },
            ) {
                for (l in lines) {
                    val pts = l.points
                    if (pts.isEmpty()) continue
                    if (pts.size == 1) {
                        drawCircle(l.color, l.width / 2, pts[0])
                        continue
                    }
                    val path = Path().apply {
                        moveTo(pts[0].x, pts[0].y)
                        for (i in 1 until pts.size) {
                            val a = pts[i - 1]
                            val b = pts[i]
                            quadraticTo(a.x, a.y, (a.x + b.x) / 2, (a.y + b.y) / 2)
                        }
                        lineTo(pts.last().x, pts.last().y)
                    }
                    drawPath(path, l.color, style = Stroke(l.width, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
            Gap(8.dp)
            // Colours
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SketchPalette.forEachIndexed { i, c ->
                    val sel = !eraser && colorIdx == i
                    Box(
                        Modifier.size(34.dp).scale(if (sel) 1.12f else 1f).clip(CircleShape).background(c)
                            .border(if (sel) 3.dp else 1.dp, if (sel) Color.White else Jux.Surface3, CircleShape)
                            .clickable { colorIdx = i; eraser = false; ctx.sfx.play(Sound.TAP, 0.5f) },
                    )
                }
            }
            Gap(8.dp)
            // Widths + tools
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SketchWidths.forEachIndexed { i, w ->
                    val sel = widthIdx == i
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(if (sel) Jux.Surface3 else Jux.Surface)
                            .clickable { widthIdx = i; ctx.sfx.play(Sound.TAP, 0.5f) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier.size((w.value * 0.9f).coerceIn(6f, 26f).dp).clip(CircleShape)
                                .background(if (eraser) Color.White else SketchPalette[colorIdx].let { if (colorIdx == 0) Color.White else it }),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                }
                Box(Modifier.weight(1f))
                SketchTool("🧽", eraser) { eraser = !eraser; ctx.sfx.play(Sound.TAP, 0.5f) }
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(Jux.Surface)
                        .clickable { if (lines.isNotEmpty()) { lines.removeAt(lines.lastIndex); ctx.sfx.play(Sound.FLIP, 0.6f) } },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.AutoMirrored.Rounded.Undo, tr(R.string.undo), tint = Color.White) }
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(Jux.Surface)
                        .clickable { lines.clear(); ctx.sfx.play(Sound.POP, 0.6f) },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Delete, tr(R.string.clear_all), tint = Jux.Coral) }
            }
            Gap(10.dp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ChunkyButton(
                    tr(R.string.guessed), { picking = true; ctx.sfx.play(Sound.POP) },
                    Modifier.weight(1.3f), color = Jux.Mint, emoji = "🎉",
                )
                ChunkyButton(tr(R.string.give_up), onGiveUp, Modifier.weight(1f), color = Jux.Surface3, emoji = "🏳️")
            }
            Gap(12.dp)
        }

        if (picking) {
            Box(
                Modifier.fillMaxSize().background(Jux.Bg2.copy(alpha = 0.92f))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
            ) {
                Column(
                    Modifier.fillMaxSize().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("🙋", fontSize = 56.sp)
                    BigLabel(tr(R.string.who_guessed), color = Jux.Sun, size = 34)
                    Gap(14.dp)
                    val others = names.indices.filter { it != drawer }
                    LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(others) { _, i ->
                            ChunkyButton(names[i], { onGuessed(i) }, Modifier.fillMaxWidth(), color = PlayerColors[i])
                        }
                    }
                    Gap(10.dp)
                    ChunkyButton(
                        tr(R.string.keep_drawing), { picking = false },
                        Modifier.fillMaxWidth(), color = Jux.Surface3, emoji = "↩️",
                    )
                }
            }
        }
    }
}

@Composable
private fun SketchTool(emoji: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(if (selected) Jux.Sun else Jux.Surface)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(emoji, fontSize = 20.sp) }
}
