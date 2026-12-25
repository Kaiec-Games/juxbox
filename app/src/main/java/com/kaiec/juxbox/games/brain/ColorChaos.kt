package com.kaiec.juxbox.games.brain

import com.kaiec.juxbox.R
import com.kaiec.juxbox.core.tr
import com.kaiec.juxbox.ui.barsPadding
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.graphics.graphicsLayer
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
import com.kaiec.juxbox.ui.rememberTimerProgress
import com.kaiec.juxbox.ui.shade
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private const val CHAOS_TARGET = 7
private const val CHAOS_SOLO_MS = 60_000L
private const val CARD_MS = 1600

private val CHAOS_WORDS get() = listOf(tr(R.string.word_red), tr(R.string.word_blue), tr(R.string.word_green), tr(R.string.word_yellow), tr(R.string.word_purple))
private val CHAOS_INKS = listOf(
    Color(0xFFFF3B3B), Color(0xFF3A86FF), Color(0xFF2ED47A), Color(0xFFFFD60A), Color(0xFFB15EFF),
)

private class ChaosCard(val id: Int, val word: Int, val ink: Int) {
    val match get() = word == ink
}

private fun makeCard(id: Int, prev: ChaosCard?): ChaosCard {
    while (true) {
        val word = Random.nextInt(CHAOS_INKS.size)
        val ink = if (Random.nextFloat() < 0.4f) word
        else (CHAOS_INKS.indices - word).random()
        if (prev != null && prev.word == word && prev.ink == ink) continue
        return ChaosCard(id, word, ink)
    }
}

@Composable
fun ColorChaosGame(ctx: GameContext) {
    var game by remember { mutableIntStateOf(0) }
    key(game) { ChaosRound(ctx) { game++ } }
}

@Composable
private fun ChaosRound(ctx: GameContext, restart: () -> Unit) {
    val solo = ctx.players <= 1
    val players = ctx.players.coerceAtLeast(1)
    val scores = remember { mutableStateListOf(*Array(players) { 0 }) }
    val locked = remember { mutableStateListOf(*Array(players) { false }) }
    var card by remember { mutableStateOf<ChaosCard?>(null) }
    var lastCard by remember { mutableStateOf<ChaosCard?>(null) }
    var cardSeq by remember { mutableIntStateOf(0) }
    var resolvedBy by remember { mutableIntStateOf(-1) }
    var phase by remember { mutableStateOf(ZonePhase.COUNTDOWN) }
    var leftMs by remember { mutableLongStateOf(CHAOS_SOLO_MS) }
    val best = remember { ctx.prefs.getInt("best_colors_solo", 0) }
    var newRecord by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun next(pause: Long = 220) {
        card = null
        resolvedBy = -1
        for (i in 0 until players) locked[i] = false
        val id = ++cardSeq
        scope.launch {
            delay(pause)
            if (cardSeq == id && phase == ZonePhase.PLAY) {
                val c = makeCard(id, lastCard)
                lastCard = c
                card = c
                ctx.sfx.play(Sound.TICK, 0.5f)
            }
        }
    }

    fun press(p: Int) {
        if (phase != ZonePhase.PLAY || resolvedBy != -1 || locked[p]) return
        val c = card ?: return
        if (c.match) {
            scores[p]++
            resolvedBy = p
            ctx.sfx.play(Sound.GOOD)
            ctx.sfx.buzz(40)
            if (!solo && scores[p] >= CHAOS_TARGET) {
                scope.launch { delay(700); phase = ZonePhase.OVER }
            } else {
                scope.launch { delay(if (solo) 300 else 850); if (cardSeq == c.id && phase == ZonePhase.PLAY) next() }
            }
        } else {
            scores[p] = (scores[p] - 1).coerceAtLeast(0)
            locked[p] = true
            ctx.sfx.play(Sound.BAD)
            ctx.sfx.buzz(140)
            if (locked.all { it }) {
                scope.launch { delay(if (solo) 450 else 650); if (cardSeq == c.id && phase == ZonePhase.PLAY) next() }
            }
        }
    }

    // Start dealing cards once the countdown is done.
    LaunchedEffect(phase) { if (phase == ZonePhase.PLAY) next(0) }

    // Nobody tapped in time → next card.
    LaunchedEffect(card?.id) {
        val c = card ?: return@LaunchedEffect
        delay(CARD_MS.toLong())
        if (card?.id == c.id && resolvedBy == -1 && phase == ZonePhase.PLAY) next()
    }

    // Solo time attack clock
    LaunchedEffect(phase) {
        if (!solo || phase != ZonePhase.PLAY) return@LaunchedEffect
        val endMs = System.currentTimeMillis() + CHAOS_SOLO_MS
        var lastSec = -1L
        while (true) {
            leftMs = (endMs - System.currentTimeMillis()).coerceAtLeast(0)
            if (leftMs == 0L) {
                if (scores[0] > best) { newRecord = true; ctx.prefs.putInt("best_colors_solo", scores[0]) }
                card = null
                phase = ZonePhase.OVER
                break
            }
            val sec = (leftMs + 999) / 1000
            if (sec <= 5 && sec != lastSec) { ctx.sfx.play(Sound.BEEP, 0.5f, 1.5f); lastSec = sec }
            delay(50)
        }
    }

    Box(Modifier.fillMaxSize().background(Jux.Bg2)) {
        PlayerZones(players, Modifier.barsPadding().padding(6.dp)) { p ->
            ChaosZone(
                player = p,
                compact = players > 2,
                solo = solo,
                score = scores[p],
                card = card,
                resolvedBy = resolvedBy,
                locked = locked[p],
                leftMs = leftMs,
                best = best,
                active = phase == ZonePhase.PLAY,
                onPress = { press(p) },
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
                    color = if (newRecord) Jux.Sun else Jux.Grape,
                    onAgain = restart,
                    onExit = ctx.onExit,
                    sfx = ctx.sfx,
                    subtitle = tr(R.string.score_60_colors, scores[0]) + if (!newRecord) tr(R.string.nl_record, best) else "",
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
                    subtitle = tr(R.string.colors_sub),
                    mirrored = players >= 2,
                    scores = scoreEntries(scores),
                )
            }
        }
    }
}

