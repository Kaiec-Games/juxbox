package com.kaiec.juxbox.games.arcade

import com.kaiec.juxbox.R
import com.kaiec.juxbox.core.tr
import com.kaiec.juxbox.ui.topBarPadding
import com.kaiec.juxbox.ui.bottomBarPadding
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaiec.juxbox.core.GameContext
import com.kaiec.juxbox.core.Sound
import com.kaiec.juxbox.ui.Countdown
import com.kaiec.juxbox.ui.Display
import com.kaiec.juxbox.ui.FloatingExit
import com.kaiec.juxbox.ui.GameLoop
import com.kaiec.juxbox.ui.Jux
import com.kaiec.juxbox.ui.PlayerColors
import com.kaiec.juxbox.ui.ResultOverlay
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.min

private const val GOALS_TO_WIN = 7

/** Simple 2D vector helpers on plain floats (positions are in table pixels). */
private class Body(var x: Float = 0f, var y: Float = 0f, var vx: Float = 0f, var vy: Float = 0f)

private class Table {
    var w = 0f; var h = 0f
    val puck = Body()
    val paddles = arrayOf(Body(), Body()) // 0 = bottom (red), 1 = top (blue)
    val targets = arrayOf(Offset.Unspecified, Offset.Unspecified)
    val owner = HashMap<PointerId, Int>()
    var pauseUntil = 0f
    var time = 0f
    val puckR get() = w * 0.055f
    val padR get() = w * 0.095f
    val goalW get() = w * 0.38f

    fun setup(width: Float, height: Float) {
        if (width == w && height == h) return
        w = width; h = height
        resetPositions(serveTo = 0)
    }

    fun resetPositions(serveTo: Int) {
        paddles[0].apply { x = w / 2; y = h * 0.85f; vx = 0f; vy = 0f }
        paddles[1].apply { x = w / 2; y = h * 0.15f; vx = 0f; vy = 0f }
        targets[0] = Offset(paddles[0].x, paddles[0].y)
        targets[1] = Offset(paddles[1].x, paddles[1].y)
        puck.x = w / 2; puck.y = if (serveTo == 0) h * 0.62f else h * 0.38f
        puck.vx = 0f; puck.vy = 0f
    }
}

@Composable
fun HockeyGame(ctx: GameContext) {
    val vsAi = ctx.players == 1
    val t = remember { Table() }
    var started by remember { mutableStateOf(false) }
    var score0 by remember { mutableIntStateOf(0) }
    var score1 by remember { mutableIntStateOf(0) }
    var frame by remember { mutableLongStateOf(0L) }
    val winner = when { score0 >= GOALS_TO_WIN -> 0; score1 >= GOALS_TO_WIN -> 1; else -> -1 }
    val measurer = rememberTextMeasurer()

    fun reset() { score0 = 0; score1 = 0; t.resetPositions(0); started = false }

    GameLoop(started && winner < 0) { dt ->
        step(t, dt, vsAi) { scorer ->
            if (scorer == 0) score0++ else score1++
            ctx.sfx.play(Sound.GOOD); ctx.sfx.buzz(120)
        }.forEach { ctx.sfx.play(it, 0.7f) }
        frame++
    }

    Box(Modifier.fillMaxSize().background(Jux.Bg2).topBarPadding().bottomBarPadding()) {
        Canvas(
            Modifier.fillMaxSize().padding(8.dp).pointerInput(vsAi) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent()
                        for (c in ev.changes) {
                            if (c.pressed) {
                                val who = t.owner.getOrPut(c.id) { if (c.position.y > size.height / 2) 0 else 1 }
                                if (who == 1 && vsAi) continue
                                t.targets[who] = c.position
                                c.consume()
                            } else {
                                t.owner.remove(c.id)
                            }
                        }
                    }
                }
            }
        ) {
            t.setup(size.width, size.height)
            if (frame < 0) return@Canvas // reading the frame counter redraws every frame
            drawTable(t)
            // scores along the centre line, one upright for each player
            val style = TextStyle(fontFamily = Display, fontSize = 44.sp)
            val s0 = measurer.measure("$score0", style.copy(color = PlayerColors[0].copy(alpha = 0.85f)))
            val s1 = measurer.measure("$score1", style.copy(color = PlayerColors[1].copy(alpha = 0.85f)))
            val rx = size.width - 30.dp.toPx()
            drawText(s0, topLeft = Offset(rx - s0.size.width / 2, size.height / 2 + 14.dp.toPx()))
            rotate(180f, Offset(rx, size.height / 2 - 14.dp.toPx() - s1.size.height / 2f)) {
                drawText(s1, topLeft = Offset(rx - s1.size.width / 2, size.height / 2 - 14.dp.toPx() - s1.size.height))
            }
        }
        FloatingExit(ctx.onExit)
        if (!started && winner < 0) Countdown(ctx.sfx, onDone = { started = true }, mirrored = !vsAi)
        if (winner >= 0) {
            ResultOverlay(
                if (vsAi) (if (winner == 0) tr(R.string.you_win) else tr(R.string.computer_wins)) else tr(R.string.x_wins, PlayerColors.name(winner)),
                PlayerColors[winner], onAgain = ::reset, onExit = ctx.onExit, sfx = ctx.sfx,
                mirrored = !vsAi, confetti = !(vsAi && winner == 1),
                subtitle = "$score0 : $score1",
            )
        }
    }
}

