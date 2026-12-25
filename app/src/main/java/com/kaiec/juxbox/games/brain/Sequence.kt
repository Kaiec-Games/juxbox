package com.kaiec.juxbox.games.brain

import com.kaiec.juxbox.R
import com.kaiec.juxbox.core.tr
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaiec.juxbox.core.GameContext
import com.kaiec.juxbox.core.Sound
import com.kaiec.juxbox.ui.ChunkyButton
import com.kaiec.juxbox.ui.Display
import com.kaiec.juxbox.ui.GameScreen
import com.kaiec.juxbox.ui.Jux
import com.kaiec.juxbox.ui.PlayerColors
import com.kaiec.juxbox.ui.ResultOverlay
import com.kaiec.juxbox.ui.shade
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private class SequencePad(val color: Color, val emoji: String, val rate: Float)

// Pitches roughly form a major chord (do – mi – sol – do').
private val SEQUENCE_PADS = listOf(
    SequencePad(Color(0xFF2EC47E), "🐸", 0.70f),
    SequencePad(Color(0xFFFF4D6D), "🦊", 0.88f),
    SequencePad(Color(0xFFFFBE0B), "🐥", 1.05f),
    SequencePad(Color(0xFF3A86FF), "🐳", 1.40f),
)

private enum class SequencePhase { READY, HANDOFF, SHOW, INPUT, WAIT, OVER }

@Composable
fun SequenceGame(ctx: GameContext) {
    var game by remember { mutableIntStateOf(0) }
    key(game) { SequenceRound(ctx) { game++ } }
}