@Composable
private fun ChaosZone(
    player: Int,
    compact: Boolean,
    solo: Boolean,
    score: Int,
    card: ChaosCard?,
    resolvedBy: Int,
    locked: Boolean,
    leftMs: Long,
    best: Int,
    active: Boolean,
    onPress: () -> Unit,
) {
    val c = if (solo) Jux.Grape else PlayerColors[player]
    // little pop whenever a new card appears
    val pop = remember { Animatable(1f) }
    LaunchedEffect(card?.id) {
        if (card != null) { pop.snapTo(0.6f); pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 700f)) }
    }
    BoxWithConstraints(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(c.copy(alpha = 0.32f), Jux.Surface)))
            .padding(horizontal = if (compact) 10.dp else 16.dp, vertical = 10.dp),
    ) {
        val wordSize = minOf(maxWidth.value / (CHAOS_WORDS.maxOf { it.length } * 0.72f).coerceAtLeast(3.6f), maxHeight.value / 5.5f, 84f).sp
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    Text("$score / $CHAOS_TARGET", color = Color.White, fontFamily = Display, fontSize = 24.sp, maxLines = 1)
                }
            }
            if (solo) TimeBar(leftMs / CHAOS_SOLO_MS.toFloat(), Jux.Mint)
            else TimeBar(score / CHAOS_TARGET.toFloat(), c)

            // the card
            Box(
                Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(20.dp)).background(Jux.Bg2.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center,
            ) {
                if (card != null) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            CHAOS_WORDS[card.word], color = CHAOS_INKS[card.ink],
                            fontFamily = Display, fontSize = wordSize, maxLines = 1,
                            modifier = Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value },
                        )
                        val note = when {
                            resolvedBy == player -> if (solo) "✅ +1" else tr(R.string.colors_fastest)
                            resolvedBy >= 0 -> tr(R.string.x_was_faster_bolt, PlayerColors.name(resolvedBy))
                            locked -> tr(R.string.no_match)
                            else -> null
                        }
                        Text(
                            note ?: " ",
                            color = if (resolvedBy == player) Jux.Mint else if (locked) Jux.Coral else Jux.Muted,
                            fontSize = if (compact) 13.sp else 16.sp, textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )
                    }
                    val progress = rememberTimerProgress(card.id, CARD_MS)
                    TimeBar(
                        if (resolvedBy == -1) progress else 0f, Jux.Sky,
                        Modifier.align(Alignment.BottomCenter).padding(10.dp),
                    )
                } else {
                    Text("🌈", fontSize = 40.sp, modifier = Modifier.graphicsLayer { alpha = 0.35f })
                }
            }

            // the one big button
            val enabled = active && card != null && resolvedBy == -1 && !locked
            Box(
                Modifier.fillMaxWidth().weight(0.75f)
                    .pressDown(enabled, onPress)
                    .clip(RoundedCornerShape(26.dp))
                    .background(if (locked) Jux.Surface2 else c)
                    .border(4.dp, if (enabled) Color.White.copy(alpha = 0.5f) else c.shade(0.7f), RoundedCornerShape(26.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (locked) "🔒" else tr(R.string.match_button),
                    color = if (locked) Jux.Faint else textOn(c), fontFamily = Display,
                    fontSize = if (compact) 26.sp else 38.sp, maxLines = 1,
                )
            }
        }
    }
}
