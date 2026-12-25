package com.kaiec.juxbox.ui

import com.kaiec.juxbox.R
import com.kaiec.juxbox.core.tr
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaiec.juxbox.core.Sfx
import com.kaiec.juxbox.core.Sound
import kotlinx.coroutines.delay
import kotlin.math.sin
import kotlin.random.Random

/** Swallows all touches below (for overlays). */
private fun Modifier.blockTouches() = clickable(
    interactionSource = MutableInteractionSource(), indication = null, onClick = {},
)

/**
 * "3 – 2 – 1 – LOS!" overlay. Calls [onDone] once finished. With [mirrored] the numbers are also
 * shown upside down for the player sitting opposite.
 */
@Composable
fun Countdown(sfx: Sfx, onDone: () -> Unit, mirrored: Boolean = true, from: Int = 3) {
    var n by remember { mutableIntStateOf(from) }
    val scale = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        for (i in from downTo 0) {
            n = i
            sfx.play(if (i == 0) Sound.GO else Sound.BEEP)
            scale.snapTo(2.2f)
            scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
            delay(if (i == 0) 250 else 450)
        }
        onDone()
    }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)).blockTouches()) {
        val label = if (n == 0) tr(R.string.go_big) else "$n"
        val color = listOf(Jux.Mint, Jux.Coral, Jux.Orange, Jux.Sun)[n.coerceIn(0, 3)]
        if (mirrored) {
            BigLabel(label, Modifier.align(Alignment.Center).padding(bottom = 260.dp).rotate(180f).scale(scale.value), color, 90)
            BigLabel(label, Modifier.align(Alignment.Center).padding(top = 260.dp).scale(scale.value), color, 90)
        } else {
            BigLabel(label, Modifier.align(Alignment.Center).scale(scale.value), color, 110)
        }
    }
}

/** Falling confetti, drawn in a Canvas. Purely decorative. */
@Composable
fun Confetti(modifier: Modifier = Modifier, colors: List<Color> = PlayerColors.all + Jux.Sun, count: Int = 90) {
    val pieces = remember {
        List(count) {
            floatArrayOf(
                Random.nextFloat(), -Random.nextFloat() * 1.2f, // x, y (relative)
                0.15f + Random.nextFloat() * 0.25f,             // speed (screen heights per second)
                Random.nextFloat() * 6.28f,                     // phase
                Random.nextFloat() * 360f,                      // rotation
                it.toFloat(),
            )
        }
    }
    var t by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { t = it - start }
    }
    Canvas(modifier.fillMaxSize()) {
        val secs = t / 1e9f
        for (p in pieces) {
            val y = ((p[1] + p[2] * secs) % 1.3f) * size.height
            val x = (p[0] + 0.03f * sin(secs * 2f + p[3])) * size.width
            val c = colors[p[5].toInt() % colors.size]
            rotate(p[4] + secs * 180f * (if (p[5].toInt() % 2 == 0) 1 else -1), Offset(x, y)) {
                drawRect(c, Offset(x - 9f, y - 5f), Size(18f, 10f))
            }
        }
    }
}

/**
 * End-of-round overlay: big headline in [color], optional detail line and scoreboard, plus
 * "Nochmal" and "Beenden" buttons. With [mirrored] the headline is repeated upside down at the
 * top for the player on the other side of the phone.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResultOverlay(
    title: String,
    color: Color,
    onAgain: () -> Unit,
    onExit: () -> Unit,
    sfx: Sfx? = null,
    subtitle: String? = null,
    mirrored: Boolean = false,
    confetti: Boolean = true,
    scores: List<Pair<Color, String>> = emptyList(),
    againLabel: String = tr(R.string.again),
    exitLabel: String = tr(R.string.quit),
    exitEmoji: String = "🏠",
) {
    val pop = remember { Animatable(0.3f) }
    // Ignore button taps for a moment: in tap-mashing games (Tauziehen, Hamster …) a finger that was
    // still hammering the screen would otherwise hit "Nochmal"/"Beenden" by accident.
    var armed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(700); armed = true }
    LaunchedEffect(Unit) {
        sfx?.play(if (confetti) Sound.WIN else Sound.BAD)
        sfx?.buzz(80)
        pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 300f))
    }
    BackHandler { onExit() }
    Box(Modifier.fillMaxSize().background(Jux.Bg2.copy(alpha = 0.88f)).blockTouches()) {
        if (confetti) Confetti()
        if (mirrored) {
            Column(
                Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(top = 70.dp).rotate(180f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (subtitle != null) Text(subtitle, color = Jux.Muted, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                BigLabel(title, Modifier.scale(pop.value).padding(horizontal = 24.dp), color, 44)
            }
        }
        Column(
            Modifier.align(if (mirrored) Alignment.BottomCenter else Alignment.Center)
                .fillMaxWidth().padding(24.dp).padding(bottom = if (mirrored) 30.dp else 0.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            BigLabel(title, Modifier.scale(pop.value), color, 48)
            if (subtitle != null) Text(subtitle, color = Jux.Muted, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            if (scores.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                    for ((c, s) in scores) {
                        Text(
                            s, color = c, style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )
                    }
                }
            }
            Gap(6.dp)
            ChunkyButton(againLabel, { if (armed) onAgain() }, Modifier.widthIn(min = 220.dp), color = Jux.Mint, emoji = "🔁")
            ChunkyButton(exitLabel, { if (armed) onExit() }, Modifier.widthIn(min = 220.dp), color = Jux.Surface3, emoji = exitEmoji)
        }
    }
}

/** Smoothly ticking frame clock for action games: calls [onFrame] with the delta in seconds. */
@Composable
fun GameLoop(running: Boolean, onFrame: (dt: Float) -> Unit) {
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                val dt = ((now - last) / 1e9f).coerceAtMost(0.05f)
                last = now
                onFrame(dt)
            }
        }
    }
}

/** Animated shrinking progress for timers: returns 1 → 0 over [millis]. */
@Composable
fun rememberTimerProgress(key: Any, millis: Int): Float {
    val a = remember(key) { Animatable(1f) }
    LaunchedEffect(key) { a.animateTo(0f, tween(millis, easing = LinearEasing)) }
    return a.value
}