@Composable
private fun SequenceRound(ctx: GameContext, restart: () -> Unit) {
    val solo = ctx.players <= 1
    val players = ctx.players.coerceAtLeast(1)
    val seq = remember { mutableStateListOf(Random.nextInt(4)) }
    val alive = remember { mutableStateListOf(*Array(players) { true }) }
    var phase by remember { mutableStateOf(if (solo) SequencePhase.READY else SequencePhase.HANDOFF) }
    var current by remember { mutableIntStateOf(0) }
    var pos by remember { mutableIntStateOf(0) }
    var lit by remember { mutableIntStateOf(-1) }
    var litId by remember { mutableIntStateOf(0) }
    var info by remember { mutableStateOf(if (solo) "" else tr(R.string.x_starts, PlayerColors.name(0))) }
    var praise by remember { mutableStateOf<String?>(null) }
    var winner by remember { mutableIntStateOf(-1) }
    val best = remember { ctx.prefs.getInt("best_sequence", 0) }
    var newRecord by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun tone(p: Int) = ctx.sfx.play(Sound.BEEP, 0.9f, SEQUENCE_PADS[p].rate)

    fun flashPad(p: Int, ms: Long) {
        lit = p
        val id = ++litId
        scope.launch { delay(ms); if (litId == id) lit = -1 }
    }

    fun nextAlive(from: Int): Int {
        var n = from
        do { n = (n + 1) % players } while (!alive[n])
        return n
    }

    // Play the sequence back.
    LaunchedEffect(phase) {
        if (phase != SequencePhase.SHOW) return@LaunchedEffect
        delay(850)
        praise = null
        val len = seq.size
        val on = (520 - 18 * len).coerceAtLeast(220).toLong()
        val gap = (200 - 7 * len).coerceAtLeast(90).toLong()
        for (p in seq.toList()) {
            litId++
            lit = p
            tone(p)
            delay(on)
            lit = -1
            delay(gap)
        }
        pos = 0
        phase = SequencePhase.INPUT
    }

    fun press(p: Int) {
        if (phase != SequencePhase.INPUT) return
        tone(p)
        flashPad(p, 180)
        if (seq[pos] == p) {
            pos++
            if (pos < seq.size) return
            // whole sequence correct
            phase = SequencePhase.WAIT
            ctx.sfx.buzz(30)
            scope.launch {
                delay(260)
                ctx.sfx.play(Sound.GOOD)
                praise = listOf(tr(R.string.praise_1), tr(R.string.praise_2), tr(R.string.praise_3), tr(R.string.praise_4), tr(R.string.praise_5)).random()
                seq.add(Random.nextInt(4))
                if (solo) {
                    phase = SequencePhase.SHOW
                } else {
                    delay(700)
                    info = tr(R.string.x_made_it, PlayerColors.name(current))
                    current = nextAlive(current)
                    phase = SequencePhase.HANDOFF
                }
            }
        } else {
            phase = SequencePhase.WAIT
            ctx.sfx.play(Sound.BAD)
            ctx.sfx.buzz(250)
            val right = seq[pos]
            scope.launch {
                delay(350)
                flashPad(right, 700) // show which one would have been right
                delay(1100)
                if (solo) {
                    val score = seq.size - 1
                    if (score > best) { newRecord = true; ctx.prefs.putInt("best_sequence", score) }
                    phase = SequencePhase.OVER
                } else {
                    alive[current] = false
                    val left = alive.indices.filter { alive[it] }
                    if (left.size <= 1) {
                        winner = left.firstOrNull() ?: current
                        phase = SequencePhase.OVER
                    } else {
                        info = tr(R.string.x_is_out, PlayerColors.name(current))
                        current = nextAlive(current)
                        phase = SequencePhase.HANDOFF
                    }
                }
            }
        }
    }

    val accent = if (solo) Jux.Pink else PlayerColors[current]

    Box(Modifier.fillMaxSize()) {
        GameScreen(tr(R.string.g_sequence), ctx.onExit) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (solo) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        StatBlock(tr(R.string.stat_length), "${seq.size}")
                        StatBlock(tr(R.string.stat_record), "${maxOf(best, if (newRecord) seq.size - 1 else 0)}")
                    }
                } else {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        for (p in 0 until players) {
                            PlayerBadge(
                                p, if (alive[p]) "💚" else "💀",
                                active = p == current && phase != SequencePhase.OVER && phase != SequencePhase.HANDOFF,
                                label = if (players > 2) playerSquare(p) else PlayerColors.name(p),
                                dimmed = !alive[p],
                            )
                        }
                    }
                }

                if (phase == SequencePhase.HANDOFF) {
                    HandoffCard(
                        player = current,
                        info = info,
                        length = seq.size,
                        modifier = Modifier.weight(1f),
                        onReady = { ctx.sfx.play(Sound.GO); phase = SequencePhase.SHOW },
                    )
                    return@Column
                }

                val status = when (phase) {
                    SequencePhase.READY -> tr(R.string.remember_colors)
                    SequencePhase.SHOW -> praise ?: tr(R.string.watch_closely)
                    SequencePhase.INPUT -> if (solo) tr(R.string.now_you) else tr(R.string.x_now_you, PlayerColors.name(current))
                    SequencePhase.WAIT -> praise ?: tr(R.string.oops)
                    else -> ""
                }
                Text(
                    status, color = if (phase == SequencePhase.WAIT && praise == null) Jux.Coral else accent,
                    fontFamily = Display, fontSize = 28.sp, textAlign = TextAlign.Center, maxLines = 1,
                )
                Text(
                    if (phase == SequencePhase.INPUT) "$pos / ${seq.size}" else " ",
                    color = Jux.Muted, style = MaterialTheme.typography.titleMedium,
                )

                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(Modifier.widthIn(max = 420.dp).fillMaxWidth().aspectRatio(1f)) {
                        val big = 90.dp
                        val small = 18.dp
                        val shapes = listOf(
                            RoundedCornerShape(topStart = big, topEnd = small, bottomEnd = small, bottomStart = small),
                            RoundedCornerShape(topStart = small, topEnd = big, bottomEnd = small, bottomStart = small),
                            RoundedCornerShape(topStart = small, topEnd = small, bottomEnd = small, bottomStart = big),
                            RoundedCornerShape(topStart = small, topEnd = small, bottomEnd = big, bottomStart = small),
                        )
                        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            for (r in 0 until 2) {
                                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    for (c in 0 until 2) {
                                        val i = r * 2 + c
                                        SequencePadView(
                                            pad = SEQUENCE_PADS[i],
                                            lit = lit == i,
                                            enabled = phase == SequencePhase.INPUT,
                                            shape = shapes[i],
                                            modifier = Modifier.weight(1f).fillMaxHeight(),
                                            onPress = { press(i) },
                                        )
                                    }
                                }
                            }
                        }
                        // centre hub with the sequence length
                        Box(
                            Modifier.align(Alignment.Center).size(78.dp).clip(CircleShape).background(Jux.Bg)
                                .border(5.dp, accent, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("${seq.size}", fontFamily = Display, fontSize = 34.sp, color = Color.White)
                        }
                    }
                }
                if (phase == SequencePhase.READY) {
                    ChunkyButton(
                        tr(R.string.lets_go_big), { ctx.sfx.play(Sound.GO); phase = SequencePhase.SHOW },
                        Modifier.fillMaxWidth(), color = Jux.Mint, emoji = "▶️",
                    )
                } else {
                    Box(Modifier.height(61.dp))
                }
            }
        }
        if (phase == SequencePhase.OVER) {
            if (solo) {
                val score = seq.size - 1
                ResultOverlay(
                    title = if (newRecord) tr(R.string.new_record_cup) else tr(R.string.oh_no),
                    color = if (newRecord) Jux.Sun else Jux.Coral,
                    onAgain = restart,
                    onExit = ctx.onExit,
                    sfx = ctx.sfx,
                    subtitle = (if (score == 1) tr(R.string.seq_one) else tr(R.string.seq_many, score)) +
                        if (!newRecord) tr(R.string.nl_record, best) else "",
                    confetti = newRecord,
                )
            } else {
                ResultOverlay(
                    title = winnersTitle(listOf(winner)),
                    color = PlayerColors[winner],
                    onAgain = restart,
                    onExit = ctx.onExit,
                    sfx = ctx.sfx,
                    subtitle = tr(R.string.seq_was, seq.size),
                )
            }
        }
    }
}