/** Advances the simulation. Returns sounds to play; calls [onGoal] with the scoring player. */
private fun step(t: Table, dt: Float, vsAi: Boolean, onGoal: (Int) -> Unit): List<Sound> {
    val sounds = ArrayList<Sound>(2)
    t.time += dt
    val w = t.w; val h = t.h
    if (w == 0f) return sounds

    // --- AI target for the top paddle
    if (vsAi) {
        val p = t.puck
        val home = Offset(w / 2, h * 0.12f)
        val target = if (p.y < t.padR * 1.6f) {
            // puck stuck at the back wall: come from the side and push it towards the middle.
            // While it is still moving fast, back off – otherwise the paddle pins a puck in the corner forever.
            if (hypot(p.vx, p.vy) > w * 0.3f) home
            else Offset(p.x + (if (p.x < w / 2) -t.padR else t.padR), p.y)
        } else if (p.y < h * 0.5f && (p.vy < 120f || p.y < t.paddles[1].y + t.padR)) {
            // attack: get behind the puck and push it down
            Offset(p.x + (p.x - w / 2) * 0.15f, p.y - t.puckR * 1.4f)
        } else {
            Offset(home.x + (p.x - w / 2) * 0.5f, home.y)
        }
        val pad = t.paddles[1]
        val maxSpeed = w * 1.6f
        val dx = target.x - pad.x; val dy = target.y - pad.y
        val d = hypot(dx, dy)
        val stepLen = min(d, maxSpeed * dt)
        t.targets[1] = if (d > 0.1f) Offset(pad.x + dx / d * stepLen, pad.y + dy / d * stepLen) else target
    }

    // --- paddles follow fingers, clamped to their half; velocity from movement
    for (i in 0..1) {
        val pad = t.paddles[i]
        val tg = t.targets[i]
        if (tg == Offset.Unspecified) continue
        val r = t.padR
        val nx = tg.x.coerceIn(r, w - r)
        val ny = if (i == 0) tg.y.coerceIn(h / 2 + r, h - r) else tg.y.coerceIn(r, h / 2 - r)
        pad.vx = if (dt > 0) (nx - pad.x) / dt else 0f
        pad.vy = if (dt > 0) (ny - pad.y) / dt else 0f
        pad.x = nx; pad.y = ny
    }

    if (t.time < t.pauseUntil) return sounds
    val p = t.puck
    // sub-steps keep fast pucks from tunnelling through paddles
    val sub = 4
    val sdt = dt / sub
    repeat(sub) {
        p.x += p.vx * sdt; p.y += p.vy * sdt
        val r = t.puckR
        // side walls
        if (p.x < r) { p.x = r; p.vx = -p.vx * 0.9f; sounds += Sound.TICK }
        if (p.x > w - r) { p.x = w - r; p.vx = -p.vx * 0.9f; sounds += Sound.TICK }
        val inGoalMouth = p.x > (w - t.goalW) / 2 + r * 0.3f && p.x < (w + t.goalW) / 2 - r * 0.3f
        // top / bottom walls or goals
        if (p.y < r && !inGoalMouth) { p.y = r; p.vy = -p.vy * 0.9f; sounds += Sound.TICK }
        if (p.y > h - r && !inGoalMouth) { p.y = h - r; p.vy = -p.vy * 0.9f; sounds += Sound.TICK }
        if (p.y < -r) { // into top goal → bottom player scores
            onGoal(0); t.resetPositions(serveTo = 1); t.pauseUntil = t.time + 0.8f; return sounds
        }
        if (p.y > h + r) {
            onGoal(1); t.resetPositions(serveTo = 0); t.pauseUntil = t.time + 0.8f; return sounds
        }
        // paddles
        for (pad in t.paddles) {
            val dx = p.x - pad.x; val dy = p.y - pad.y
            val dist = hypot(dx, dy)
            val minD = r + t.padR
            if (dist < minD && dist > 0.001f) {
                val nx = dx / dist; val ny = dy / dist
                p.x = pad.x + nx * minD; p.y = pad.y + ny * minD
                // relative velocity along the normal
                val rvx = p.vx - pad.vx; val rvy = p.vy - pad.vy
                val vn = rvx * nx + rvy * ny
                if (vn < 0) {
                    p.vx -= 1.9f * vn * nx; p.vy -= 1.9f * vn * ny
                    sounds += Sound.TAP
                }
            }
        }
    }
    // friction + speed cap
    val f = exp(-0.35f * dt)
    p.vx *= f; p.vy *= f
    val speed = hypot(p.vx, p.vy)
    val maxV = h * 2.6f
    if (speed > maxV) { p.vx *= maxV / speed; p.vy *= maxV / speed }
    return sounds.distinct()
}

