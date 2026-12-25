package com.kaiec.juxbox.games.arcade

import com.kaiec.juxbox.R
import com.kaiec.juxbox.core.tr
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaiec.juxbox.core.GameContext
import com.kaiec.juxbox.core.Sound
import com.kaiec.juxbox.ui.BigLabel
import com.kaiec.juxbox.ui.Countdown
import com.kaiec.juxbox.ui.FloatingExit
import com.kaiec.juxbox.ui.GameLoop
import com.kaiec.juxbox.ui.Jux
import com.kaiec.juxbox.ui.PlayerColors
import com.kaiec.juxbox.ui.ResultOverlay
import kotlin.math.abs
import kotlin.math.sin

private const val STEP = 0.045f // rope movement per tap (finish line at ±1)

@Composable
fun TugGame(ctx: GameContext) {
    var started by remember { mutableStateOf(false) }
    var winner by remember { mutableIntStateOf(-1) }
    var pos by remember { mutableFloatStateOf(0f) } // -1 = blue (top) wins, +1 = red (bottom) wins
    var taps0 by remember { mutableIntStateOf(0) }
    var taps1 by remember { mutableIntStateOf(0) }
    var wobble by remember { mutableFloatStateOf(0f) }
    var bump0 by remember { mutableIntStateOf(0) }
    var bump1 by remember { mutableIntStateOf(0) }
    val shown by animateFloatAsState(pos, spring(dampingRatio = 0.6f, stiffness = 900f), label = "rope")

    fun reset() { pos = 0f; taps0 = 0; taps1 = 0; winner = -1; started = false }

    fun pull(p: Int) {
        if (!started || winner >= 0) return
        if (p == 0) { pos += STEP; taps0++; bump0++ } else { pos -= STEP; taps1++; bump1++ }
        ctx.sfx.play(Sound.TAP, 0.5f, if (p == 0) 1f else 1.25f)
        if (abs(pos) >= 1f) {
            winner = if (pos > 0) 0 else 1
            ctx.sfx.buzz(200)
        }
    }

    GameLoop(started && winner < 0) { dt -> wobble += dt }

    Box(Modifier.fillMaxSize().background(Jux.Bg2)) {
        Column(Modifier.fillMaxSize()) {
            TugHalf(1, Modifier.weight(1f).rotate(180f), taps1, bump1) { pull(1) }
            TugHalf(0, Modifier.weight(1f), taps0, bump0) { pull(0) }
        }
        // rope + marker on top (touches pass through to the halves below because Canvas has no input)
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2
            val half = size.height / 2
            val finish = half * 0.72f
            // finish lines
            for (sign in listOf(-1f, 1f)) {
                val y = half + sign * finish
                drawLine(
                    Color.White.copy(alpha = 0.85f), Offset(size.width * 0.12f, y), Offset(size.width * 0.88f, y),
                    strokeWidth = 8f, cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(28f, 18f)),
                )
            }
            // rope with a slight wiggle
            val ropeX = cx + sin(wobble * 18f) * 3f
            drawLine(Color(0xFFC79A5B), Offset(ropeX, 0f), Offset(ropeX, size.height), strokeWidth = 22f)
            var y = -40f + (shown * finish) % 40f
            while (y < size.height) { // rope twist
                drawLine(Color(0xFF8E6A3A), Offset(ropeX - 11f, y), Offset(ropeX + 11f, y + 18f), strokeWidth = 5f)
                y += 40f
            }
            // centre flag
            val my = half + shown * finish
            drawCircle(Color.White, 46f, Offset(ropeX, my))
            drawCircle(Jux.Sun, 38f, Offset(ropeX, my))
            drawCircle(Jux.Bg, 38f, Offset(ropeX, my), style = Stroke(6f))
        }
        FloatingExit(ctx.onExit)

        if (!started && winner < 0) Countdown(ctx.sfx, onDone = { started = true })
        if (winner >= 0) {
            ResultOverlay(
                tr(R.string.x_wins, PlayerColors.name(winner)), PlayerColors[winner],
                onAgain = ::reset, onExit = ctx.onExit, sfx = ctx.sfx, mirrored = true,
                subtitle = tr(R.string.tug_taps, PlayerColors.name(0), taps0, PlayerColors.name(1), taps1),
            )
        }
    }
}

@Composable
private fun TugHalf(p: Int, modifier: Modifier, taps: Int, bump: Int, onTap: () -> Unit) {
    val c = PlayerColors[p]
    val s by animateFloatAsState(if (bump % 2 == 0) 1f else 1.08f, spring(dampingRatio = 0.3f, stiffness = 1500f), label = "bump")
    Box(
        modifier.fillMaxWidth()
            .background(Brush.verticalGradient(listOf(c.copy(alpha = 0.25f), c.copy(alpha = 0.75f))))
            .onTouchDown { onTap() },
    ) {
        Column(
            Modifier.align(Alignment.CenterStart).padding(start = 28.dp, top = 80.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("💪", fontSize = 56.sp, modifier = Modifier.scale(s))
            BigLabel(tr(R.string.tap_big), color = Color.White, size = 40)
        }
        Text(
            "$taps", color = Color.White.copy(alpha = 0.85f),
            style = MaterialTheme.typography.displaySmall,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 36.dp, top = 80.dp),
        )
    }
}
