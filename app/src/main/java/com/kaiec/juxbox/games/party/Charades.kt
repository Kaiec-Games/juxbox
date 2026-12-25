package com.kaiec.juxbox.games.party

import com.kaiec.juxbox.R
import com.kaiec.juxbox.core.tr
import com.kaiec.juxbox.ui.topBarPadding
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaiec.juxbox.core.GameContext
import com.kaiec.juxbox.core.Sound
import com.kaiec.juxbox.ui.BigLabel
import com.kaiec.juxbox.ui.ChunkyButton
import com.kaiec.juxbox.ui.GameScreen
import com.kaiec.juxbox.ui.Gap
import com.kaiec.juxbox.ui.Jux
import com.kaiec.juxbox.ui.Pill
import com.kaiec.juxbox.ui.RoundButton
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun CharadesGame(ctx: GameContext) = ForeheadGame(
    ctx, title = tr(R.string.g_charades), emoji = "🤔", decks = CharadesDecks, prefKey = "charades",
    intro = tr(R.string.charades_intro),
)

private enum class HuPhase { SETUP, PLAY, RESULT }

/**
 * Shared "phone on the forehead" game used by Stirnraten and Wer bin ich?: deck + round length
 * setup, rotated landscape term display, tilt detection with tap fallback and a result list.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ForeheadGame(
    ctx: GameContext,
    title: String,
    emoji: String,
    decks: List<CharadesDeck>,
    prefKey: String,
    intro: String,
) {
    val prefs = ctx.prefs
    var phase by remember { mutableStateOf(HuPhase.SETUP) }
    var deckName by remember {
        mutableStateOf(prefs.getString("${prefKey}_deck", null)?.takeIf { n -> decks.any { it.name == n } } ?: decks.first().name)
    }
    var seconds by remember { mutableIntStateOf(prefs.getInt("${prefKey}_len", 60).takeIf { it in listOf(30, 60, 90) } ?: 60) }
    val shuffles = remember { HashMap<String, ShuffleDeck<String>>() }
    var round by remember { mutableIntStateOf(0) }
    var results by remember { mutableStateOf(listOf<Pair<String, Boolean>>()) }

    fun startRound() {
        prefs.putString("${prefKey}_deck", deckName)
        prefs.putInt("${prefKey}_len", seconds)
        round++
        phase = HuPhase.PLAY
        ctx.sfx.play(Sound.TAP)
    }

    when (phase) {
        HuPhase.SETUP -> GameScreen(title, ctx.onExit) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(emoji, fontSize = 72.sp)
                Text(
                    intro, color = Color.White, style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
                Gap(16.dp)
                PartyLabel(tr(R.string.deck), Modifier.fillMaxWidth())
                Gap(6.dp)
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (d in decks) {
                        Pill("${d.emoji} ${d.name}", d.name == deckName, { deckName = d.name; ctx.sfx.play(Sound.TAP) }, color = Jux.Pink)
                    }
                }
                Gap(14.dp)
                PartyLabel(tr(R.string.round_length), Modifier.fillMaxWidth())
                Gap(6.dp)
                PartyPillRow(listOf(30, 60, 90), seconds, { tr(R.string.x_sec, it) }, { seconds = it; ctx.sfx.play(Sound.TAP) }, color = Jux.Sky)
                Gap(16.dp)
                com.kaiec.juxbox.ui.Card(Modifier.fillMaxWidth()) {
                    Text(tr(R.string.how_to_colon), style = MaterialTheme.typography.titleMedium, color = Jux.Sun)
                    Gap(4.dp)
                    Text(tr(R.string.tilt_down), style = MaterialTheme.typography.bodyLarge, color = Color.White)
                    Text(tr(R.string.tilt_up), style = MaterialTheme.typography.bodyLarge, color = Color.White)
                    Gap(6.dp)
                    Text(
                        tr(R.string.sensor_hint),
                        style = MaterialTheme.typography.bodyMedium, color = Jux.Muted,
                    )
                }
                Gap(20.dp)
                ChunkyButton(tr(R.string.lets_go), ::startRound, Modifier.fillMaxWidth(), color = Jux.Mint, emoji = "📱", height = 60.dp)
                Gap(16.dp)
            }
        }

        HuPhase.PLAY -> {
            val deck = decks.first { it.name == deckName }
            ForeheadRound(
                ctx, round, seconds, shuffles.getOrPut(deck.name) { ShuffleDeck(deck.terms) },
                onDone = { results = it; phase = HuPhase.RESULT },
                onCancel = { phase = HuPhase.SETUP },
            )
        }

        HuPhase.RESULT -> GameScreen(title, ctx.onExit) {
            val good = results.count { it.second }
            val pop = remember(round) { Animatable(0.3f) }
            LaunchedEffect(round) {
                ctx.sfx.play(if (good > 0) Sound.WIN else Sound.BAD)
                ctx.sfx.buzz(100)
                pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 300f))
            }
            Column(Modifier.fillMaxSize().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (good >= 8) "🤩" else if (good > 0) "🎉" else "😅", fontSize = 56.sp, modifier = Modifier.scale(pop.value))
                BigLabel(
                    if (good == 1) tr(R.string.guessed_one) else tr(R.string.guessed_x, good),
                    Modifier.scale(pop.value), Jux.Mint, 44,
                )
                Text(
                    tr(R.string.passed_x, results.size - good), color = Jux.Muted, style = MaterialTheme.typography.titleMedium,
                )
                Gap(12.dp)
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(results) { (term, ok) ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                .background(if (ok) Jux.Mint.copy(alpha = 0.18f) else Jux.Surface)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(if (ok) "✅" else "⏭", fontSize = 22.sp)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                term, style = MaterialTheme.typography.titleMedium,
                                color = if (ok) Color.White else Jux.Muted,
                            )
                        }
                    }
                    if (results.isEmpty()) item {
                        Text(
                            tr(R.string.no_words_played), color = Jux.Muted,
                            style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(8.dp),
                        )
                    }
                }
                Gap(10.dp)
                ChunkyButton(tr(R.string.again), ::startRound, Modifier.fillMaxWidth(), color = Jux.Mint, emoji = "🔁")
                Gap(6.dp)
                ChunkyButton(
                    tr(R.string.change_deck), { phase = HuPhase.SETUP; ctx.sfx.play(Sound.TAP) },
                    Modifier.fillMaxWidth(), color = Jux.Surface3, emoji = "🃏",
                )
                Gap(12.dp)
            }
        }
    }
}

/** Lays the content out in landscape (width and height swapped) and rotates it by ±90°. */
private fun Modifier.landscape(flip: Boolean) = layout { measurable, c ->
    val p = measurable.measure(Constraints(c.minHeight, c.maxHeight, c.minWidth, c.maxWidth))
    layout(p.height, p.width) {
        p.placeWithLayer((p.height - p.width) / 2, (p.width - p.height) / 2) {
            rotationZ = if (flip) -90f else 90f
        }
    }
}

