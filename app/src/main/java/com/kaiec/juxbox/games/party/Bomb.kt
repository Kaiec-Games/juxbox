package com.kaiec.juxbox.games.party

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaiec.juxbox.core.GameContext
import com.kaiec.juxbox.core.Sound
import com.kaiec.juxbox.ui.BigLabel
import com.kaiec.juxbox.ui.ChunkyButton
import com.kaiec.juxbox.ui.GameScreen
import com.kaiec.juxbox.ui.Gap
import com.kaiec.juxbox.ui.Jux
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private enum class BombState { READY, RUNNING, BOOM }

private val BoomRed = Color(0xFFE63946)

@Composable
fun BombGame(ctx: GameContext) {
    val deck = remember { ShuffleDeck(BombCategories) }
    var state by remember { mutableStateOf(BombState.READY) }
    var category by remember { mutableStateOf("") }
    var round by remember { mutableIntStateOf(0) }
    var catKey by remember { mutableIntStateOf(0) }
    val pulse = remember { Animatable(1f) }
    val flash = remember { Animatable(0f) }
    val shake = remember { Animatable(0f) }
    val catPop = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    var canNext by remember { mutableStateOf(false) }

    fun start() {
        category = deck.next()
        catKey++
        round++
        state = BombState.RUNNING
        ctx.sfx.play(Sound.GO)
        ctx.sfx.buzz(40)
    }

    // The fuse: hidden random length, ticks get faster the closer it gets.
    LaunchedEffect(round) {
        if (round == 0) return@LaunchedEffect
        val fuse = Random.nextLong(20_000, 50_001)
        val t0 = SystemClock.elapsedRealtime()
        while (true) {
            val elapsed = SystemClock.elapsedRealtime() - t0
            if (elapsed >= fuse) break
            val frac = elapsed.toFloat() / fuse
            ctx.sfx.play(Sound.TICK, 0.7f + 0.3f * frac, 1f + 0.5f * frac)
            if (frac > 0.75f) ctx.sfx.buzz(12)
            launch {
                pulse.snapTo(1.12f + 0.12f * frac)
                pulse.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 500f))
            }
            val interval = (950 - 790 * frac).toLong() + Random.nextLong(-40, 41)
            delay(interval.coerceAtMost(fuse - elapsed).coerceAtLeast(16))
        }
        canNext = false
        state = BombState.BOOM
        ctx.sfx.play(Sound.BOOM)
        ctx.sfx.buzz(900)
        launch {
            flash.snapTo(1f)
            flash.animateTo(0f, tween(1400))
        }
        for (i in 0 until 16) {
            shake.snapTo((Random.nextFloat() * 2 - 1) * (1f - i / 16f))
            delay(35)
        }
        shake.snapTo(0f)
        delay(700)
        canNext = true
    }

    LaunchedEffect(catKey) {
        catPop.snapTo(0.6f)
        catPop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 400f))
    }

    if (state == BombState.RUNNING) PartyKeepScreenOn()
    val bg = lerp(Jux.Bg, BoomRed, flash.value * 0.85f)
    GameScreen(
        "Bombe", ctx.onExit,
        modifier = Modifier.offset { IntOffset((shake.value * 22.dp.toPx()).toInt(), (shake.value * 10.dp.toPx()).toInt()) },
        background = SolidColor(bg),
    ) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (state) {
                BombState.READY -> {
                    Gap(30.dp)
                    Text("💣", fontSize = 120.sp)
                    Gap(8.dp)
                    BigLabel("Bereit?", color = Jux.Orange, size = 48)
                    Gap(12.dp)
                    com.kaiec.juxbox.ui.Card(Modifier.fillMaxWidth()) {
                        Text(
                            "Setzt euch in einen Kreis. Wer das Handy hat, nennt einen passenden Begriff " +
                                "und gibt es schnell weiter. 👉",
                            style = MaterialTheme.typography.bodyLarge, color = Color.White,
                        )
                        Gap(8.dp)
                        Text(
                            "Keiner weiß, wann die Bombe hochgeht … Wer sie dann hält, verliert die Runde! 💥",
                            style = MaterialTheme.typography.bodyMedium, color = Jux.Muted,
                        )
                    }
                    Box(Modifier.weight(1f))
                    ChunkyButton("Bombe zünden", ::start, Modifier.fillMaxWidth(), color = Jux.Orange, emoji = "🔥", height = 64.dp)
                    Gap(20.dp)
                }

                BombState.RUNNING -> {
                    Gap(12.dp)
                    Box(
                        Modifier.fillMaxWidth().scale(catPop.value).clip(RoundedCornerShape(28.dp))
                            .background(Jux.Surface).padding(horizontal = 18.dp, vertical = 22.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BigLabel(category, color = Jux.Sun, size = if (category.length > 45) 26 else 32)
                    }
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            "💣", fontSize = 150.sp,
                            modifier = Modifier.scale(pulse.value).rotate((pulse.value - 1f) * 40f),
                        )
                    }
                    Text(
                        "Begriff sagen und schnell weitergeben! 👉",
                        color = Jux.Muted, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
                    )
                    Gap(14.dp)
                    ChunkyButton(
                        "Neue Kategorie", {
                            category = deck.next()
                            catKey++
                            ctx.sfx.play(Sound.FLIP)
                            ctx.sfx.buzz(15)
                        },
                        Modifier.fillMaxWidth(), color = Jux.Surface3, emoji = "🔄",
                    )
                    Gap(20.dp)
                }

                BombState.BOOM -> {
                    Gap(20.dp)
                    Text("💥", fontSize = 140.sp, modifier = Modifier.scale(1f + flash.value * 0.4f))
                    BigLabel("BUMM!", color = BoomRed.takeIf { flash.value < 0.3f } ?: Color.White, size = 72)
                    Gap(8.dp)
                    BigLabel("Wer hält die Bombe?", color = Jux.Sun, size = 30)
                    Gap(10.dp)
                    Text(
                        "Du hast diese Runde verloren! 😵\nDie Kategorie war: $category",
                        color = Jux.Muted, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
                    )
                    Box(Modifier.weight(1f))
                    ChunkyButton(
                        "Nächste Runde", { scope.launch { flash.snapTo(0f) }; start() },
                        Modifier.fillMaxWidth(), color = Jux.Orange, emoji = "💣", height = 64.dp, enabled = canNext,
                    )
                    Gap(8.dp)
                    // locked too: it sits exactly where "Neue Kategorie" was when the bomb went off
                    ChunkyButton("Beenden", ctx.onExit, Modifier.fillMaxWidth(), color = Jux.Surface3, emoji = "🏠", enabled = canNext)
                    Gap(20.dp)
                }
            }
        }
    }
}
