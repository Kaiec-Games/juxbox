package com.kaiec.juxbox.games.party

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaiec.juxbox.core.GameContext
import com.kaiec.juxbox.core.Sound
import com.kaiec.juxbox.ui.BigLabel
import com.kaiec.juxbox.ui.FloatingExit
import com.kaiec.juxbox.ui.GameLoop
import com.kaiec.juxbox.ui.Jux
import com.kaiec.juxbox.ui.PlayerColors
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.math.sin

private class Finger(val color: Int, var pos: Offset)

/** Finger chooser: everyone touches the screen, one finger gets picked. */
@Composable
fun FingerPickGame(ctx: GameContext) {
    val fingers = remember { mutableStateMapOf<PointerId, Finger>() }
    var chosen by remember { mutableStateOf<Finger?>(null) }
    var clock by remember { mutableFloatStateOf(0f) }
    var changes by remember { mutableIntStateOf(0) }
    val reveal = remember { Animatable(0f) }

    GameLoop(true) { dt -> clock += dt }

    // Pick a finger once at least two have rested for a moment.
    LaunchedEffect(changes, chosen) {
        if (chosen != null || fingers.size < 2) return@LaunchedEffect
        repeat(5) {
            delay(500)
            ctx.sfx.play(Sound.TICK, 0.6f, 1f + it * 0.15f)
        }
        chosen = fingers.values.random()
        ctx.sfx.play(Sound.WIN); ctx.sfx.buzz(250)
    }
    // Separate effect: setting `chosen` above restarts (cancels) the effect that picked it.
    LaunchedEffect(chosen) {
        if (chosen == null) return@LaunchedEffect
        reveal.snapTo(0f)
        reveal.animateTo(1f, tween(700))
    }
    // Reset when everyone has let go.
    LaunchedEffect(fingers.size == 0, chosen) {
        if (fingers.isEmpty() && chosen != null) {
            delay(1500)
            chosen = null
            reveal.snapTo(0f)
        }
    }

    Box(
        Modifier.fillMaxSize().background(Jux.Bg2).pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val ev = awaitPointerEvent()
                    for (c in ev.changes) {
                        if (c.pressed) {
                            val f = fingers[c.id]
                            if (f == null) {
                                if (chosen == null) {
                                    val used = fingers.values.map { it.color }.toSet()
                                    val color = (0 until 8).firstOrNull { it !in used } ?: fingers.size
                                    fingers[c.id] = Finger(color, c.position)
                                    changes++
                                    ctx.sfx.play(Sound.POP, 0.6f)
                                }
                            } else f.pos = c.position
                        } else if (fingers.remove(c.id) != null && chosen == null) {
                            changes++
                        }
                        c.consume()
                    }
                }
            }
        }
    ) {
        val winner = chosen
        Canvas(Modifier.fillMaxSize()) {
            val t = clock
            val r = 52.dp.toPx()
            if (winner != null) {
                // the winner's colour floods the screen
                val maxR = hypot(size.width, size.height)
                drawCircle(PlayerColors[winner.color], r * 1.6f + (maxR - r) * reveal.value, winner.pos)
                drawCircle(Color.White, r * 1.1f, winner.pos)
                drawCircle(PlayerColors[winner.color], r * 0.8f, winner.pos)
            } else {
                for (f in fingers.values) {
                    val c = PlayerColors[f.color]
                    val pulse = 1f + 0.12f * sin(t * 8f + f.color)
                    drawCircle(c.copy(alpha = 0.25f), r * 1.7f * pulse, f.pos)
                    drawCircle(c, r * pulse, f.pos)
                    drawCircle(Color.White, r * 1.35f * pulse, f.pos, style = Stroke(6f))
                }
            }
        }
        if (fingers.isEmpty() && chosen == null) {
            Column(Modifier.align(Alignment.Center).padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("👆👆👆", fontSize = 56.sp)
                BigLabel("Alle einen Finger aufs Display!", color = Jux.Sun, size = 30)
                Text(
                    "Liegen lassen, bis einer ausgewählt ist.", color = Jux.Muted, textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp),
                )
            }
        } else if (chosen == null && fingers.size == 1) {
            Text(
                "Noch mehr Finger! ✋", color = Jux.Muted, style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 40.dp),
            )
        } else if (winner != null && reveal.value > 0.6f) {
            BigLabel(
                "Du bist dran! 🎉", Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 60.dp),
                color = Color.White, size = 38,
            )
        }
        Box(Modifier.fillMaxSize().navigationBarsPadding()) { FloatingExit(ctx.onExit) }
    }
}