@Composable
private fun ForeheadRound(
    ctx: GameContext,
    round: Int,
    seconds: Int,
    deck: ShuffleDeck<String>,
    onDone: (List<Pair<String, Boolean>>) -> Unit,
    onCancel: () -> Unit,
) {
    PartyKeepScreenOn()
    val scope = rememberCoroutineScope()
    // 4 = "an die Stirn!", 3..1 = countdown, 0 = playing
    var countdown by remember(round) { mutableIntStateOf(4) }
    var timeLeft by remember(round) { mutableIntStateOf(seconds) }
    var term by remember(round) { mutableStateOf(deck.next()) }
    val results = remember(round) { mutableStateListOf<Pair<String, Boolean>>() }
    var lastOk by remember(round) { mutableStateOf(true) }
    val flash = remember(round) { Animatable(0f) }
    val cdPop = remember(round) { Animatable(1f) }
    var armed by remember(round) { mutableStateOf(false) }
    var flip by remember { mutableStateOf(false) }
    val lastAction = remember(round) { longArrayOf(0L) }

    fun answer(ok: Boolean) {
        if (countdown != 0 || timeLeft <= 0) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastAction[0] < 500) return
        lastAction[0] = now
        results.add(term to ok)
        lastOk = ok
        ctx.sfx.play(if (ok) Sound.GOOD else Sound.BAD)
        ctx.sfx.buzz(if (ok) 70 else 35)
        scope.launch {
            flash.snapTo(1f)
            flash.animateTo(0f, tween(700))
        }
        term = deck.next()
        armed = false
    }

    val onGravity by rememberUpdatedState { gx: Float, gz: Float ->
        if (gx > 0.6f) flip = false else if (gx < -0.6f) flip = true
        if (armed) {
            if (gz < -0.62f) answer(true) else if (gz > 0.62f) answer(false)
        } else if (abs(gz) < 0.3f && countdown == 0) {
            armed = true
        }
    }

    val context = LocalContext.current
    DisposableEffect(round) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            var x = 0f
            var z = 0f
            var init = false
            override fun onSensorChanged(e: SensorEvent) {
                val rx = e.values[0] / SensorManager.GRAVITY_EARTH
                val rz = e.values[2] / SensorManager.GRAVITY_EARTH
                if (!init) { x = rx; z = rz; init = true } else { x += (rx - x) * 0.3f; z += (rz - z) * 0.3f }
                onGravity(x, z)
            }

            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        if (sm != null && sensor != null) sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sm?.unregisterListener(listener) }
    }

    LaunchedEffect(round) {
        ctx.sfx.play(Sound.POP)
        delay(1600)
        for (c in 3 downTo 1) {
            countdown = c
            ctx.sfx.play(Sound.BEEP)
            ctx.sfx.buzz(30)
            launch { cdPop.snapTo(1.8f); cdPop.animateTo(1f, spring(dampingRatio = 0.5f)) }
            delay(800)
        }
        countdown = 0
        ctx.sfx.play(Sound.GO)
        ctx.sfx.buzz(120)
        while (timeLeft > 0) {
            delay(1000)
            timeLeft--
            if (timeLeft in 1..5) {
                ctx.sfx.play(Sound.TICK)
                ctx.sfx.buzz(20)
            }
        }
        ctx.sfx.play(Sound.BEEP)
        ctx.sfx.buzz(600)
        delay(900)
        onDone(results.toList())
    }

    val passLabel = tr(R.string.pass_label)
    val okLabel = tr(R.string.correct_label)
    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Jux.Grape, Jux.Bg2, Jux.Pink.copy(alpha = 0.6f)))),
    ) {
        // Tap fallback: portrait top half = pass, bottom half = correct.
        Column(Modifier.fillMaxSize()) {
            for (ok in listOf(false, true)) {
                Box(
                    Modifier.weight(1f).fillMaxWidth().clickable(
                        interactionSource = remember { MutableInteractionSource() }, indication = null,
                    ) { answer(ok) },
                )
            }
        }
        // Landscape content (rotated so it reads correctly when the phone is held sideways).
        Box(Modifier.landscape(flip).fillMaxSize()) {
            Row(Modifier.fillMaxSize().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                // left side in landscape = portrait top (unless flipped)
                ForeheadSideLabel(if (!flip) passLabel else okLabel, if (!flip) Jux.Orange else Jux.Mint)
                Column(
                    Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    when (countdown) {
                        4 -> {
                            Text("📱", fontSize = 64.sp)
                            BigLabel(tr(R.string.to_forehead), color = Jux.Sun, size = 48)
                        }
                        in 1..3 -> BigLabel("$countdown", Modifier.scale(cdPop.value), Jux.Sun, 110)
                        else -> {
                            Text(
                                if (timeLeft > 0) "⏱ $timeLeft" else tr(R.string.time_up_clock),
                                color = if (timeLeft <= 5) Jux.Coral else Jux.Muted,
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            Gap(8.dp)
                            BigLabel(
                                term, Modifier.padding(horizontal = 12.dp), Color.White,
                                when {
                                    term.length > 22 -> 40
                                    term.length > 13 -> 50
                                    else -> 64
                                },
                            )
                            Gap(8.dp)
                            Text(
                                "${results.count { it.second }} ✅",
                                color = Jux.Mint, style = MaterialTheme.typography.titleLarge,
                            )
                        }
                    }
                }
                ForeheadSideLabel(if (!flip) okLabel else passLabel, if (!flip) Jux.Mint else Jux.Orange)
            }
        }
        // Flash after an answer
        if (flash.value > 0f) {
            Box(
                Modifier.fillMaxSize().background((if (lastOk) Jux.Mint else Jux.Orange).copy(alpha = 0.9f * flash.value)),
            )
            if (flash.value > 0.3f) {
                Box(Modifier.landscape(flip).fillMaxSize(), contentAlignment = Alignment.Center) {
                    BigLabel(if (lastOk) tr(R.string.correct_big) else tr(R.string.pass_big), color = Color.White, size = 72)
                }
            }
        }
        // Cancelling needs two taps, so a finger gripping the phone's edge can't end the round by accident.
        var armed by remember { mutableStateOf(false) }
        LaunchedEffect(armed) { if (armed) { delay(2500); armed = false } }
        RoundButton(
            Icons.Rounded.Close, { if (armed) onCancel() else armed = true },
            Modifier.align(Alignment.TopEnd).topBarPadding().padding(10.dp),
            color = if (armed) Jux.Coral else Color.Black.copy(alpha = 0.35f), size = 40.dp, contentDescription = tr(R.string.cancel_round),
        )
        if (armed) {
            Text(
                tr(R.string.tap_again_cancel), color = Color.White, style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.align(Alignment.TopEnd).topBarPadding().padding(top = 58.dp, end = 10.dp)
                    .background(Jux.Coral, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun ForeheadSideLabel(text: String, color: Color) {
    Box(
        Modifier.width(96.dp).fillMaxHeight().padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(24.dp)).background(color.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = color, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    }
}