private fun DrawScope.drawTable(t: Table) {
    val w = size.width; val h = size.height
    val line = Color.White.copy(alpha = 0.18f)
    drawRoundRect(Color(0xFF14315A), size = size, cornerRadius = CornerRadius(40f))
    drawRoundRect(Jux.Sky.copy(alpha = 0.6f), size = size, cornerRadius = CornerRadius(40f), style = Stroke(6f))
    // centre line + circle
    drawLine(line, Offset(0f, h / 2), Offset(w, h / 2), strokeWidth = 6f)
    drawCircle(line, w * 0.18f, Offset(w / 2, h / 2), style = Stroke(6f))
    // goals
    val gw = t.goalW
    drawRoundRect(PlayerColors[1], Offset((w - gw) / 2, -12f), Size(gw, 24f), CornerRadius(12f))
    drawRoundRect(PlayerColors[0], Offset((w - gw) / 2, h - 12f), Size(gw, 24f), CornerRadius(12f))
    drawArc(PlayerColors[1].copy(alpha = 0.3f), 0f, 180f, false, Offset((w - gw) / 2, -gw / 2), Size(gw, gw), style = Stroke(5f))
    drawArc(PlayerColors[0].copy(alpha = 0.3f), 180f, 180f, false, Offset((w - gw) / 2, h - gw / 2), Size(gw, gw), style = Stroke(5f))
    // puck
    val p = t.puck
    drawCircle(Color.Black.copy(alpha = 0.35f), t.puckR, Offset(p.x + 4f, p.y + 6f))
    drawCircle(Jux.Sun, t.puckR, Offset(p.x, p.y))
    drawCircle(Color(0xFFE0A800), t.puckR * 0.62f, Offset(p.x, p.y), style = Stroke(5f))
    // paddles
    for (i in 0..1) {
        val pad = t.paddles[i]
        val c = PlayerColors[i]
        val o = Offset(pad.x, pad.y)
        drawCircle(Color.Black.copy(alpha = 0.35f), t.padR, o + Offset(4f, 7f))
        drawCircle(Color(c.red * 0.7f, c.green * 0.7f, c.blue * 0.7f), t.padR, o)
        drawCircle(c, t.padR * 0.86f, o)
        drawCircle(Color.White.copy(alpha = 0.85f), t.padR * 0.36f, o)
        drawCircle(c, t.padR * 0.26f, o)
    }
}