@Composable
private fun SequencePadView(
    pad: SequencePad,
    lit: Boolean,
    enabled: Boolean,
    shape: Shape,
    modifier: Modifier,
    onPress: () -> Unit,
) {
    val glow by animateFloatAsState(if (lit) 1f else 0f, tween(if (lit) 50 else 260), label = "glow")
    Box(
        modifier
            .pressDown(enabled, onPress)
            .graphicsLayer { scaleX = 1f + 0.04f * glow; scaleY = 1f + 0.04f * glow }
            .clip(shape)
            .background(lerp(pad.color.shade(0.5f), pad.color, 0.25f + 0.75f * glow))
            .border(5.dp, Color.White.copy(alpha = 0.85f * glow), shape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            pad.emoji, fontSize = 52.sp,
            modifier = Modifier.graphicsLayer {
                val s = 1f + 0.3f * glow
                scaleX = s; scaleY = s
                alpha = 0.55f + 0.45f * glow
            },
        )
    }
}

/** "Pass the phone" screen between turns. */
@Composable
private fun HandoffCard(player: Int, info: String, length: Int, modifier: Modifier, onReady: () -> Unit) {
    val c = PlayerColors[player]
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(listOf(c.copy(alpha = 0.45f), Jux.Surface)))
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
    ) {
        if (info.isNotEmpty()) {
            Text(info, color = Color.White, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        }
        Text("📱", fontSize = 64.sp)
        Text(
            tr(R.string.pass_phone_x, PlayerColors.name(player)), color = c, fontFamily = Display,
            fontSize = 36.sp, lineHeight = 40.sp, textAlign = TextAlign.Center,
        )
        Text(
            if (length == 1) tr(R.string.seq_now_one) else tr(R.string.seq_now_many, length),
            color = Jux.Muted, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
        )
        ChunkyButton(
            tr(R.string.i_am_x, PlayerColors.name(player)), onReady, Modifier.fillMaxWidth(),
            color = c, emoji = "👍",
        )
    }
}
